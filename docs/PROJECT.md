# Project record

## Objective

Review a Java multi-tenant SaaS for cross-tenant leaks in queries, caches, queues and file paths. Reads Java sources and SQL; reports rule IDs with file and line

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 417588 / 244298 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.5331 |

## Factory run sk087 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4595 | 128000 | 8412 | 0 | 0.6614 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4595 | 90792 | 0 | 8412 | 0.4590 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 8 | 1416 | 9870 | 64320 | 0.0453 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 12 | 4467 | 39735 | 123780 | 0.1564 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 10 | 6895 | 21802 | 100947 | 0.1336 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 8 | 1283 | 19126 | 79204 | 0.0686 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 31697 | 11445 | 0 | 0 | 0.0089 |

Total: $1.5331. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
