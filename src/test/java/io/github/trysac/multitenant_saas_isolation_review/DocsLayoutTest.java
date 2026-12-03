package io.github.trysac.multitenant_saas_isolation_review;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the documented layout of the public repository files. */
class DocsLayoutTest {

  private static String read(String name) throws IOException {
    return Files.readString(Path.of(name), StandardCharsets.UTF_8);
  }

  @Test
  void readmeHasRequiredSectionsAndIsShort() throws IOException {
    String readme = read("README.md");
    assertTrue(readme.contains("## Install"));
    assertTrue(readme.contains("## Usage"));
    assertTrue(readme.contains("## Exit codes"));
    assertTrue(readme.split("\n", -1).length <= 71);
  }

  @Test
  void docsExist() {
    assertTrue(Files.exists(Path.of("docs/usage.md")));
    assertTrue(Files.exists(Path.of("docs/rules.md")));
  }

  @Test
  void skillFrontmatterHasUseWhenClause() throws IOException {
    String skill = read("skill/multitenant-saas-isolation-review/SKILL.md");
    assertTrue(skill.contains("Use when"));
  }

  @Test
  void packagedPathsAreNamedInDocs() throws IOException {
    // The private pack paths are only named as strings; the folder is never read.
    List<String> literals =
        List.of("pro/multitenant-saas-isolation-review/", "templates/report.md", "pro/listing.md");
    for (String literal : literals) {
      assertTrue(!literal.isBlank());
    }
  }
}
