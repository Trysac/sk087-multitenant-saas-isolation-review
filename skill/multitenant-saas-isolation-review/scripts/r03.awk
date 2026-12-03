# SK087-R03 (lite): cache key without tenant. Heuristic, line based.
BEGIN {
  field = tolower(field)
  compact = field
  gsub(/_/, "", compact)
  capturing = 0
}
function hastenant(text,   low) {
  low = tolower(text)
  return index(low, field) > 0 || index(low, compact) > 0
}
function flush() {
  if (buffer !~ /allEntries/ && !hastenant(buffer)) {
    print FILENAME ":" startline ": SK087-R03 cache key does not include the " field
  }
  capturing = 0
  buffer = ""
}
$0 ~ /^[ \t]*(\/\/|\*|\/\*)/ { next }
{
  if (capturing == 0 && $0 ~ /@(Cacheable|CachePut|CacheEvict)/) {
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
    if (seen == 1 && opens == 0) flush()
    else if (depth <= 0 || seen >= 12) flush()
  }
}
END {
  if (capturing == 1) flush()
}
