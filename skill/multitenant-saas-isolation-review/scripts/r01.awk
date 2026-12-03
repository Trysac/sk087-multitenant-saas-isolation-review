# SK087-R01 (lite): query without a tenant condition. Heuristic, line based.
BEGIN {
  field = tolower(field)
  compact = field
  gsub(/_/, "", compact)
  capturing = 0
  sqlbuf = ""
}
function hastenant(text,   low) {
  low = tolower(text)
  return index(low, field) > 0 || index(low, compact) > 0
}
function flush() {
  if (!hastenant(buffer)) {
    print FILENAME ":" startline ": SK087-R01 query has no condition on the " field " field"
  }
  capturing = 0
  buffer = ""
}
function sqlflush(   head) {
  head = tolower(sqlbuf)
  if (head ~ /^[ \t]*(select|update|delete|with)[^a-z0-9_]/ && !hastenant(head)) {
    print FILENAME ":" sqlstart ": SK087-R01 query has no condition on the " field " field"
  }
  sqlbuf = ""
}
FILENAME ~ /\.sql$/ {
  if ($0 ~ /^[ \t]*--/) next
  if (sqlbuf == "") {
    if ($0 ~ /^[ \t]*$/) next
    sqlstart = FNR
  }
  sqlbuf = sqlbuf " " $0
  if (index($0, ";") > 0) sqlflush()
  next
}
$0 ~ /^[ \t]*(\/\/|\*|\/\*)/ { next }
{
  if (capturing == 0 && ($0 ~ /@Query[ \t]*\(/ || $0 ~ /create(Native)?Query[ \t]*\(/)) {
    capturing = 1
    startline = FNR
    buffer = ""
    depth = 0
    seen = 0
  }
  if (capturing == 1) {
    buffer = buffer " " $0
    tmp = $0
    opens = gsub(/\(/, "", tmp)
    tmp = $0
    closes = gsub(/\)/, "", tmp)
    depth = depth + opens - closes
    seen++
    if (depth <= 0 || seen >= 12) flush()
  }
}
END {
  if (capturing == 1) flush()
  if (sqlbuf != "") sqlflush()
}
