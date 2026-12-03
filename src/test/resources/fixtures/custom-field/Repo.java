// inert sample, never executed
package sample;

interface Repo {
  String tenantName();

  @Query("select r from Row r where r.orgId = :orgId")
  List<Row> rows();
}
