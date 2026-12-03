// inert sample, never executed
package sample;

interface UserRepository {
  String currentTenant();

  @Query(
      "select u from User u "
          + "where u.active = true")
  List<User> actives();
}
