#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "$0")/.." && pwd -P)"
html="$project_root/app/src/main/assets/index.html"
manifest="$project_root/app/src/main/AndroidManifest.xml"
activity="$project_root/app/src/main/java/com/local/persianplanner/MainActivity.java"
native_bridge="$project_root/app/src/main/java/com/local/persianplanner/LocalNotificationsBridge.java"
js_bridge="$project_root/app/src/main/assets/capacitor-bridge.js"

rg -q "frame-src 'none'" "$html"
rg -q 'id:2000000000' "$html"
rg -q "reason==='exact'" "$html"
rg -U -q 'if\(!ok\)\{[^}]*return;' "$html"
! rg -q 'HORIZON|slice\(0,300\)' "$html"

rg -q 'android:allowBackup="false"' "$manifest"
rg -q 'android:usesCleartextTraffic="false"' "$manifest"
rg -q 'MIXED_CONTENT_NEVER_ALLOW' "$activity"
rg -q 'shouldOverrideUrlLoading' "$activity"
rg -q 'file:///android_asset/' "$activity"

rg -q 'exactAlarm' "$native_bridge"
rg -q 'exactAlarm' "$js_bridge"

printf '%s\n' "Code-review regression checks passed"
