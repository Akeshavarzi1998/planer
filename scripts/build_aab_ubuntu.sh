#!/usr/bin/env bash
# Builds the Google Play bundle (.aab) from the same sources as the APK.
# Needs: aapt2 (apt "aapt"), bundletool-all.jar (github.com/google/bundletool/releases), java, jarsigner,
# and build/alt/classes.dex from scripts/build_release_ubuntu.sh (run that first).
# usage: build_aab_ubuntu.sh <root> <android.jar> <bundletool.jar> <versionCode> <versionName> <out.aab>
set -euo pipefail
root="${1:?root}"; android_jar="${2:?android.jar}"; bt="${3:?bundletool.jar}"; vcode="${4:?code}"; vname="${5:?name}"; out="${6:?out.aab}"
src="$root/app/src/main"; b="$root/build/aab"; rm -rf "$b"; mkdir -p "$b"
test -f "$root/build/alt/classes.dex"
aapt2 compile --dir "$src/res" -o "$b/res.zip"
aapt2 link --proto-format -o "$b/linked.apk" -I "$android_jar" --manifest "$src/AndroidManifest.xml" -A "$src/assets" \
  --min-sdk-version 21 --target-sdk-version 36 --version-code "$vcode" --version-name "$vname" --auto-add-overlay "$b/res.zip"
# the rating prompt opens Google Play in this build
mkdir -p "$b/assets" && printf 'play' > "$b/assets/store.txt" && ( cd "$b" && zip -q -0 linked.apk assets/store.txt )
python3 "$root/tools-dev/aab/make_base.py" "$b/linked.apk" "$root/build/alt/classes.dex" "$b/base.zip"
java -jar "$bt" build-bundle --modules="$b/base.zip" --output="$b/unsigned.aab" --overwrite
cp "$b/unsigned.aab" "$b/signed.aab"
# Google Play refuses bundles signed with an "Android Debug" certificate (the Bazaar key is one),
# so the bundle is signed with the separate Play upload key. The Bazaar APK key is not touched.
jarsigner -keystore "$root/.signing/play-upload.jks" -storetype PKCS12 -storepass:file "$root/.signing/play-upload-password.txt" \
  -sigalg SHA256withRSA -digestalg SHA-256 "$b/signed.aab" upload
jarsigner -verify "$b/signed.aab" | tail -1
java -jar "$bt" validate --bundle="$b/signed.aab" | head -5
mkdir -p "$(dirname "$out")"; mv "$b/signed.aab" "$out"; echo "built $out"
