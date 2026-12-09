#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "$0")/.." && pwd -P)"
sdk_root="$project_root/tools/android-sdk"
build_tools="$sdk_root/build-tools/34.0.0"
android_jar="$sdk_root/platforms/android-34/android.jar"
ecj="$project_root/tools/ecj-3.40.0.jar"
source_root="$project_root/app/src/main"
build_dir="$project_root/build/release"
classes_dir="$build_dir/classes"
dex_dir="$build_dir/dex"
compiled_res="$build_dir/compiled-res.zip"
unsigned_apk="$build_dir/persian-planner-unsigned.apk"
aligned_apk="$build_dir/persian-planner-aligned.apk"
signed_apk="$build_dir/persian-planner-signed.apk"
final_apk="$project_root/dist/persian-planner-v3.3.3.3.apk"
signing_dir="$project_root/.signing"
keystore="$signing_dir/persian-planner-release.jks"
password_file="$signing_dir/password.txt"
alias_name="androiddebugkey"
expected_cert_sha256="1e08a903aef9c3a721510b64ec764d01d3d094eb954161b62544ea8f187b5953"

test -x "$build_tools/aapt2"
test -x "$build_tools/d8"
test -x "$build_tools/zipalign"
test -x "$build_tools/apksigner"
test -f "$android_jar"
test -f "$ecj"
test -s "$source_root/assets/index.html"
test -s "$source_root/assets/capacitor-bridge.js"

if [[ "$build_dir" != "$project_root/build/release" ]]; then
  printf '%s\n' "Refusing unsafe build directory: $build_dir" >&2
  exit 1
fi
rm -rf "$build_dir"
mkdir -p "$classes_dir" "$dex_dir" "$project_root/dist" "$signing_dir"
chmod 700 "$signing_dir"

mapfile -t java_sources < <(find "$source_root/java" -type f -name '*.java' -print | sort)
java -jar "$ecj" -1.8 -proc:none -classpath "$android_jar" -d "$classes_dir" "${java_sources[@]}"

(
  cd "$classes_dir"
  zip -q -r "$build_dir/classes.jar" .
)

"$build_tools/d8" \
  --release \
  --min-api 21 \
  --lib "$android_jar" \
  --output "$dex_dir" \
  "$build_dir/classes.jar"

"$build_tools/aapt2" compile \
  --dir "$source_root/res" \
  -o "$compiled_res"

"$build_tools/aapt2" link \
  -o "$unsigned_apk" \
  -I "$android_jar" \
  --manifest "$source_root/AndroidManifest.xml" \
  --min-sdk-version 21 \
  --target-sdk-version 36 \
  --version-code 33004 \
  --version-name 3.3.3.3 \
  -A "$source_root/assets" \
  "$compiled_res"

zip -q -j "$unsigned_apk" "$dex_dir/classes.dex"
"$build_tools/zipalign" -f -p 4 "$unsigned_apk" "$aligned_apk"

test -s "$password_file" || { printf '%s\n' "Missing signing password file: $password_file" >&2; exit 1; }
test -s "$keystore" || { printf '%s\n' "Missing update signing key: $keystore" >&2; exit 1; }

"$build_tools/apksigner" sign \
  --ks "$keystore" \
  --ks-key-alias "$alias_name" \
  --ks-pass "file:$password_file" \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --v4-signing-enabled false \
  --out "$signed_apk" \
  "$aligned_apk"

"$build_tools/zipalign" -c -p 4 "$signed_apk"
"$build_tools/apksigner" verify --verbose "$signed_apk"
certs="$("$build_tools/apksigner" verify --print-certs "$signed_apk")"
[[ "${certs,,}" == *"$expected_cert_sha256"* ]] || { printf '%s\n' "Unexpected signing certificate" >&2; exit 1; }
unzip -tq "$signed_apk" >/dev/null
"$build_tools/aapt2" dump badging "$signed_apk" >/dev/null
mv "$signed_apk" "$final_apk"
"$build_tools/apksigner" verify "$final_apk"
test -s "$final_apk"

printf '%s\n' "Release APK built: $final_apk"
