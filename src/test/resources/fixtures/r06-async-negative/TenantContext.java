// inert sample, never executed
package sample;

final class TenantContext {
  private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

  static void set(String id) {
    CURRENT.set(id);
  }

  static void clear() {
    CURRENT.remove();
  }
}
