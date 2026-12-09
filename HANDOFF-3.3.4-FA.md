# تحویل فنی ۳.۳.۴ – نام نمایشی 3.3.3.3 (versionCode 33004) – بعد از 3.3.3 (commit 9d8cde1)

## داده و ذخیره
- `plannerEntries` حالا فشرده است: `{slotStep, savedAt, ep: packEntries(entries), ...}`. `applyData` اگر `entries` نبود `ep` را با `unpackEntries` باز می‌کند. پشتیبان‌ها هنوز `entries` ساده دارند.
- نسخهٔ دوم در `filesDir/planner-data.json` با `PlannerNative.dataWrite/dataRead` (نوشتن اتمی). `loadAll` هر کدام `savedAt` تازه‌تری داشت را برمی‌دارد.
- کش‌ها روی `DATA_REV`: `dataDays`, `oldDayAgg`, `usedTagList`. گزارش صفحه‌بندی شده (`RS.d/RS.p`، «نمایش بیشتر»). audit فقط ±۶۰ روز.
- تست‌ها برای خواندن داده از `storedData()` (tests/test_app_behaviors.js) استفاده می‌کنند؛ helpers پرسوناها `data()` هم `ep` را باز می‌کند.

## تنظیمات
- جستجو (`#setSearchIn`)، هر بخش صفحه‌ای جدا (`.inPage`، برگشت با `plannerBack`/Escape)، گروه‌ها `.setGroup`، میان‌بُرها فقط در accFeatures.
- رفع: کلیک گزینه‌های `#accGrid` (prefClick)، کلید روشن در حالت تیره، `motionDemo` با pointer-events:none.

## ابزارک و صفحه‌ها
- فلش‌های ابزارک لیست: ImageView با `wq_chev_prev` (راست، رو به راست) و `wq_chev_next` (چپ، رو به چپ). متن ‹ › در RTL آینه می‌شد.
- `widget_section.xml` + `grouped()` در PlannerWidgetService؛ کلید سیستم `widgetGroups` (پیش‌فرض روشن).
- کارت «همین الان»: `dayClHTML(checklistRefFor(g))` و تیک برای کار بعدی؛ feat `nowCl`.
- `#mPer`/`#yPer` بالای تقویم؛ feat `perTop`.
- `APP_VERSION='3.3.4'`؛ نسخه در About از `storeJson().version`.

## نسخهٔ بعد
versionCode باید بیشتر از 33004 باشد؛ manifest، package.json، scripts/build_release.sh، HANDOFF_MANIFEST.json، tests/test_apk_contract.sh و tools-dev/tests-extra/contract_myket.sh را عوض کنید.

## نام نسخه
به خواست کاربر versionName = `3.3.3.3` (manifest، APP_VERSION، build_release.sh، هر دو contract)، versionCode = 33004. package.json: `3.3.3-3` (npm نسخهٔ چهاربخشی نمی‌پذیرد).
