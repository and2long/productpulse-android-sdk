#!/usr/bin/env bash
set -euo pipefail
SDK_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$SDK_ROOT"
if [[ -n "${KTLINT_JAR:-}" ]]; then
    "${JAVA_BIN:-java}" -jar "$KTLINT_JAR" '**/*.kt' '**/*.kts'
else
    ktlint '**/*.kt' '**/*.kts'
fi
xmllint --noout productpulse/src/main/AndroidManifest.xml
bash -n gradlew
