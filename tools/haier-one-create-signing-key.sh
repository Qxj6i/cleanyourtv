#!/usr/bin/env bash
set -euo pipefail

KEY_DIR="${HOME}/.haier-one-keys"
KEYSTORE="${KEY_DIR}/haier-one-release.p12"
BASE64_FILE="${KEY_DIR}/haier-one-release.base64"
ALIAS="haier-one"

if ! command -v keytool >/dev/null 2>&1; then
  echo "keytool was not found. Install a Java JDK (Termux: pkg install openjdk-21)." >&2
  exit 1
fi
if ! command -v base64 >/dev/null 2>&1; then
  echo "base64 was not found." >&2
  exit 1
fi
if [[ -e "$KEYSTORE" || -e "$BASE64_FILE" ]]; then
  echo "A HAIER ONE signing key already exists at $KEY_DIR; refusing to overwrite it." >&2
  echo "Back up and inspect the existing key before doing anything else." >&2
  exit 1
fi

umask 077
mkdir -p "$KEY_DIR"
chmod 700 "$KEY_DIR"

echo "Creating the owner-managed HAIER ONE release key."
echo "Choose a strong password and keep it in a password manager."
echo "The key and Base64 copy will remain in this private directory."
keytool -genkeypair -v \
  -storetype PKCS12 \
  -keystore "$KEYSTORE" \
  -alias "$ALIAS" \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=HAIER ONE Release"

chmod 600 "$KEYSTORE"
base64 < "$KEYSTORE" | tr -d '\r\n' > "$BASE64_FILE"
chmod 600 "$BASE64_FILE"

echo
echo "Key created successfully."
echo "Keystore: $KEYSTORE"
echo "Base64 secret file: $BASE64_FILE"
echo "Alias: $ALIAS"
echo "No secret value was printed."
echo "Keep two secure backups of the .p12 file; do not commit either file."
