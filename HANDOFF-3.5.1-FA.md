# تحویل فنی ۳.۵ (versionCode 35000)

پایه: ۳.۴ (commit 0071af6). نسخهٔ بعد باید versionCode بزرگ‌تر از 35000 داشته باشد.

## صفحه (index.html، بخش «3.5» پیش از boot)
- دادهٔ تازه: `life = {goal, sleep, water, food}` با کلید روز؛ در ذخیره، پشتیبان، بازیابی، ادغام، QR و undo هست (`lifeOf` شکلش را درست می‌کند). تنظیمات: `plannerLife`، `plannerPomo`، `plannerBlur`، `plannerCw`.
- کلیدهای تازه: `dayGoal`، `sleep`، `water`، `flow` روشن؛ `food` خاموش. بخش‌های صفحهٔ روز: `goal` و `life`؛ `dayLayout` بخش تازه را سر جای پیش‌فرضش می‌گذارد.
- شهر: `assets/iran.js` (۳۱ استان، ۱۱۵۸ شهر، با `tools-dev/iran/gen.py`)؛ انتخاب در `plannerPrayer.cityInfo`. شناسه‌های قدیمی شهر هنوز کار می‌کنند. ۹۴ شهر کوچک مختصات نداشتند و در فهرست نیستند. اعتبار داده در «دربارهٔ برنامه».
- ظاهر شیشه‌ای: داخل برگه‌ها دیگر `backdrop-filter` نیست؛ `html.noblur` برای هواوی و آنر خودکار، با کلید در «ظاهر برنامه».
- زبان اول کار: `plannerLangAsk`/`plannerLangAsked`؛ فقط نصب تازه.
- مترجم: شکل جمع `[0|task|tasks]` (`trPlural`)، متن چندخطی، نماد جلوی عبارت، و `trDone` تا متن ترجمه‌شده دوباره ترجمه نشود.

## اندروید
- زبان ابزارک و اعلان: `T`/`TrTable` (تولید با `tools-dev/native_i18n.py`)، کلید `lang` در `SysConfig`.
- ابزارک‌ها: عقب‌افتاده‌ها، جای کار انجام‌شده، چرخ‌دنده؛ تازه: ماه، اوقات شرعی، آب، دلخواه (`CustomWidget`، طرح در `cw`).
- زنگ: `RingService` (سرویس پیش‌زمینه، حداکثر ۳۰۰ ثانیه، جریان زنگ هشدار)، `Vib`؛ جزئیات هر اعلان در `extra`.
- «در حال انجام»: `ProgressFlow`/`ProgressReceiver`، پل `progressJson`.
- پل‌های تازه: `deviceJson`، `openSettingsJson`، `copyTextJson`، `pinWidgetJson`.
- مجوزهای تازه: FOREGROUND_SERVICE، FOREGROUND_SERVICE_MEDIA_PLAYBACK، WAKE_LOCK. INTERNET ندارد.

## تست
- `npm test`؛ `tests/v35/flows.js` (۴۹ بررسی)، `smoke.js`، `miss.js` (متن بی‌ترجمه = خطا)، `pics.js`؛ `tests/old-webview/*`؛ `tests/robolectric` (رفتار و تصویر ابزارک‌ها)؛ دو تست قرارداد APK.
- `tools-dev/tests-extra/pt_e2e.js` زیر بار سنگین گاهی داده را از دست می‌دهد؛ ایراد sessionStorage دادهٔ نمایشی است و در ۳.۴ هم همین‌طور بود.
- روی گوشی واقعی تست نشده: صدا و لرزش، تنظیمات باتری سازنده‌ها، و nova 9.

# ۳.۵.۱ (versionCode 35002)

- **نقشه:** `tools-dev/iran/labels.py` (بعد از gen.py) دریاها (`w`، از Natural Earth)، نام دریاها (`s`، از seas.json) و جای نام هر استان (`l` فارسی و عربی، `e` انگلیسی و روسی) را در iran.js می‌گذارد. نام‌ها `mapText` می‌کشد؛ هر خط یک `<text>` جدا، چون WebView قدیمی tspan راست‌به‌چپ را به هم می‌ریزد. «نقشهٔ بزرگ» با `mapBig`. استان شهر فعلی پررنگ است.
- **ابزارک:** بخش عقب‌افتاده هر روز جمع شروع می‌شود (`widgetLateOpen` = تاریخ روزی که باز شد). هر ردیف سه دکمه دارد: `done`، `move`، `when`. لمس کنار دکمه‌ها کاری نمی‌کند.
- «روز و ساعت» برنامه را با `plannerAction = when:<ref>` باز می‌کند (`runAction`). چون بعضی گوشی‌ها نمی‌گذارند receiver صفحه باز کند، وقتی بخش باز است لمس‌ها از `WidgetTapActivity` (بدون پنجره) می‌گذرند؛ وقتی جمع است مثل قبل broadcast است.
- تست: `flows.js` ۱۰۱ بررسی روی Chromium 69، 83، 99، 114، 999؛ Robolectric ۱۴ تست. روی گوشی واقعی دیده نشده: لمس دکمه‌های تازهٔ ابزارک.
- کد 35001 فقط پیش‌نویس بود و منتشر نشد. فرقش با 35002: تصویر معرفی ابزارک فهرست (`widget_preview_list.png`) سربرگ وارونه داشت. `tests/robolectric/Dir.java` جای دکمه‌های سربرگ را در چهار زبان و دو زبان گوشی می‌سنجد.
