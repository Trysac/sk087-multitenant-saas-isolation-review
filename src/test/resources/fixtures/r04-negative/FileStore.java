// inert sample, never executed
package sample;

class FileStore {
  String tenantId;

  String path(String name) {
    return "uploads/" + tenantId + "/" + name;
  }
}
