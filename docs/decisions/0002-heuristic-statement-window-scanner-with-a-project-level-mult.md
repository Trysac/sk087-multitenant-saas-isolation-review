# Heuristic statement-window scanner with a project-level multi-tenancy gate

Status: accepted (generated, pending human review)

## Context

The tenant-review CLI must find cross-tenant leaks in Java and SQL deterministically, without a Java parser dependency, without network or environment reads and without executing the analysed code. The standard library is the only allowed dependency set.

## Decision

Scan files as text. Each rule is a regular expression on a line, optionally widened to a statement window of up to 12 lines until parentheses balance. A tenant condition is the configured field name or its camelCase form inside that window. A project counts as multi-tenant only if some scanned file, including yml or properties files, mentions the tenant, otherwise the result is empty. R06 uses file-level cleanup detection and project-level propagation detection, and only when async code exists. Sizes, file count and depth are capped and violations raise a typed error with a stable code.

## Consequences

The tool is small, fast, reproducible and dependency free, and the Lite skill can mirror R01 and R03 in awk. Heuristics produce false positives (tenant scoping done by RLS or on another line) and misses (tenant carried inside a payload object); each rule documents its caveat in docs/rules.md.
