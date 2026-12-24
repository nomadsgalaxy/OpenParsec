#!/usr/bin/env bash
# Signs a release APK with the rotated key and checks the result.
#
# The old key was public in this repo until v0.2.0, so releases carry an APK
# Signature Scheme v3 lineage from the old certificate to the new one. Installed
# copies can update, and the old key on its own can't sign an update after that.
#
# Usage: sign-release.sh <unsigned.apk> <signed.apk>
set -euo pipefail

in=$1
out=$2
for v in SIGNING_KEYSTORE_B64 SIGNING_KEYSTORE_PASSWORD SIGNING_LINEAGE_B64 \
         OLD_SIGNING_KEYSTORE_B64 NEW_CERT_SHA256; do
  [ -n "${!v:-}" ] || { echo "::error::$v is not set, so this release can't be signed." >&2; exit 1; }
done

tools="${ANDROID_HOME:?}/build-tools/34.0.0"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
umask 077
base64 -d <<<"$SIGNING_KEYSTORE_B64" > "$tmp/new.p12"
base64 -d <<<"$SIGNING_LINEAGE_B64" > "$tmp/lineage.bin"
base64 -d <<<"$OLD_SIGNING_KEYSTORE_B64" > "$tmp/old.keystore"

# Without --rotation-min-sdk-version 28, Android 9 to 12L would stay on the old key.
"$tools/apksigner" sign \
  --ks "$tmp/old.keystore" --ks-key-alias openparsec --ks-pass pass:openparsec \
  --next-signer \
  --ks "$tmp/new.p12" --ks-key-alias openparsec --ks-pass env:SIGNING_KEYSTORE_PASSWORD \
  --lineage "$tmp/lineage.bin" --rotation-min-sdk-version 28 \
  --out "$out" "$in"

"$tools/zipalign" -c -p 4 "$out"
certs=$("$tools/apksigner" verify --min-sdk-version 28 --print-certs "$out")
signers=$(grep -oP 'certificate SHA-256 digest: \K[0-9a-f]+' <<<"$certs" | sort -u)
if [ "$signers" != "$NEW_CERT_SHA256" ]; then
  echo "::error::Signed by '$signers', expected only $NEW_CERT_SHA256." >&2
  exit 1
fi
lineage=$("$tools/apksigner" lineage --in "$out" --print-certs)
# Checks the old signer, which is the first entry. Without the permission
# capability, updates fail with INSTALL_FAILED_DUPLICATE_PERMISSION, because the
# app declares a signature permission (androidx.core adds it). With the rollback
# capability, the old key could still sign an update.
for want in 'installed data:true' 'permission:true' 'rollback:false'; do
  cap=${want%:*}
  if ! grep -m1 "Has $cap capability" <<<"$lineage" | grep -q "${want#*:}\$"; then
    echo "::error::The old signer's '$cap' capability must be ${want#*:}. Fix the lineage." >&2
    exit 1
  fi
done
echo "Signed by $signers"
