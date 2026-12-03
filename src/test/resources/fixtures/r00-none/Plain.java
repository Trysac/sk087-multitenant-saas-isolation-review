// inert sample, never executed
package sample;

interface Plain {
  @Query("select p from Plain p")
  List<Plain> all();

  default List<Plain> everything() {
    return repo.findAll();
  }
}
