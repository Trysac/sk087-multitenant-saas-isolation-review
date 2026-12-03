package io.github.trysac.multitenant_saas_isolation_review;

import java.util.List;
import java.util.Locale;

/** Renders findings as JSON or Markdown, in the order given. */
public final class Report {

  private static final List<String> LAYERS =
      List.of("database", "cache", "storage", "queue", "context");

  private Report() {}

  /**
   * Renders the findings as a JSON document.
   *
   * @param tenantField the tenant field the scan used
   * @param findings the findings to render
   * @return the JSON text, ending with a newline
   */
  public static String json(String tenantField, List<Finding> findings) {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n  \"tool\": \"tenant-review\",\n");
    sb.append("  \"tenantField\": ").append(quote(tenantField)).append(",\n");
    sb.append("  \"count\": ").append(findings.size()).append(",\n");
    sb.append("  \"findings\": [");
    for (int i = 0; i < findings.size(); i++) {
      Finding f = findings.get(i);
      sb.append(i == 0 ? "\n" : ",\n");
      sb.append("    {\"file\": ").append(quote(f.file()));
      sb.append(", \"line\": ").append(f.line());
      sb.append(", \"rule\": ").append(quote(f.rule()));
      sb.append(", \"layer\": ").append(quote(f.layer()));
      sb.append(", \"message\": ").append(quote(f.message())).append('}');
    }
    if (!findings.isEmpty()) {
      sb.append("\n  ");
    }
    sb.append("]\n}\n");
    return sb.toString();
  }

  /**
   * Renders the findings as Markdown grouped by layer.
   *
   * @param tenantField the tenant field the scan used
   * @param findings the findings to render
   * @return the Markdown text, ending with a newline
   */
  public static String markdown(String tenantField, List<Finding> findings) {
    StringBuilder sb = new StringBuilder();
    sb.append("# Tenant isolation review\n\n");
    sb.append("Tenant field: `").append(tenantField).append("`\n\n");
    sb.append("Findings: ").append(findings.size()).append('\n');
    if (findings.isEmpty()) {
      sb.append("\nNo findings.\n");
      return sb.toString();
    }
    for (String layer : LAYERS) {
      boolean header = false;
      for (Finding f : findings) {
        if (!f.layer().equals(layer)) {
          continue;
        }
        if (!header) {
          sb.append("\n## ").append(title(layer)).append("\n\n");
          header = true;
        }
        sb.append("- `").append(f.file()).append(':').append(f.line());
        sb.append("` **").append(f.rule()).append("** ").append(f.message()).append('\n');
      }
    }
    return sb.toString();
  }

  private static String title(String layer) {
    return layer.substring(0, 1).toUpperCase(Locale.ROOT) + layer.substring(1);
  }

  private static String quote(String value) {
    StringBuilder sb = new StringBuilder("\"");
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '"' || c == '\\') {
        sb.append('\\').append(c);
      } else if (c == '\n') {
        sb.append("\\n");
      } else if (c < 0x20) {
        sb.append('\\').append('u').append(String.format(Locale.ROOT, "%04x", (int) c));
      } else {
        sb.append(c);
      }
    }
    return sb.append('"').toString();
  }
}
