# Isolation checklist by layer

## Resolution of the tenant

- [ ] One place resolves the tenant (filter, token claim, context); handlers never read it from the body.
- [ ] A request without a tenant is rejected, not served with a default.

## Database

- [ ] Every `@Query` and native query has a tenant condition, or a filter or RLS policy applies.
- [ ] `findAll` and `findById` are replaced by tenant-scoped methods.
- [ ] Unique indexes include the tenant column.

## Cache

- [ ] Every `@Cacheable` key contains the tenant.
- [ ] Manual cache keys and key generators add the tenant.

## Queues

- [ ] Messages carry the tenant (header or routing key); consumers set the tenant context.

## Files

- [ ] Paths start with a tenant folder and are normalised; `..` is rejected.

## Threads and logs

- [ ] A tenant `ThreadLocal` is cleared in `finally` and copied to async executors.
- [ ] Log lines carry the tenant id and never data of another tenant.
