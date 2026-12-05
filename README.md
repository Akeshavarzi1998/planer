# Persian Planner 1.1.0 — fixed build

This source contains the report navigation, resume/current-time, timed recurring task,
and notification sound fixes. Android `versionCode` is `11001` and `versionName` remains `1.1.0`.

## Build

1. Run `bash scripts/install_android_tools.sh` once.
2. Run `bash scripts/test_java.sh`.
3. Run `bash scripts/build_release.sh`.

The APK is written to `dist/persian-planner-v1.1.0.apk`.

The included update keystore uses alias and passwords documented in
`.signing/README.txt`. Its certificate SHA-1 is:

`5D:08:26:4B:44:E0:E5:3F:BC:CC:70:B4:F0:16:47:4C:C6:C5:AB:5C`

This is a publicly known debug key and should only be kept to preserve update
compatibility with the already-installed application.
