// inert sample, never executed
package sample;

class AccountService {
  String tenantId;

  List<Account> all() {
    return repository.findAllByTenantId(tenantId);
  }
}
