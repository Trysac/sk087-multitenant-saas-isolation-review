#!/bin/sh
# SK087-R01 (lite): query without a tenant condition. Heuristic, reads files only.
# usage: r01-queries.sh <path> [tenant_field]
if [ $# -lt 1 ] || [ $# -gt 2 ]; then
  echo "usage: r01-queries.sh <path> [tenant_field]" >&2
  exit 2
fi
if [ ! -e "$1" ]; then
  echo "r01-queries.sh: path not found" >&2
  exit 2
fi
field=${2:-tenant_id}
case $field in
  "" | *[!A-Za-z0-9_]*)
    echo "r01-queries.sh: invalid tenant field" >&2
    exit 2
    ;;
esac
grep -rqi -e tenant -e "$field" "$1" || exit 0
here=$(dirname "$0")
result=$(find "$1" -type f \( -name '*.java' -o -name '*.sql' \) | sort | while IFS= read -r file; do
  awk -v field="$field" -f "$here/r01.awk" "$file"
done)
if [ -n "$result" ]; then
  printf '%s\n' "$result"
  exit 1
fi
exit 0
