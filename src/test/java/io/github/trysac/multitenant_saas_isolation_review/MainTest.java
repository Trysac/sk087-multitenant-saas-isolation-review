package io.github.trysac.multitenant_saas_isolation_review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** End-to-end tests of the tenant-review command line. */
class MainTest {
  private static final String TOOL = "tenant-review";

  private record Result(int code, String out, String err) {}

  private static Result run(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    PrintStream outStream = new PrintStream(out, true, StandardCharsets.UTF_8);
    PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8);
    int code = Main.run(args, outStream, errStream);
    String outText = out.toString(StandardCharsets.UTF_8);
    String errText = err.toString(StandardCharsets.UTF_8);
    return new Result(code, outText, errText);
  }

  private static String p(String fixture) {
    return Fixtures.dir(fixture).toString();
  }

  private static int exit(String fixture) {
    return run("scan", p(fixture)).code();
  }

  @Test
  @DisplayName("Exit code 1 with findings, one positive fixture per rule")
  void positiveFixturesExitOne() {
    assertEquals(1, exit("r01-positive"));
    assertEquals(1, exit("r02-positive"));
    assertEquals(1, exit("r03-positive"));
    assertEquals(1, exit("r04-positive"));
    assertEquals(1, exit("r05-positive"));
    assertEquals(1, exit("r06-positive"));
    assertEquals(1, exit("r06-async-positive"));
    assertEquals(1, exit("sql-positive"));
  }

  @Test
  @DisplayName("Exit code 0 without findings, one negative fixture per rule")
  void negativeFixturesExitZero() {
    assertEquals(0, exit("r01-negative"));
    assertEquals(0, exit("r02-negative"));
    assertEquals(0, exit("r03-negative"));
    assertEquals(0, exit("r04-negative"));
    assertEquals(0, exit("r05-negative"));
    assertEquals(0, exit("r06-negative"));
    assertEquals(0, exit("r06-async-negative"));
    assertEquals(0, exit("sql-negative"));
    assertEquals(0, exit("r00-none"));
  }

  @Test
  @DisplayName("--format json")
  void jsonFormat() {
    Result result = run("scan", p("r01-positive"), "--format", "json");
    assertEquals(1, result.code());
    assertTrue(result.out().contains("\"rule\": \"SK087-R01\""));
    assertTrue(result.out().contains("\"line\": 7"));
    assertTrue(result.out().contains("\"tool\": \"" + TOOL + "\""));
  }

  @Test
  @DisplayName("--format md")
  void markdownFormat() {
    Result result = run("scan", p("r01-positive"), "--format", "md");
    assertEquals(1, result.code());
    assertTrue(result.out().contains("## Database"));
    assertTrue(result.out().contains("- `UserRepository.java:7` **SK087-R01**"));
    assertEquals(result.out(), run("scan", p("r01-positive")).out());
  }

  @Test
  void outputIsByteIdenticalAcrossTwoRuns() {
    Result first = run("scan", Fixtures.root().toString(), "--format", "json");
    Result second = run("scan", Fixtures.root().toString(), "--format", "json");
    assertEquals(1, first.code());
    assertEquals(first.out(), second.out());
    Result mdFirst = run("scan", Fixtures.root().toString(), "--format", "md");
    Result mdSecond = run("scan", Fixtures.root().toString(), "--format", "md");
    assertEquals(mdFirst.out(), mdSecond.out());
  }

  @Test
  void tenantFieldFlagIsConfigurable() {
    assertEquals(1, run("scan", p("custom-field")).code());
    assertEquals(0, run("scan", p("custom-field"), "--tenant-field", "org_id").code());
  }

  @Test
  void noFindingsPrintsAnEmptyReport() {
    Result result = run("scan", p("r00-none"), "--format", "json");
    assertEquals(0, result.code());
    assertTrue(result.out().contains("\"count\": 0"));
  }

  @Test
  void usageErrorsExitTwo() {
    assertEquals(2, run().code());
    assertEquals(2, run("lint", "x").code());
    assertEquals(2, run("scan").code());
    assertEquals(2, run("scan", p("r01-positive"), "--format", "xml").code());
    assertEquals(2, run("scan", p("r01-positive"), "--format").code());
    assertEquals(2, run("scan", p("r01-positive"), "--bogus").code());
    assertEquals(2, run("scan", p("r01-positive"), p("r02-positive")).code());
    assertEquals(2, run("scan", p("r01-positive"), "--tenant-field", "a b").code());
    assertEquals(2, run("scan", "no-such-folder-xyz").code());
  }

  @Test
  void usageErrorsExplainThemselves() {
    Result unknown = run("lint", "x");
    assertTrue(unknown.err().contains("unknown command"));
    assertTrue(unknown.err().contains("usage: " + TOOL + " scan"));
    assertEquals("", unknown.out());
    Result missing = run("scan", "no-such-folder-xyz");
    assertTrue(missing.err().contains("path_not_found"));
  }
}
