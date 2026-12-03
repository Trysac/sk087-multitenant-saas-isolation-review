# Rules

All rules are heuristics over text lines and statement windows (up to 12 lines until parentheses
balance). They never parse or run the code, so review every finding.

## SK087-R01

- What: a native query, `@Query`, `createQuery`/`createNativeQuery` call or a SQL statement
  (`select`, `update`, `delete`, `with`) in a `.sql` file without a condition on the tenant field.
- Why: a query without the tenant condition returns rows of every customer.
- Fix: add `and tenant_id = :tenantId`, a Hibernate filter or a row-level security policy.
- Caveat: tenant scoping done outside the statement (RLS, a session variable) is not seen.

## SK087-R02

- What: a `findAll(` or `findById(` call or declaration whose line does not mention the tenant.
- Why: these repository methods ignore the tenant.
- Fix: use `findAllByTenantId`, `findByIdAndTenantId` or a tenant specification.
- Caveat: files that use `enableFilter` or `@Filter` are treated as scoped and skipped.

## SK087-R03

- What: `@Cacheable`, `@CachePut` or `@CacheEvict` whose attributes do not mention the tenant.
- Why: a shared key such as `#id` lets one customer read another customer's cached value.
- Fix: key = `#tenantId + ':' + #id`, or a key generator that adds the tenant.
- Caveat: `allEntries = true` evictions are ignored; a key generator whose name has no tenant is
  flagged.

## SK087-R04

- What: a path built with a string ending in `/` plus a value, or `Paths.get`, `Path.of`,
  `new File...` and `.resolve` with dynamic parts, without the tenant in the statement.
- Why: files of different customers end up in one folder and can be guessed or overwritten.
- Fix: `Path.of(root, tenantId, name)` and check that the result stays below the tenant folder.
- Caveat: a tenant folder resolved on an earlier line is not seen.

## SK087-R05

- What: `convertAndSend`, `sendMessage`, `kafkaTemplate.send` or `jmsTemplate.send` without the
  tenant in the call.
- Why: consumers cannot tell whose message they handle, or queues are shared.
- Fix: put the tenant in the routing key, topic prefix, partition key or a message header.
- Caveat: a payload object that carries the tenant itself is not seen.

## SK087-R06

- What: a `ThreadLocal` in a file that mentions the tenant, when the file never calls `remove()`
  or `clear()`, or when the project uses async code and has no `TaskDecorator`,
  `InheritableThreadLocal`, `TransmittableThreadLocal` or `ContextSnapshot`.
- Why: pooled threads keep the previous tenant, and async threads do not see the current one.
- Fix: clear in a `finally` block or filter, and wrap executors with a decorator that copies the
  tenant.
- Caveat: async detection looks for `@Async`, `ExecutorService`, `CompletableFuture`, `Executors`.
