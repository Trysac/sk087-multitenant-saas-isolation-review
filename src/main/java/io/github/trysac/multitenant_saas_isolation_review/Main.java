package io.github.trysac.multitenant_saas_isolation_review;

import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/** Command line entry point: {@code tenant-review scan PATH}. */
public final class Main {

  private static final String USAGE =
      "usage: tenant-review scan <path> [--tenant-field tenant_id] [--format json|md]";
  private static final int MAX_ARGS = 64;
  private static final int CLIP = 40;

  private Main() {}

  /**
   * Runs the command line and exits the JVM with its status.
   *
   * @param args the command line arguments
   */
  public static void main(String[] args) {
    System.exit(run(args, System.out, System.err));
  }

  /**
   * Runs the command line without exiting.
   *
   * @param args the command line arguments
   * @param out where the report is written
   * @param err where usage and error messages are written
   * @return 0 without findings, 1 with findings, 2 on a usage or input error
   */
  public static int run(String[] args, PrintStream out, PrintStream err) {
    try {
      Options options = parse(args);
      Path root = toPath(options.path());
      List<Finding> findings = new TenantScanner(options.field()).scan(root);
      String text;
      if (options.json()) {
        text = Report.json(options.field(), findings);
      } else {
        text = Report.markdown(options.field(), findings);
      }
      out.print(text);
      out.flush();
      return findings.isEmpty() ? 0 : 1;
    } catch (TenantReviewException e) {
      err.println("tenant-review: " + e.getMessage() + " [" + e.code() + "]");
      if (e.code().equals("usage_error")) {
        err.println(USAGE);
      }
      return 2;
    }
  }

  private static Options parse(String[] args) {
    if (args.length == 0 || args.length > MAX_ARGS) {
      throw usage("expected a command");
    }
    if (!args[0].equals("scan")) {
      throw usage("unknown command " + clip(args[0]));
    }
    String path = null;
    String field = "tenant_id";
    String format = "md";
    int i = 1;
    while (i < args.length) {
      String arg = args[i];
      if (arg.equals("--tenant-field") || arg.equals("--format")) {
        if (i + 1 >= args.length) {
          throw usage("missing value for " + arg);
        }
        if (arg.equals("--format")) {
          format = args[i + 1];
        } else {
          field = args[i + 1];
        }
        i += 2;
      } else if (arg.startsWith("--")) {
        throw usage("unknown option " + clip(arg));
      } else if (path != null) {
        throw usage("only one path is allowed");
      } else {
        path = arg;
        i++;
      }
    }
    if (path == null) {
      throw usage("missing path");
    }
    if (!format.equals("json") && !format.equals("md")) {
      throw usage("format must be json or md");
    }
    return new Options(path, field, format.equals("json"));
  }

  private static TenantReviewException usage(String message) {
    return new TenantReviewException("usage_error", message);
  }

  private static String clip(String value) {
    return value.length() > CLIP ? value.substring(0, CLIP) : value;
  }

  private static Path toPath(String raw) {
    try {
      return Path.of(raw);
    } catch (InvalidPathException e) {
      throw new TenantReviewException("invalid_path", "path is not valid", e);
    }
  }

  private record Options(String path, String field, boolean json) {}
}
