#!/usr/bin/env bash
set -euo pipefail

# Restores debug.keystore from debug.keystore.base64 (preserving Firebase/App Check fingerprints)
# or generates a standard Android debug keystore if neither file is present.
if [ ! -f debug.keystore ]; then
  if [ -f debug.keystore.base64 ]; then
    base64 -d debug.keystore.base64 > debug.keystore
    echo "Restored debug.keystore from debug.keystore.base64"
  else
    keytool -genkeypair -v \
      -keystore debug.keystore \
      -storepass android \
      -alias androiddebugkey \
      -keypass android \
      -keyalg RSA \
      -keysize 2048 \
      -validity 10000 \
      -dname "CN=Android Debug,O=Android,C=US"
    echo "Generated new debug.keystore"
  fi
else
  echo "debug.keystore already exists"
fi

# Optionally restore a release upload keystore from RELEASE_KEYSTORE_BASE64 env var
if [ -n "${RELEASE_KEYSTORE_BASE64:-}" ] && [ ! -f my-upload-key.jks ]; then
  echo "$RELEASE_KEYSTORE_BASE64" | base64 -d > my-upload-key.jks
  echo "Restored my-upload-key.jks from RELEASE_KEYSTORE_BASE64"
fi
