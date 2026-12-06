#!/usr/bin/env bash
# Reads `apksigner verify --print-certs` output on stdin and fails unless the signer's
# SHA-256 equals $BECOMING_CERT_SHA256. A wrong key must never ship: it would force
# an uninstall and wipe the phone's data.
set -euo pipefail
norm() { tr -d ':[:space:]' | tr '[:upper:]' '[:lower:]'; }
pinned=$(printf '%s' "${BECOMING_CERT_SHA256:-}" | norm)
actual=$(grep -m1 'certificate SHA-256 digest:' | sed 's/.*digest://' | norm || true)
if [[ -z "$pinned" || -z "$actual" || "$pinned" != "$actual" ]]; then
  echo "Signing certificate does not match the pinned fingerprint (got '${actual:-none}')" >&2
  exit 1
fi
echo "Signing certificate OK: $actual"
