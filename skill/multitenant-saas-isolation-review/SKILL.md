---
name: multitenant-saas-isolation-review
description: "Review a Java multi-tenant SaaS for cross-tenant leaks in queries, caches, queues and file paths. Reads Java sources and SQL; reports rule IDs with file and line. Use when checking a multi-tenant Java SaaS for data leaks between tenants."
metadata:
  version: "1.0.0"
---

# Multi-tenant isolation review (lite)

Finds likely cross-tenant leaks in a Java/Spring code base. The lite scripts need no build: they
are POSIX sh and awk, read files only and use no network.

## When to use

- "Review the isolation between tenants" or "is there a leak between customers?"
- JPA repositories with `findAll`, `@Query` without `tenant_id`.
- `@Cacheable` with a key that has no tenant.
- File paths built without a tenant prefix.

## When NOT to use

- Non-Java services: the scan reads Java sources and SQL.
- OAuth and token validation: use oauth-oidc-review.
- Database row-level security policies in depth: check them in the database; the review reads application queries.
- Cache design beyond tenant keys (TTL, stampedes): use redis-cache-design-review.
- Runtime penetration testing between tenants: the review is static.

## Agent flow

1. Find how the tenant is resolved (filter, token, context) and the name of the tenant field.
2. Run the scripts below on the source folder.
3. Review the queries and repositories reported, then read `references/checklist.md`.
4. Review caches, queues and storage by hand with the checklist (the lite scripts cover R01 and R03).
5. Check that the tenant reaches async threads.
6. Propose fixes and a leak test for each finding.
7. Deliver a report: file, line, rule, fix.

## Scripts

```sh
sh scripts/r01-queries.sh <path> [tenant_field]
sh scripts/r03-cache-keys.sh <path> [tenant_field]
```

Output: `file:line: RULE message`. Exit 0 no findings, 1 findings, 2 usage error. The tenant field
defaults to `tenant_id`. Both are heuristics: confirm each finding by reading the code.

## Limits

Covers rules SK087-R01 and SK087-R03 only. Use on your own code; it does not test a live system.
