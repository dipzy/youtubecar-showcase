#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ ! -f local.properties ]] || ! grep -q YOUTUBE_API_KEY local.properties 2>/dev/null; then
  echo "Aviso: local.properties sem YOUTUBE_API_KEY — pesquisa desativada; Partilhar funciona."
fi
./gradlew :app:assembleDebug
echo "APK: app/build/outputs/apk/debug/app-debug.apk"