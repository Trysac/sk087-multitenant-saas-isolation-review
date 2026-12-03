// inert sample, never executed
package sample;

interface UserRepository {
  String currentTenant();

  @Query(
      "select u from User u "
          + "where u.tenantId = :tenantId")
  List<User> actives();
}
