#!/usr/bin/env bash
# Writes the release keystore from the KEYSTORE_B64 secret to $1 (outside the repo).
set -euo pipefail
out="${1:?usage: decode-keystore.sh <output path>}"
if [[ -z "${KEYSTORE_B64:-}" ]]; then echo "KEYSTORE_B64 secret is missing" >&2; exit 1; fi
printf '%s' "$KEYSTORE_B64" | base64 --decode > "$out"
chmod 600 "$out"
