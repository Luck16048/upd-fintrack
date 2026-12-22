#!/bin/sh
# Generuje config.js ze zmiennych środowiskowych kontenera:
#   API_URL           - adres backendu widziany z przeglądarki
#   FIREBASE_CONFIG   - obiekt JSON z konsoli Firebase (puste = tryb bez logowania)
#   AUTH_EMULATOR_URL - np. http://localhost:9099 przy pracy z emulatorem
TARGET="${CONFIG_TARGET:-/usr/share/nginx/html/config.js}"
if [ -n "$AUTH_EMULATOR_URL" ]; then EMU="'$AUTH_EMULATOR_URL'"; else EMU="null"; fi
cat > "$TARGET" <<CONFIG
window.APP_CONFIG = {
  apiUrl: '${API_URL:-http://localhost:8080}',
  firebase: ${FIREBASE_CONFIG:-null},
  authEmulator: ${EMU},
};
CONFIG
