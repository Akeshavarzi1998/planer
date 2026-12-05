#!/usr/bin/env bash
set -euo pipefail

source_apk="${1:?Uploaded APK path required}"
project_root="$(cd "$(dirname "$0")/.." && pwd -P)"
assets_dir="$project_root/app/src/main/assets"
res_dir="$project_root/app/src/main/res"

test -f "$source_apk"
mkdir -p "$assets_dir"

unzip -p "$source_apk" assets/index.html > "$assets_dir/index.html"
node "$project_root/scripts/patch_index.js" "$assets_dir/index.html"

for density in mdpi hdpi xhdpi xxhdpi xxxhdpi; do
  mkdir -p "$res_dir/mipmap-$density"
  unzip -p "$source_apk" "res/mipmap-${density}-v4/ic_launcher.png" \
    > "$res_dir/mipmap-$density/ic_launcher.png"
  unzip -p "$source_apk" "res/mipmap-${density}-v4/ic_launcher_foreground.png" \
    > "$res_dir/mipmap-$density/ic_launcher_foreground.png"
done

test -s "$assets_dir/index.html"
rg -q 'src="\./capacitor-bridge\.js"' "$assets_dir/index.html"
rg -q 'Date\.now\(\)\+5000' "$assets_dir/index.html"

printf '%s\n' "Uploaded Persian Planner UI imported"
