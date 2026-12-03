# multitenant-saas-isolation-review

Review a Java multi-tenant SaaS for cross-tenant leaks in queries, caches, queues and file paths.
The `tenant-review` CLI reads Java sources, SQL and `application.yml`, never executes them, uses no
network and reads no environment, and reports rule IDs with file and line. The repository also ships
an agent skill in `skill/multitenant-saas-isolation-review/` that works without building the CLI.

## Install

Java 21 and Maven are required. No runtime dependencies.

```sh
mvn -q compile
```

Run the CLI as `java -cp target/classes io.github.trysac.multitenant_saas_isolation_review.Main`
(shown below as `tenant-review`).

## Usage

```sh
tenant-review scan <path> [--tenant-field tenant_id] [--format json|md]
```

Example run on a fixture project:

```sh
java -cp target/classes io.github.trysac.multitenant_saas_isolation_review.Main \
  scan src/test/resources/fixtures/r01-positive --format md
```

```text
# Tenant isolation review

Tenant field: `tenant_id`

Findings: 1

## Database

- `UserRepository.java:7` **SK087-R01** query has no condition on the tenant field
```

Rules: SK087-R01 query without tenant condition, R02 unscoped `findAll`/`findById`, R03 cache key
without tenant, R04 file path without tenant prefix, R05 queue message or key without tenant, R06
tenant `ThreadLocal` never cleared or not propagated. See `docs/rules.md` and `docs/usage.md`.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No findings (also for a project without multi-tenancy) |
| 1 | One or more findings |
| 2 | Usage error or unreadable input |
