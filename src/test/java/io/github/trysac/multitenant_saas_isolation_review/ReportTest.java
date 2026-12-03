package io.github.trysac.multitenant_saas_isolation_review;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the JSON and Markdown renderers. */
class ReportTest {

  private static Finding finding(String rule, String layer, String message) {
    return new Finding("A.java", 3, rule, layer, message);
  }

  @Test
  void emptyJson() {
    String json = Report.json("tenant_id", List.of());
    assertTrue(json.contains("\"count\": 0"));
    assertTrue(json.contains("\"findings\": []"));
    assertTrue(json.contains("\"tool\": \"tenant-review\""));
  }

  @Test
  void jsonWithFindings() {
    List<Finding> findings =
        List.of(finding("SK087-R01", "database", "m"), finding("SK087-R03", "cache", "n"));
    String json = Report.json("tenant_id", findings);
    assertTrue(json.contains("\"count\": 2"));
    assertTrue(json.contains("{\"file\": \"A.java\", \"line\": 3, \"rule\": \"SK087-R01\""));
    assertTrue(json.contains("},\n    {"));
  }

  @Test
  void jsonEscapesSpecialCharacters() {
    String message = "a\"b\\c\nd" + (char) 1;
    String json = Report.json("tenant_id", List.of(finding("SK087-R01", "database", message)));
    String expected = "a\\\"b\\\\c\\nd" + "\\" + "u0001";
    assertTrue(json.contains(expected));
  }

  @Test
  void emptyMarkdown() {
    String md = Report.markdown("tenant_id", List.of());
    assertTrue(md.contains("No findings."));
    assertTrue(md.contains("Tenant field: `tenant_id`"));
  }

  @Test
  void markdownGroupsByLayerInFixedOrder() {
    List<Finding> findings =
        List.of(finding("SK087-R03", "cache", "n"), finding("SK087-R01", "database", "m"));
    String md = Report.markdown("tenant_id", findings);
    assertTrue(md.contains("- `A.java:3` **SK087-R01** m"));
    assertTrue(md.indexOf("## Database") < md.indexOf("## Cache"));
  }
}
