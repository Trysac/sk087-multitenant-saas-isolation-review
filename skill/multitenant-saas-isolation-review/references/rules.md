# Lite rules

## SK087-R01

A native query, `@Query` or SQL statement without a condition on the tenant field. Fix with a tenant
condition, a Hibernate filter or row-level security.

## SK087-R03

A `@Cacheable`, `@CachePut` or `@CacheEvict` without the tenant in its attributes. Fix with a key like
`#tenantId + ':' + #id`.

Both scripts are line based; a tenant condition applied elsewhere is not seen.
