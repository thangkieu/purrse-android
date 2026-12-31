#!/usr/bin/env bash
# Signs an APK with the Purrse key. Usage: sign-apk.sh in.apk out.apk
# Reads the key from PURRSE_KEYSTORE_FILE and PURRSE_KEYSTORE_PASSWORD.
set -euo pipefail
apksigner=$(ls "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)
"$apksigner" sign --ks "$PURRSE_KEYSTORE_FILE" --ks-key-alias purrse --ks-pass env:PURRSE_KEYSTORE_PASSWORD --out "$2" "$1"
