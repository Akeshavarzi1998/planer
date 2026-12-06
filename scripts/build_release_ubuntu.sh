#!/usr/bin/env bash
# Builds the APK with Ubuntu packages (aapt, dalvik-exchange, zipalign, apksigner)
# and a Robolectric android-all jar (API 34) as android.jar.
set -euo pipefail
root="${1:?project root}"; android_jar="${2:?android.jar}"; vcode="${3:?versionCode}"; vname="${4:?versionName}"; out="${5:?output apk}"
b="$root/build/alt"; rm -rf "$b"; mkdir -p "$b/classes" "$b/gen"
src="$root/app/src/main"
mapfile -t java_sources < <(find "$src/java" -type f -name '*.java' | sort)
java -jar "$root/tools/ecj-3.40.0.jar" -1.8 -proc:none -nowarn -classpath "$android_jar" -d "$b/classes" "${java_sources[@]}"
dalvik-exchange --dex --min-sdk-version=21 --output="$b/classes.dex" "$b/classes"
aapt package -f --auto-add-overlay -M "$src/AndroidManifest.xml" -S "$src/res" -A "$src/assets" -I "$android_jar" \
  --min-sdk-version 21 --target-sdk-version 36 --version-code "$vcode" --version-name "$vname" -F "$b/unsigned.apk"
# which store this APK is for (rating prompt opens that store): STORE=bazaar|myket|play; a Myket key means Myket
store="${STORE:-}"; if [ -z "$store" ]; then if [ "${KS_ALIAS:-}" = "myket" ]; then store=myket; else store=bazaar; fi; fi
mkdir -p "$b/assets" && printf '%s' "$store" > "$b/assets/store.txt"
( cd "$b" && zip -q unsigned.apk classes.dex && zip -q -0 unsigned.apk assets/store.txt ); echo "store: $store"
zipalign -f -p 4 "$b/unsigned.apk" "$b/aligned.apk"
# default = Bazaar key (never change it). Other stores: KS=<keystore> KS_ALIAS=<alias> KS_PASS=<password file>
ks="${KS:-$root/.signing/persian-planner-release.jks}"; ks_alias="${KS_ALIAS:-androiddebugkey}"; ks_pass="${KS_PASS:-$root/.signing/password.txt}"
apksigner sign --ks "$ks" --ks-key-alias "$ks_alias" \
  --ks-pass "file:$ks_pass" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false \
  --min-sdk-version 21 --out "$b/signed.apk" "$b/aligned.apk"
zipalign -c -p 4 "$b/signed.apk"
apksigner verify --print-certs "$b/signed.apk" | grep -i "sha-256" 
mkdir -p "$(dirname "$out")"; mv "$b/signed.apk" "$out"; echo "built $out"
