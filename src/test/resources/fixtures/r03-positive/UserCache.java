// inert sample, never executed
package sample;

class UserCache {
  String tenantId;

  @Cacheable(value = "users", key = "#id")
  User load(long id) {
    return null;
  }
}
