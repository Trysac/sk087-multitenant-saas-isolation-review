# Usage

```sh
tenant-review scan <path> [--tenant-field tenant_id] [--format json|md]
```

The CLI class is `io.github.trysac.multitenant_saas_isolation_review.Main`; run it with
`java -cp target/classes <class> scan ...` after `mvn -q compile`.

## Arguments

| Argument | Meaning |
|---|---|
| `scan <path>` | Directory or single file to scan. Reads `*.java`, `*.sql`, `*.yml`, `*.yaml`, `*.properties`. Folders named `target`, `.git` and `node_modules` are skipped. |
| `--tenant-field NAME` | Tenant column or field name, default `tenant_id`. A rule treats the tenant as present when the name or its camelCase form (`tenantId`) appears in the checked statement. |
| `--format json\|md` | Output format, default `md`. |

## Behaviour

- A project is multi-tenant when any scanned file mentions `tenant` or the tenant field. Otherwise the
  result is empty and the exit code is 0.
- Findings are sorted by file, line and rule; two runs on the same input give identical bytes.
- Limits: 20,000 files, 2 MiB per file, 64 MiB in total, depth 64. Exceeding one exits with 2.
- The scan reads files only: no network, no environment reads, no execution of the analysed code.

## Output

JSON: `tool`, `tenantField`, `count` and `findings` (`file`, `line`, `rule`, `layer`, `message`).
Markdown: findings grouped by layer (Database, Cache, Storage, Queue, Context).

## Exit codes

- `0` no findings
- `1` findings
- `2` usage error (unknown command or option, bad format, invalid tenant field, missing path) or an
  input error (missing path, size limit)
