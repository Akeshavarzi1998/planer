<div dir="rtl">

# راهنمای مشارکت

ممنون که می‌خواهید روی برنامه‌ریز کار کنید. فارسی یا انگلیسی بنویسید، هر دو خوب است.

## گزارش ایراد

در [Issues](https://github.com/AMIRKESHAVARZINEJAD/planer/issues) این‌ها را بنویسید:

- نسخهٔ برنامه (تنظیمات › دربارهٔ برنامه)، مدل گوشی و نسخهٔ اندروید
- چه کردید، چه انتظاری داشتید و چه شد
- در صورت امکان تصویر، بدون اطلاعات شخصی

فایل پشتیبان خود را پیوست نکنید، چون همهٔ کارهای شما داخل آن است.

## فرستادن کد

1. برای تغییر بزرگ، اول یک issue باز کنید تا دربارهٔ آن هماهنگ شویم.
2. مخزن را fork کنید و از `master` یک شاخه بسازید.
3. تغییر را انجام دهید و اگر رفتار عوض می‌شود، تست هم اضافه کنید.
4. `npm ci` و بعد `npm test` را اجرا کنید.
5. pull request بفرستید و بنویسید چه چیزی را چرا عوض کرده‌اید.

کدی که می‌فرستید با همان مجوز پروژه، [GPL-3.0](LICENSE)، منتشر می‌شود. کد یا فایل دیگران را فقط وقتی اضافه کنید که مجوزش با آن سازگار باشد، و منبعش را بنویسید.

## قانون‌های کد

- **WebView قدیمی:** اسکریپت `index.html` باید با نحو ES2017 بماند. مثلاً `??` و `?.` کل برنامه را در گوشی‌های قدیمی از کار می‌اندازد. `npm test` این را بررسی می‌کند.
- **بدون اینترنت:** مجوز `INTERNET` و هیچ سرویس آنلاین یا آماری اضافه نکنید.
- **دادهٔ کاربران:** کلیدهای `localStorage` را بدون مسیر مهاجرت حذف یا تغییرنام ندهید.
- **امکان تازه** باید در تنظیمات خاموش‌شدنی باشد.
- **ظاهر:** طراحی تخت (flat) است.
- **نام بسته و شمارهٔ نسخه** را در pull request عوض نکنید. انتشار با صاحب پروژه است.
- **کلید و رمز** هرگز وارد مخزن نشود.

## ترجمه

ردیف‌ها در `i18n/t*.tsv` به ترتیب فارسی، انگلیسی، روسی و عربی هستند و با Tab جدا می‌شوند. برای یک کلمهٔ تنها ردیف نگذارید، چون متن‌های دیگر را خراب می‌کند. اگر فقط ایراد ترجمه پیدا کرده‌اید، یک issue کافی است.

## ساخت APK آزمایشی (اوبونتو)

ابزارها و دو فایل لازم:

```bash
sudo apt-get install default-jdk aapt dalvik-exchange zipalign apksigner zip
mkdir -p tools
curl -fLo tools/ecj-3.40.0.jar \
  https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.40.0/ecj-3.40.0.jar
curl -fLo tools/android-all.jar \
  https://repo1.maven.org/maven2/org/robolectric/android-all/14-robolectric-10818077/android-all-14-robolectric-10818077.jar
```

یک کلید آزمایشی برای خودتان بسازید. پوشهٔ `.signing/` در `.gitignore` است:

```bash
mkdir -p .signing
openssl rand -hex 16 > .signing/dev-password.txt
keytool -genkeypair -keystore .signing/dev.jks -alias dev \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Planner Dev" \
  -storepass:file .signing/dev-password.txt -keypass:file .signing/dev-password.txt
```

ساخت:

```bash
KS=.signing/dev.jks KS_ALIAS=dev KS_PASS=.signing/dev-password.txt \
  bash scripts/build_release_ubuntu.sh "$PWD" "$PWD/tools/android-all.jar" 35002 3.5.1 dist/planner-dev.apk
```

اگر نسخهٔ بازار یا مایکت روی گوشی نصب است، نسخهٔ آزمایشی به‌خاطر کلید متفاوت روی آن نصب نمی‌شود. پیش از حذف نسخهٔ اصلی پشتیبان بگیرید، یا از گوشی دیگر یا شبیه‌ساز استفاده کنید.

</div>
