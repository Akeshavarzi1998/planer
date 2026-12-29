#!/usr/bin/env bash
set -euo pipefail

apk="${1:?APK path required}"
build_tools="${ANDROID_BUILD_TOOLS:?ANDROID_BUILD_TOOLS required}"
aapt2="$build_tools/aapt2"
apksigner="$build_tools/apksigner"

test -f "$apk"
test -x "$aapt2"

badging="$($aapt2 dump badging "$apk")"
permissions="$($aapt2 dump permissions "$apk")"
xml="$($aapt2 dump xmltree "$apk" --file AndroidManifest.xml)"
dex="$(unzip -p "$apk" classes.dex | strings -a)"
contents="$(unzip -Z1 "$apk")"
bridge="$(unzip -p "$apk" assets/capacitor-bridge.js 2>/dev/null || true)"
html="$(unzip -p "$apk" assets/index.html)"

[[ "$badging" == *"name='com.local.persianplanner'"* ]]
[[ "$badging" == *"versionCode='35001'"* ]]
[[ "$badging" == *"versionName='3.5.1'"* ]]
[[ "$badging" == *"targetSdkVersion:'36'"* ]]
[[ "$permissions" == *"android.permission.POST_NOTIFICATIONS"* ]]
[[ "$permissions" == *"android.permission.RECEIVE_BOOT_COMPLETED"* ]]
[[ "$permissions" == *"android.permission.SCHEDULE_EXACT_ALARM"* ]]
[[ "$xml" == *"com.local.persianplanner.AlarmReceiver"* ]]
[[ "$xml" == *"com.local.persianplanner.BootReceiver"* ]]
[[ "$xml" == *"com.local.persianplanner.CacheFileProvider"* ]]
[[ "$xml" == *"com.local.persianplanner.PlannerWidgetProvider"* ]]
[[ "$xml" == *"com.local.persianplanner.PlannerWidgetService"* ]]
[[ "$xml" == *"com.local.persianplanner.WidgetActionReceiver"* ]]
[[ "$xml" == *"android.appwidget.provider"* ]]
[[ "$dex" == *"WidgetStore"* ]]
[[ "$contents" == *"res/xml/planner_widget_info.xml"* ]]
[[ "$html" == *"widgetSyncJson"* ]]
[[ "$html" == *"slotStep"* ]]
[[ "$html" == *"./compat.js"* && "$contents" == *"assets/compat.js"* ]]
[[ "$dex" == *"exitApp"* ]]
[[ "$contents" == *"assets/fonts/Vazirmatn.woff2"* ]]
[[ "$dex" == *"LocalNotificationsBridge"* ]]
[[ "$dex" == *"AlarmScheduler"* ]]
[[ "$dex" == *"NotificationPublisher"* ]]
[[ "$dex" == *"AlarmManager"* ]]
[[ "$dex" == *"NotificationChannel"* ]]
[[ "$contents" == *"assets/capacitor-bridge.js"* ]]
[[ "$contents" == *"res/raw/planner_soft.ogg"* ]]
[[ "$contents" == *"res/raw/planner_bright.ogg"* ]]
[[ "$contents" == *"res/raw/planner_alert.ogg"* ]]
[[ "$bridge" == *"checkPermissions"* ]]
[[ "$bridge" == *"requestPermissions"* ]]
[[ "$bridge" == *"getPending"* ]]
[[ "$bridge" == *"Filesystem"* ]]
[[ "$bridge" == *"Share"* ]]
[[ "$html" == *"./capacitor-bridge.js"* ]]
[[ "$html" == *"id:2000000000"* ]]

test -x "$apksigner"
"$apksigner" verify --verbose "$apk"
certs="$($apksigner verify --print-certs "$apk")"
[[ "$certs" == *"d67e4c2b9c607f48c195c81501d3844df3b286f4b1702a52200eaadccc629840"* ]]

printf '%s\n' "APK contract passed: $apk"
