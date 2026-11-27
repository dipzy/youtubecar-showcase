#!/usr/bin/env bash
# SHA-1 da keystore debug para OAuth Android (Google Cloud Console).
set -e
KEYSTORE="${HOME}/.android/debug.keystore"
if [[ ! -f "$KEYSTORE" ]]; then
  echo "Keystore não encontrada: $KEYSTORE"
  exit 1
fi
keytool -list -v -keystore "$KEYSTORE" -alias androiddebugkey -storepass android -keypass android \
  | grep -A1 "SHA1"