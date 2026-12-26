#!/usr/bin/env bash
set -eo pipefail

KEYSTORE_OUT="${KEYSTORE_OUT:-debug.keystore}"
REPO_BASE64_FILE="${REPO_BASE64_FILE:-debug.keystore.base64}"
CACHE_KEYSTORE="${CACHE_KEYSTORE:-.ci-cache/debug.keystore}"
OUTPUT_FILE="${GITHUB_OUTPUT:-/dev/null}"

save_cache="false"
mode=""

if [ -n "${DEBUG_KEYSTORE_BASE64:-}" ]; then
  printf '%s' "$DEBUG_KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d > "$KEYSTORE_OUT"
  mode="secret"
  echo "Using DEBUG_KEYSTORE_BASE64 secret for upgrade-in-place signing."
elif [ -f "$REPO_BASE64_FILE" ]; then
  tr -d '[:space:]' < "$REPO_BASE64_FILE" | base64 -d > "$KEYSTORE_OUT"
  mode="repo_base64"
  echo "Using repository debug.keystore.base64 for upgrade-in-place signing."
elif [ -s "$CACHE_KEYSTORE" ]; then
  cp "$CACHE_KEYSTORE" "$KEYSTORE_OUT"
  mode="cache_hit"
  echo "Using cached .ci-cache/debug.keystore for upgrade-in-place signing."
  echo "::warning::Using cached fallback debug.keystore. Add DEBUG_KEYSTORE_BASE64 secret (or keep debug.keystore.base64) for permanent signing across 60-day inactivity or 10 GB cache limits."
else
  mkdir -p "$(dirname "$CACHE_KEYSTORE")"
  keytool -genkeypair \
    -keystore "$CACHE_KEYSTORE" \
    -storetype PKCS12 \
    -alias androiddebugkey \
    -storepass android \
    -keypass android \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
  cp "$CACHE_KEYSTORE" "$KEYSTORE_OUT"
  save_cache="true"
  mode="generated"
  echo "Generated new fallback debug.keystore and marked it for caching."
  echo "::warning::No secret or repo debug.keystore.base64 found; generated and caching a fallback debug.keystore. Add DEBUG_KEYSTORE_BASE64 secret for permanent signing."
fi

if [ ! -s "$KEYSTORE_OUT" ]; then
  echo "::error::$KEYSTORE_OUT is missing or empty."
  exit 1
fi

keytool -list -keystore "$KEYSTORE_OUT" -storepass android >/dev/null
keytool -list -v -keystore "$KEYSTORE_OUT" -storepass android | grep -E 'Alias name:|SHA256:' || true

echo "mode=$mode" >> "$OUTPUT_FILE"
echo "save_cache=$save_cache" >> "$OUTPUT_FILE"
