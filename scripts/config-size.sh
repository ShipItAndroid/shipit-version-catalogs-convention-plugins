#!/usr/bin/env bash
# Prints the size of the duplicated vs shared build config.
# Run from the demo root: bash scripts/config-size.sh
set -euo pipefail
cd "$(dirname "$0")/.."

echo "== Before: copy-pasted module build files"
wc -l before/*/build.gradle.kts

echo
echo "== After: module build files"
wc -l after/*/build.gradle.kts

echo
echo "== After: shared files (catalog + build-logic)"
wc -l gradle/libs.versions.toml \
    build-logic/settings.gradle.kts \
    build-logic/convention/build.gradle.kts \
    build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt

echo
echo "== Diff of one module, before -> after"
git diff --no-index --stat \
    before/feature-cart/build.gradle.kts \
    after/feature-cart/build.gradle.kts || true
