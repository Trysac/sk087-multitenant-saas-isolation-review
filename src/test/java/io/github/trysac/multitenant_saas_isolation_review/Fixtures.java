package io.github.trysac.multitenant_saas_isolation_review;

import java.nio.file.Path;

/** Locates the inert fixture projects used by the tests (data only, never executed). */
final class Fixtures {
  private static final Path ROOT = Path.of("src/test/resources/fixtures");

  private Fixtures() {}

  static Path root() {
    return ROOT;
  }

  static Path dir(String name) {
    return ROOT.resolve(name);
  }
}
