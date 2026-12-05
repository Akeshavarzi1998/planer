#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "$0")/.." && pwd -P)"
sdk_root="$project_root/tools/android-sdk"
sdkmanager="$sdk_root/cmdline-tools/latest/bin/sdkmanager"
commandline_url="https://dl.google.com/android/repository/commandlinetools-linux-10406996_latest.zip"

mkdir -p "$sdk_root"

if [[ ! -x "$sdkmanager" ]]; then
  staging="$(mktemp -d)"
  archive="$staging/commandline-tools.zip"
  trap 'rm -rf "$staging"' EXIT
  curl --fail --location --retry 3 --output "$archive" "$commandline_url"
  unzip -q "$archive" -d "$staging/unpacked"
  mkdir -p "$sdk_root/cmdline-tools/latest"
  cp -R "$staging/unpacked/cmdline-tools/." "$sdk_root/cmdline-tools/latest/"
fi

yes | "$sdkmanager" --sdk_root="$sdk_root" --licenses >/dev/null || true
"$sdkmanager" --sdk_root="$sdk_root" \
  "platforms;android-34" \
  "build-tools;34.0.0" \
  "platform-tools"

test -f "$sdk_root/platforms/android-34/android.jar"
test -x "$sdk_root/build-tools/34.0.0/aapt2"
test -x "$sdk_root/build-tools/34.0.0/d8"
test -x "$sdk_root/build-tools/34.0.0/zipalign"
test -x "$sdk_root/build-tools/34.0.0/apksigner"

printf '%s\n' "Android SDK ready: $sdk_root"
