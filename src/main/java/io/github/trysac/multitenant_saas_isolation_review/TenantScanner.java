package io.github.trysac.multitenant_saas_isolation_review;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Scans a source tree for cross-tenant isolation leaks (rules SK087-R01 to SK087-R06). */
public final class TenantScanner {

  /** Maximum number of files read in one scan. */
  public static final int MAX_FILES = 20_000;

  /** Maximum size in bytes of one scanned file. */
  public static final long MAX_FILE_BYTES = 2L * 1024 * 1024;

  /** Maximum size in bytes of all scanned files together. */
  public static final long MAX_TOTAL_BYTES = 64L * 1024 * 1024;

  /** Maximum directory depth walked below the scan root. */
  public static final int MAX_DEPTH = 64;

  private static final int WINDOW = 12;
  private static final Set<String> SKIPPED = Set.of("target", ".git", "node_modules");
  private static final List<String> EXTENSIONS =
      List.of(".java", ".sql", ".yml", ".yaml", ".properties");
  private static final Pattern FIELD = re("[A-Za-z_][A-Za-z0-9_]{0,63}");
  private static final Pattern QUERY_ANN = re("@Query\\s*\\(");
  private static final Pattern QUERY_CALL = re("\\bcreate(Native)?Query\\s*\\(");
  private static final Pattern FIND = re("\\bfind(All|ById)\\s*\\(");
  private static final Pattern CACHE = re("@(Cacheable|CachePut|CacheEvict)\\b");
  private static final Pattern FILE_A = re("\\b(Paths\\.get|Path\\.of)\\s*\\(");
  private static final Pattern FILE_B = re("\\bnew\\s+File\\w*\\s*\\(|\\.resolve\\s*\\(");
  private static final Pattern PATH_CONCAT = re("\"[^\"]*/\"\\s*\\+");
  private static final Pattern QUEUE_A = re("\\b(convertAndSend|sendMessage)\\s*\\(");
  private static final Pattern QUEUE_B = re("\\b(kafka|jms)Template\\.send\\s*\\(");
  private static final Pattern TLOCAL = re("\\bThreadLocal\\s*<");
  private static final Pattern SQL = re("(?i)^\\s*(select|update|delete|with)\\b");
  private static final Pattern ASYNC_A = re("@Async\\b|\\bExecutorService\\b");
  private static final Pattern ASYNC_B = re("\\b(CompletableFuture|Executors)\\b");
  private static final Pattern PROP_A = re("TaskDecorator|InheritableThreadLocal");
  private static final Pattern PROP_B = re("TransmittableThreadLocal|ContextSnapshot");
  private static final Pattern CLEANUP = re("\\.(remove|clear)\\s*\\(\\s*\\)");
  private static final Pattern TLOCAL_NAME = re("ThreadLocal\\s*<[^;=]*>\\s+(\\w+)");
  private static final Pattern COMMENT = re("^\\s*(//|\\*|/\\*)");

  private final String fieldLower;
  private final String compact;
  private final Pattern word;
  private final Pattern predicate;
  private final Pattern filterScope;

  /**
   * Creates a scanner.
   *
   * @param tenantField the tenant column or field name, for example tenant_id
   * @throws TenantReviewException when the name is not a valid identifier
   */
  public TenantScanner(String tenantField) {
    if (tenantField == null || tenantField.length() < 3 || !FIELD.matcher(tenantField).matches()) {
      throw new TenantReviewException("invalid_tenant_field", "invalid tenant field");
    }
    this.fieldLower = tenantField.toLowerCase(Locale.ROOT);
    this.compact = fieldLower.replace("_", "");
    String names = "(?:" + Pattern.quote(fieldLower) + "|" + Pattern.quote(compact) + ")";
    this.word = Pattern.compile("(?i)\\b" + names + "\\b");
    this.predicate =
        Pattern.compile(
            "(?i)\\b(?:where|and|on)\\b[^;]*?(?:\\b"
                + names
                + "\\b\\s*(?:=|<>|!=|in\\b|:)|(?:=|:)\\s*[\\w.]*\\b"
                + names
                + "\\b)");
    this.filterScope =
        Pattern.compile(
            "(?is)(?:enableFilter|@Filter)\\s*\\([^)]*(?:tenant|"
                + Pattern.quote(fieldLower)
                + ")");
  }

  /**
   * Scans a directory tree or one file. The files are only read, never executed.
   *
   * @param root the directory or file to scan
   * @return the findings, sorted by file, line and rule
   * @throws TenantReviewException when the path is missing or a size limit is exceeded
   */
  public List<Finding> scan(Path root) {
    List<Source> sources = load(root);
    if (!isMultiTenant(sources)) {
      return List.of();
    }
    boolean async = false;
    boolean propagated = false;
    for (Source source : sources) {
      String text = source.text();
      if (!source.path().endsWith(".java")
          || !(text.toLowerCase(Locale.ROOT).contains("tenant") || hasTenant(text))) {
        continue;
      }
      async |= any(text, ASYNC_A, ASYNC_B);
      propagated |= any(text, PROP_A, PROP_B);
    }
    List<Finding> out = new ArrayList<>();
    for (Source source : sources) {
      if (source.path().endsWith(".sql")) {
        scanSql(source, out);
      } else if (source.path().endsWith(".java")) {
        scanJava(source, async && !propagated, out);
      }
    }
    out.sort(TenantScanner::compare);
    return List.copyOf(out);
  }

  private void scanJava(Source source, boolean unpropagated, List<Finding> out) {
    List<String> lines = source.lines();
    String text = source.text();
    String low = text.toLowerCase(Locale.ROOT);
    boolean scoped = filterScope.matcher(text).find();
    boolean tenantFile = low.contains("tenant") || hasTenant(text);
    for (int i = 0; i < lines.size(); i++) {
      String line = lines.get(i);
      if (COMMENT.matcher(line).find()) {
        continue;
      }
      int no = i + 1;
      String stmt = window(lines, i);
      if (any(line, QUERY_ANN, QUERY_CALL) && !predicate.matcher(stmt).find()) {
        add(out, source, no, Rule.R01);
      }
      if (!scoped && any(line, FIND) && !hasTenant(line)) {
        add(out, source, no, Rule.R02);
      }
      if (any(line, CACHE) && !stmt.contains("allEntries") && !hasTenant(stmt)) {
        add(out, source, no, Rule.R03);
      }
      boolean dyn = stmt.contains("+") || stmt.contains(",") || stmt.contains(".resolve(");
      boolean fileCall = dyn && any(line, FILE_A, FILE_B);
      if ((any(line, PATH_CONCAT) || fileCall) && !hasTenant(stmt)) {
        add(out, source, no, Rule.R04);
      }
      if (any(line, QUEUE_A, QUEUE_B) && !hasTenant(stmt)) {
        add(out, source, no, Rule.R05);
      }
      if (tenantFile && any(line, TLOCAL)) {
        if (!cleaned(text, line)) {
          add(out, source, no, Rule.R06);
        } else if (unpropagated) {
          add(out, source, no, Rule.R06A);
        }
      }
    }
  }

  private void scanSql(Source source, List<Finding> out) {
    StringBuilder stmt = new StringBuilder();
    int start = 0;
    List<String> lines = source.lines();
    for (int i = 0; i < lines.size(); i++) {
      String line = lines.get(i);
      if (line.strip().startsWith("--")) {
        continue;
      }
      if (stmt.length() == 0) {
        if (line.isBlank()) {
          continue;
        }
        start = i + 1;
      }
      stmt.append(line).append(' ');
      if (line.contains(";")) {
        checkSql(source, start, stmt.toString(), out);
        stmt.setLength(0);
      }
    }
    if (stmt.length() > 0) {
      checkSql(source, start, stmt.toString(), out);
    }
  }

  private void checkSql(Source source, int line, String stmt, List<Finding> out) {
    if (SQL.matcher(stmt).find() && !predicate.matcher(stmt).find()) {
      add(out, source, line, Rule.R01);
    }
  }

  private boolean hasTenant(String text) {
    return word.matcher(text).find();
  }

  private boolean cleaned(String text, String declaration) {
    Matcher m = TLOCAL_NAME.matcher(declaration);
    if (!m.find()) {
      return CLEANUP.matcher(text).find();
    }
    return Pattern.compile("\\b" + Pattern.quote(m.group(1)) + "\\s*\\.\\s*remove\\s*\\(\\s*\\)")
        .matcher(text)
        .find();
  }

  private boolean isMultiTenant(List<Source> sources) {
    for (Source source : sources) {
      String low = source.text().toLowerCase(Locale.ROOT);
      if (low.contains("tenant") || low.contains(fieldLower) || low.contains(compact)) {
        return true;
      }
    }
    return false;
  }

  private static boolean any(String text, Pattern... patterns) {
    for (Pattern pattern : patterns) {
      if (pattern.matcher(text).find()) {
        return true;
      }
    }
    return false;
  }

  private static String window(List<String> lines, int start) {
    StringBuilder text = new StringBuilder();
    int depth = 0;
    int end = Math.min(lines.size(), start + WINDOW);
    for (int i = start; i < end; i++) {
      String line = lines.get(i);
      text.append(line).append(' ');
      depth += count(line, '(') - count(line, ')');
      if (depth <= 0) {
        break;
      }
    }
    return text.toString();
  }

  private static int count(String text, char target) {
    int total = 0;
    for (int i = 0; i < text.length(); i++) {
      if (text.charAt(i) == target) {
        total++;
      }
    }
    return total;
  }

  private static void add(List<Finding> out, Source source, int line, Rule rule) {
    out.add(new Finding(source.path(), line, rule.id, rule.layer, rule.message));
  }

  private static int compare(Finding a, Finding b) {
    int byFile = a.file().compareTo(b.file());
    if (byFile != 0) {
      return byFile;
    }
    int byLine = Integer.compare(a.line(), b.line());
    if (byLine != 0) {
      return byLine;
    }
    return a.rule().compareTo(b.rule());
  }

  private static List<Source> load(Path root) {
    if (!Files.exists(root)) {
      throw new TenantReviewException("path_not_found", "path does not exist");
    }
    List<Path> files = new ArrayList<>();
    try {
      if (Files.isRegularFile(root, LinkOption.NOFOLLOW_LINKS)) {
        files.add(root);
      } else {
        try (Stream<Path> walk = Files.walk(root, MAX_DEPTH)) {
          Stream<Path> found =
              walk.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                  .filter(p -> wanted(root, p));
          found.limit(MAX_FILES + 1L).forEach(files::add);
        }
      }
    } catch (IOException | UncheckedIOException e) {
      throw new TenantReviewException("io_error", "cannot list the scan path", e);
    }
    if (files.size() > MAX_FILES) {
      throw new TenantReviewException("too_many_files", "too many files to scan");
    }
    files.sort(Comparator.comparing((Path p) -> name(root, p)));
    List<Source> sources = new ArrayList<>();
    long total = 0;
    for (Path file : files) {
      try {
        long size = Files.size(file);
        if (size > MAX_FILE_BYTES) {
          throw new TenantReviewException("file_too_large", "file too large");
        }
        total += size;
        if (total > MAX_TOTAL_BYTES) {
          throw new TenantReviewException("scan_too_large", "scan is too large");
        }
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        sources.add(new Source(name(root, file), text.lines().toList()));
      } catch (IOException e) {
        throw new TenantReviewException("io_error", "cannot read a file", e);
      }
    }
    return sources;
  }

  private static boolean wanted(Path root, Path file) {
    Path rel = root.relativize(file);
    for (Path part : rel) {
      if (SKIPPED.contains(part.toString())) {
        return false;
      }
    }
    String name = rel.toString();
    for (String extension : EXTENSIONS) {
      if (name.endsWith(extension)) {
        return true;
      }
    }
    return false;
  }

  private static String name(Path root, Path file) {
    if (Files.isRegularFile(root, LinkOption.NOFOLLOW_LINKS)) {
      return String.valueOf(file.getFileName());
    }
    return root.relativize(file).toString().replace(File.separatorChar, '/');
  }

  private static Pattern re(String regex) {
    return Pattern.compile(regex);
  }

  private record Source(String path, List<String> lines) {
    String text() {
      return String.join("\n", lines);
    }
  }

  private enum Rule {
    R01("SK087-R01", "database", "query has no condition on the tenant field"),
    R02("SK087-R02", "database", "findAll/findById is not scoped to a tenant"),
    R03("SK087-R03", "cache", "cache key does not include the tenant"),
    R04("SK087-R04", "storage", "file path is built without a tenant prefix"),
    R05("SK087-R05", "queue", "queue message or key does not carry the tenant"),
    R06("SK087-R06", "context", "tenant ThreadLocal is never cleared with remove()"),
    R06A("SK087-R06", "context", "tenant ThreadLocal is not propagated to async threads");

    private final String id;
    private final String layer;
    private final String message;

    Rule(String id, String layer, String message) {
      this.id = id;
      this.layer = layer;
      this.message = message;
    }
  }
}
