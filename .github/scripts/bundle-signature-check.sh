#!/usr/bin/env bash
# Checks that an app bundle for Google Play is signed, and not with the debug key. The build itself doesn't fail
# without a key. Shows the key's fingerprints, to compare with the upload key in Play Console under App signing.
#
#   bash .github/scripts/bundle-signature-check.sh app.aab
set -euo pipefail

bundle=${1:?Give the .aab file}
fail() { echo "::error title=App bundle::$1"; exit 1; }

# It also succeeds for a file without a signature, and then only says so.
verified=$(jarsigner -verify "$bundle") || fail "The signature of $bundle is broken."
grep -q "jar verified" <<< "$verified" || fail "$bundle isn't signed. Check the RELEASE_ secrets (docs/releasing.md)."

certificate=$(keytool -printcert -jarfile "$bundle")
if grep -q "CN=Android Debug" <<< "$certificate"; then fail "$bundle is signed with the debug key."; fi
{
  echo "### App bundle for Google Play"
  echo "Signed with the key:"
  grep -oE "SHA(1|256): [0-9A-F:]+" <<< "$certificate" | sed 's/^/- /'
} | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
