#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="${HOME}/Desktop/FetchUp-Signing-Keys"
mkdir -p "$OUT_DIR"

if ! command -v keytool >/dev/null 2>&1; then
  echo "ERROR: keytool (Java JDK) not found. Install JDK 17 first."
  exit 1
fi

KEYSTORE="${OUT_DIR}/fetchup-release.jks"
ALIAS="fetchup"

if [ -f "$KEYSTORE" ]; then
  echo "WARNING: $KEYSTORE already exists."
  read -r -p "Overwrite? (y/N): " ANS
  if [[ "$ANS" != "y" && "$ANS" != "Y" ]]; then
    echo "Keeping existing keystore."
    exit 0
  fi
  rm -f "$KEYSTORE"
fi

PASSWORD=$(LC_ALL=C tr -dc 'A-HJ-NP-Za-km-z2-9' </dev/urandom | head -c 24)

keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storepass "$PASSWORD" \
  -keypass "$PASSWORD" \
  -dname "CN=FetchUp, OU=Android, O=Tombytee, L=India, C=IN"

if base64 -w0 "$KEYSTORE" >/dev/null 2>&1; then
  base64 -w0 "$KEYSTORE" > "${OUT_DIR}/KEYSTORE_BASE64.txt"
else
  base64 < "$KEYSTORE" | tr -d '\n' > "${OUT_DIR}/KEYSTORE_BASE64.txt"
fi

printf '%s' "$ALIAS" > "${OUT_DIR}/KEY_ALIAS.txt"
printf '%s' "$PASSWORD" > "${OUT_DIR}/KEY_PASSWORD.txt"
printf '%s' "$PASSWORD" > "${OUT_DIR}/KEYSTORE_PASSWORD.txt"

echo ""
echo "SUCCESS! Copy-paste files created in: $OUT_DIR"
echo "Open: https://github.com/Tombytee/FetchUp-Droid/settings/secrets/actions"
echo "Add: KEY_ALIAS, KEY_PASSWORD, KEYSTORE_PASSWORD, KEYSTORE_BASE64"
echo "Keep fetchup-release.jks backed up privately. NEVER commit it to GitHub."
