package io.github.trysac.multitenant_saas_isolation_review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

/** Tests of the scanner rules against the inert fixture projects. */
class TenantScannerTest {
  private static final TenantScanner SCANNER = new TenantScanner("tenant_id");

  private static List<Finding> scan(String fixture) {
    return SCANNER.scan(Fixtures.dir(fixture));
  }

  private static void assertSingle(String fixture, String rule, int line) {
    List<Finding> findings = scan(fixture);
    assertEquals(1, findings.size());
    assertEquals(rule, findings.get(0).rule());
    assertEquals(line, findings.get(0).line());
  }

  private static void assertClean(String fixture) {
    assertTrue(scan(fixture).isEmpty());
  }

  private static TenantReviewException failure(Path path) {
    return assertThrows(TenantReviewException.class, () -> SCANNER.scan(path));
  }

  private static TenantScanner make(String field) {
    return new TenantScanner(field);
  }

  @Test
  void r01Positive() {
    assertSingle("r01-positive", "SK087-R01", 7);
  }

  @Test
  void r01Negative() {
    assertClean("r01-negative");
  }

  @Test
  void r01MultilinePositive() {
    assertSingle("r01-multiline-positive", "SK087-R01", 7);
  }

  @Test
  void r01MultilineNegative() {
    assertClean("r01-multiline-negative");
  }

  @Test
  void r01SqlPositive() {
    assertSingle("sql-positive", "SK087-R01", 3);
  }

  @Test
  void r01SqlNegative() {
    assertClean("sql-negative");
  }

  @Test
  void r02Positive() {
    assertSingle("r02-positive", "SK087-R02", 8);
  }

  @Test
  void r02Negative() {
    assertClean("r02-negative");
  }

  @Test
  void r03Positive() {
    assertSingle("r03-positive", "SK087-R03", 7);
  }

  @Test
  void r03Negative() {
    assertClean("r03-negative");
  }

  @Test
  void r04Positive() {
    assertSingle("r04-positive", "SK087-R04", 8);
  }

  @Test
  void r04Negative() {
    assertClean("r04-negative");
  }

  @Test
  void r05Positive() {
    assertSingle("r05-positive", "SK087-R05", 8);
  }

  @Test
  void r05Negative() {
    assertClean("r05-negative");
  }

  @Test
  void r06Positive() {
    assertSingle("r06-positive", "SK087-R06", 5);
  }

  @Test
  void r06Negative() {
    assertClean("r06-negative");
  }

  @Test
  void r06AsyncPositive() {
    assertSingle("r06-async-positive", "SK087-R06", 5);
  }

  @Test
  void r06AsyncNegative() {
    assertClean("r06-async-negative");
  }

  @Test
  void projectWithoutMultiTenancyHasNoFindings() {
    assertClean("r00-none");
  }

  @Test
  void customTenantFieldIsHonoured() {
    assertTrue(make("org_id").scan(Fixtures.dir("custom-field")).isEmpty());
    assertSingle("custom-field", "SK087-R01", 7);
  }

  @Test
  void configurationFileMakesTheProjectMultiTenant(@TempDir Path dir) throws IOException {
    Files.writeString(dir.resolve("Repo.java"), "x.findAll();\n");
    assertTrue(SCANNER.scan(dir).isEmpty());
    Files.writeString(dir.resolve("application.yml"), "tenant: header\n");
    List<Finding> findings = SCANNER.scan(dir);
    assertEquals(1, findings.size());
    assertEquals("SK087-R02", findings.get(0).rule());
    assertEquals("Repo.java", findings.get(0).file());
  }

  @Test
  void skipsBuildOutputFolders(@TempDir Path dir) throws IOException {
    Path target = Files.createDirectories(dir.resolve("target"));
    Files.writeString(target.resolve("Repo.java"), "// tenant note\nx.findAll();\n");
    assertTrue(SCANNER.scan(dir).isEmpty());
    Path nested = Files.createDirectories(dir.resolve("src").resolve("main"));
    Files.writeString(nested.resolve("Repo.java"), "// tenant note\nx.findAll();\n");
    List<Finding> findings = SCANNER.scan(dir);
    assertEquals(1, findings.size());
    assertEquals("src/main/Repo.java", findings.get(0).file());
    assertEquals(2, findings.get(0).line());
  }

  @Test
  void scansASingleFile() {
    Path file = Fixtures.dir("r02-positive").resolve("AccountService.java");
    List<Finding> findings = SCANNER.scan(file);
    assertEquals(1, findings.size());
    assertEquals("AccountService.java", findings.get(0).file());
  }

  @Test
  void outputOrderIsStable() {
    List<Finding> first = SCANNER.scan(Fixtures.root());
    List<Finding> second = SCANNER.scan(Fixtures.root());
    assertEquals(first, second);
    assertTrue(first.size() > 5);
    for (int i = 1; i < first.size(); i++) {
      assertTrue(first.get(i - 1).file().compareTo(first.get(i).file()) <= 0);
    }
  }

  @Test
  void rejectsAMissingPath(@TempDir Path dir) {
    assertEquals("path_not_found", failure(dir.resolve("missing")).code());
  }

  @Test
  void rejectsAFileOverTheSizeLimit(@TempDir Path dir) throws IOException {
    Files.write(dir.resolve("Big.java"), new byte[(int) TenantScanner.MAX_FILE_BYTES + 1]);
    assertEquals("file_too_large", failure(dir).code());
  }

  @Test
  void rejectsAnInvalidTenantField() {
    Executable create = () -> make("bad field");
    TenantReviewException error = assertThrows(TenantReviewException.class, create);
    assertEquals("invalid_tenant_field", error.code());
    assertThrows(TenantReviewException.class, () -> make(null));
  }

  @Test
  void errorMessagesAreClipped() {
    TenantReviewException error = new TenantReviewException("x", "a".repeat(500));
    assertEquals(200, error.getMessage().length());
    assertEquals("x", error.code());
    Throwable cause = new IllegalStateException("cause");
    assertEquals(cause, new TenantReviewException("y", "m", cause).getCause());
  }
}
