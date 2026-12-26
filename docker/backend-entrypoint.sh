#!/usr/bin/env bash
set -euo pipefail

# If workspace backend sources are mounted, rebuild offline with pre-baked .m2 whenever sources differ.
if [ -d /workspace-src/src ] && [ -f /workspace-src/pom.xml ]; then
  CURRENT_HASH=$(find /workspace-src/src /workspace-src/pom.xml -type f | sort | xargs sha256sum | sha256sum | awk '{print $1}')
  BUILT_HASH=""
  if [ -f /app/.built_src_hash ]; then
    BUILT_HASH=$(cat /app/.built_src_hash)
  fi
  if [ "$CURRENT_HASH" != "$BUILT_HASH" ] || [ ! -f /app/target/cyclecount.jar ]; then
    echo "[backend] Source hash changed; rebuilding offline with mvn -o..."
    rm -rf /app/src
    cp /workspace-src/pom.xml /app/pom.xml
    cp -r /workspace-src/src /app/src
    mvn -B -o -f /app/pom.xml package -DskipTests
    echo "$CURRENT_HASH" > /app/.built_src_hash
  fi
fi

exec java -XX:MaxRAMPercentage=70.0 -jar /app/target/cyclecount.jar
