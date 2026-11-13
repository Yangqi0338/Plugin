#!/bin/bash
# 扫描 getter/setter 缺 JavaDoc

find . -type f -name "*.java" | while read file; do
    awk '
    /^[[:space:]]*\/\*\*/ { in_javadoc=1; next }
    /^[[:space:]]*\*\// { in_javadoc=0; next }
    in_javadoc { next }
    /^[[:space:]]*public[[:space:]]+[^(]+[[:space:]]+(get|set)[A-Z][a-zA-Z0-9_]*[[:space:]]*\(/ {
        if (!in_javadoc && prev !~ /\/\*\*/) {
            print FILENAME ":" NR ":" $0
        }
    }
    { prev = $0 }
    ' "$file"
done | head -200
