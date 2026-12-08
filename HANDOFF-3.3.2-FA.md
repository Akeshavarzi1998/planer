# جمع‌بندی کامل برنامه‌ریز فارسی – نسخهٔ 3.3.2

این فایل را همراه ZIP سورس برای آپدیت بعدی بفرست. همه‌چیز لازم برای ادامهٔ کار اینجاست.

## ۱. اطلاعات ثابت (هرگز عوض نشود)

| مورد | مقدار |
|---|---|
| نام بسته | `com.local.persianplanner` |
| نسخهٔ فعلی | `3.3.1` – versionCode `33001` |
| نسخهٔ بعدی | versionCode بزرگ‌تر از `33001`؛ قاعده: major×10000 + minor×100 + patch (مثلاً 3.3.2 = 33002، 3.4.0 = 34000) |
| کلید بازار | `.signing/persian-planner-release.jks` – alias `androiddebugkey` – رمز در `.signing/password.txt` |
| گواهی بازار SHA-1 | `5D:08:26:4B:44:E0:E5:3F:BC:CC:70:B4:F0:16:47:4C:C6:C5:AB:5C` |
| گواهی بازار SHA-256 | `1e08a903aef9c3a721510b64ec764d01d3d094eb954161b62544ea8f187b5953` |
| کلید مایکت | `.signing/myket-release.jks` – alias `myket` – رمز در `.signing/myket-release-password.txt` |
| گواهی مایکت SHA-1 | `B5:70:02:5A:C9:15:C6:16:A3:ED:16:B1:16:83:12:D2:D8:EE:27:B7` |
| گواهی مایکت SHA-256 | `d67e4c2b9c607f48c195c81501d3844df3b286f4b1702a52200eaadccc629840` |
| کلید گوگل‌پلی (آپلود) | `.signing/play-upload.jks` – رمز در `.signing/play-upload-password.txt` |

- بازار فقط با کلید بازار، مایکت فقط با `myket-release.jks`. اگر کلید عوض شود، آپدیت روی نسخهٔ قبلی نصب نمی‌شود.
- پوشهٔ `.signing` را در دو جای امن پشتیبان بگیر.

## ۲. قانون‌های کار (همیشه رعایت شود)

- هر امکان تازه باید در تنظیمات › «⚡ ثبت سریع و امکانات» روشن/خاموش‌شدنی باشد.
- اول پیش‌نمایش برای تأیید، بعد APK. قبل از تأیید هیچ APK تحویل نشود.
- طراحی تخت (flat). در متن‌ها «–» استفاده شود، نه «·» یا «•».
- همیشه «کار با زمان مشخص» و «کار بدون زمان مشخص».
- قبل از هر انتشار، تست جامع کل برنامه.
- کلیدهای ذخیره‌سازی `localStorage` را بدون مهاجرت حذف یا تغییرنام نده.

## ۳. فایل‌های تحویلی 3.3.1

- `persian-planner-v3.3.1-bazaar.apk` – SHA-256 `8f7256347bed28d9422264efa61abfcb62ee670339a071dac7b717716f78b9ed`
- `persian-planner-v3.3.1-myket.apk` – SHA-256 `02ac855efb32a7d317b5374783322e534841520eec8a7e4c8450829463c99a5c`
- سورس: `planner-3.3.1-source.zip` (git، آخرین commit همین نسخه)

## ۴. تغییرات نسخهٔ 3.3.1

- دکمهٔ «+» روی هر سه ابزارک (برنامهٔ امروز، امروز در یک نگاه، این هفته): مستقیم کادر ثبت سریع را باز می‌کند.
- دکمهٔ میکروفون روی هر سه ابزارک: برنامه باز می‌شود و ثبت با صدا همان لحظه شروع می‌شود.
- کلید «دکمه‌های «ثبت سریع» و «ثبت با صدا» در ابزارک‌ها» (پیش‌فرض روشن).
- ابزارک «امروز در یک نگاه» اگر باریک‌تر از حدود سه خانه شود دکمه‌ها را خودکار پنهان می‌کند.
- ابزارک «برنامهٔ امروز» ساعت کار را در یک خط می‌نویسد: «۸:۰۰ الی ۸:۳۰» (کار بدون مدت فقط ساعت شروع).

### جزئیات فنی 3.3.1
- JS: امکان `widgetQuick` در `FEAT_DEF`؛ `syncWidgetQuick()` آن را به تنظیم بومی `SysConfig.widgetQuick` می‌فرستد (هنگام تغییر کلید و هنگام باز شدن برنامه).
- Java: `SmallWidgets.quick(context, action, code)` یک Intent با extra `plannerAction` = `new` یا `voice` می‌سازد؛ `MainActivity` آن را مثل میان‌بُرهای آیکون برنامه اجرا می‌کند (کد JS جدید لازم نبود).
- لایه‌ها: `widget_planner.xml` (`widget_mic`)، `widget_glance.xml` (`gl_quick`، `gl_add`، `gl_mic`)، `widget_week.xml` (`wk_add`، `wk_mic`)؛ آیکون‌ها `sc_new` و `sc_voice` و `wq_mic`.
- `PlannerGlanceWidgetProvider.onAppWidgetOptionsChanged` برای پنهان کردن دکمه‌ها هنگام کوچک کردن ابزارک.
- ساعت «الی» در `PlannerWidgetService.java`.

## تغییرات نسخهٔ 3.3.2 (versionCode 33002)

- ابزارک‌ها: وقتی فونت خود برنامه برای ابزارک انتخاب شده، متن‌ها (که به‌صورت تصویر کشیده می‌شوند) دیگر کش نمی‌آیند؛ ImageViewهای `_img` حالا wrap_content هستند و فقط کوچک می‌شوند. `tools-dev/widgetfont/gen.py` هم همین را رعایت می‌کند. دکمه‌های «+» و میکروفون ابزارک «برنامهٔ امروز» گرد و ۳۴dp (`wq_btn_bg`)؛ `widget_open` حالا ImageView است.
- تنظیمات: نوار «ظاهر زمان‌های گذشته» و «ساعت‌های برنامه‌ریزی» با باز شدن هر بخش تنظیمات پر می‌شوند (قبلاً فقط با «ظاهر برنامه»).
- چک‌لیست: ویرایش درجا (لمس متن یا ✎؛ Enter/✓ ثبت، Escape لغو).
- کلیدهای `tagDay` (پیش‌فرض روشن) و `tagWeek` (پیش‌فرض خاموش) برای نمایش برچسب‌ها.
- ساعت کاری: کلید `workHours` (پیش‌فرض روشن)، صفحهٔ «🕘 ساعت کاری» در ابزارها، کارت روز (بخش `work` در چیدمان صفحهٔ روز). تنظیم در localStorage با کلید `plannerWorkHours` (`tags`، `mode` = all|done، `range`، `from`، `to`) و در پشتیبان.
- ترجمه‌ها: `i18n/t5.tsv`.
- APKها: بازار SHA-256 `468e748ee910b4cd7975656a83af4833c206dcb33e64995a8ab8425a19c80e27`، مایکت `e5861835f9b684920e5a0411a138f2593b61a5b96c5bfda88f219a5a5bd59a8f`. نسخهٔ بعدی: versionCode بزرگ‌تر از 33002.

## ۵. تغییرات نسخهٔ 3.1.3 (قبلی)

- کارت درخواست امتیاز (کلید `rate`، حداکثر دو بار، بعد از ۵ روز و ۵ کار، فاصلهٔ ۳۰ روز، نام بازار/مایکت خودکار، آیکون واقعی برنامه).
- دکمهٔ «ثبت با صدا» کنار ثبت سریع (کلید `voice`).
- اوقات شرعی در صفحهٔ روز (کلید `prayer`، پیش‌فرض خاموش) – روش شیعه (ژئوفیزیک تهران: صبح ۱۷٫۷°، مغرب ۴٫۵°، عشا ۱۴°)، ۳۵ شهر. کاربر برای «ظهر و عصر» و «مغرب و عشا» انتخاب می‌کند «با هم / جدا» (پیش‌فرض با هم).
- اعلان اذان (کلید `prayerNotif`) و افزودن خودکار نمازها به برنامهٔ روز به‌صورت کار تکرارشونده با فیلد `pt` (کلید `prayerAdd`) – هر دو پیش‌فرض خاموش.
- هشدار روز شلوغ (کلید `busyWarn`) با پیشنهاد انتقال به خلوت‌ترین روز و «برگرداندن».

## ۶. ساخت APK (لینوکس/اوبونتو)

```bash
sudo apt-get install aapt dalvik-exchange zipalign apksigner
# android.jar: org.robolectric:android-all:14-robolectric-10818077
# (Maven Central محدودیت دارد؛ آینهٔ maven-central.storage-download.googleapis.com)
cd planner
# بازار:
STORE=bazaar bash scripts/build_release_ubuntu.sh "$PWD" <android-all.jar> 33002 3.3.2 dist/persian-planner-v3.3.2-bazaar.apk
# مایکت:
STORE=myket KS=.signing/myket-release.jks KS_ALIAS=myket KS_PASS=.signing/myket-release-password.txt \
  bash scripts/build_release_ubuntu.sh "$PWD" <android-all.jar> 33002 3.3.2 dist/persian-planner-v3.3.2-myket.apk
```

قبل از ساخت، شمارهٔ نسخه را در این فایل‌ها هماهنگ عوض کن: `app/src/main/AndroidManifest.xml`، `scripts/build_release.sh`، `tests/test_apk_contract.sh`، `package.json`، `HANDOFF_MANIFEST.json`.

## ۷. تست

- `npm install` و بعد `npm test` (۲۹ آزمون).
- قرارداد APK بازار: `ANDROID_BUILD_TOOLS=<پوشه‌ای با aapt2 و apksigner> bash tests/test_apk_contract.sh <apk>`
- قرارداد APK مایکت: `tools-dev/tests-extra/contract_myket.sh` (همان آزمون با گواهی مایکت).
- سناریوهای کاربری (۲۲ کاربر فرضی): پوشه‌های `h5/`، `i18n/`، `qp/` کنار `planner/` در ZIP هستند. لازم: `npm i puppeteer-core` در `pt/`، کپی `planner/tools-dev/demo/demo-seed.js` به `demo/`، پوشهٔ `out/`، و Chrome در `/usr/bin/google-chrome`. اجرا: `node h5/run5.js` تا `run9.js`.
- آزمون‌های اضافه در `planner/tools-dev/tests-extra/`: `toggles.js` (کلیدهای امکانات)، `pt_e2e.js` (اوقات شرعی)، `wq.js` (دکمه‌های ابزارک).
- ترجمه‌ها: ردیف‌ها در `i18n/t*.tsv` (فارسی، انگلیسی، روسی، عربی)؛ بعد `python3 -I planner/tools-dev/i18n_embed.py`. برای کلمه‌های تنها (مثل «عصر») ردیف نگذار، چون متن‌های دیگر را خراب می‌کند.

### نتیجه‌های شناخته‌شده (ایراد تازه نیستند)
- u5 «برداشتن رمز»، s2 (عدد ثابت وابسته به تاریخ)، g1 (پیوست در محیط آزمون) – در 3.1.3 هم همین‌طور.
- u2 (کشیدن کار در هفته) وابسته به ساعت روز؛ b1 و یک بررسی کارت امتیاز گاهی تصادفی رد می‌شوند.

## ۸. کارهای باز / پیشنهاد برای نسخهٔ بعد

- تست روی گوشی واقعی: دکمه‌های ابزارک در چند لانچر (سامسونگ، شیائومی، پیکسل) و حالت تیره.
- اگر سرویس گفتار گوشی نصب نباشد، دکمهٔ میکروفون ابزارک فقط کادر ثبت سریع را باز می‌کند.
