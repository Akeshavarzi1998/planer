<div dir="rtl">

# برنامه‌ریز (Persian Planner)

[![Tests](https://github.com/AMIRKESHAVARZINEJAD/planer/actions/workflows/tests.yml/badge.svg)](https://github.com/AMIRKESHAVARZINEJAD/planer/actions/workflows/tests.yml)

برنامه‌ریز روزانه، هفتگی، ماهانه و سالانه برای اندروید، با تقویم شمسی. رایگان، بدون تبلیغ و بدون نیاز به اینترنت؛ اطلاعات هر کاربر فقط روی گوشی خودش می‌ماند.

**[دریافت از کافه‌بازار](https://cafebazaar.ir/app/com.local.persianplanner)** – [English summary](#english)

<p align="center">
  <img src="app/src/main/assets/guide/dark.webp" width="240" alt="صفحهٔ روز در حالت تیره">
  <img src="tools-dev/demo/week.png" width="240" alt="جدول هفتگی">
  <img src="app/src/main/assets/guide/month.webp" width="240" alt="تقویم ماه با درصد انجام هر روز">
</p>

## امکانات

- **ثبت سریع با یک جمله یا صدا:** «فردا ساعت ۷ عصر باشگاه» کافی است.
- **نمای روز، هفته، ماه و سال** با تعطیلات و مناسبت‌ها و درصد انجام.
- **کارهای تکرارشونده**، چک‌لیست، برچسب، هدف‌ها و پروژه‌ها.
- **ابزارک‌های صفحهٔ اصلی:** امروز، هفته، ماه، اوقات شرعی، آب و ابزارک دلخواه.
- **یادآوری** با صدا، لرزش و طول زنگ دلخواه.
- **تایمر تمرکز، جمع ساعت کاری و گزارش PDF.**
- **ثبت خواب، آب و غذا.**
- **اوقات شرعی** شهرهای ایران.
- **رمز ورود، پشتیبان رمزدار و انتقال با QR.**
- **چهار زبان:** فارسی، انگلیسی، روسی و عربی.

## ساختار پروژه

رابط برنامه با HTML و JavaScript ساده نوشته شده و داخل WebView اجرا می‌شود. بخش‌های بومی اندروید (ابزارک، اعلان، زنگ و پشتیبان) جاوا هستند. Gradle و فریم‌ورک رابط کاربری در کار نیست.

| مسیر | محتوا |
|---|---|
| `app/src/main/assets/index.html` | رابط و منطق اصلی برنامه |
| `app/src/main/assets/` | فونت‌ها، صداها، مناسبت‌ها، نقشهٔ ایران |
| `app/src/main/java/` | کد جاوای اندروید |
| `i18n/` | ترجمه‌ها (فارسی، انگلیسی، روسی، عربی) |
| `scripts/` | اسکریپت‌های ساخت |
| `tests/` | تست‌ها |
| `tools-dev/` | ابزارهای تولید داده، ترجمه و راهنما |
| `HANDOFF-*.md` | یادداشت‌های فنی هر نسخه |

## اجرای تست‌ها

به Node.js 22 و Python 3 نیاز دارید:

```bash
npm ci
npm test
```

تست‌ها با هر push و هر pull request در GitHub Actions هم اجرا می‌شوند.

## ساخت APK

روش ساخت روی اوبونتو، با کلید امضای آزمایشی خودتان، در [CONTRIBUTING.md](CONTRIBUTING.md) آمده است. کلیدهای انتشار در مخزن نیستند. APK ساختهٔ شما با کلید دیگری امضا می‌شود و روی نسخهٔ نصب‌شده از بازار یا مایکت نصب نمی‌شود.

## مشارکت

گزارش ایراد، پیشنهاد، ترجمه و کد همگی خوش‌آمدند. اول [CONTRIBUTING.md](CONTRIBUTING.md) را ببینید و ایراد یا پیشنهادتان را در [Issues](https://github.com/AMIRKESHAVARZINEJAD/planer/issues) بنویسید.

## مجوز

کد برنامه‌ریز با مجوز [GPL-3.0](LICENSE) منتشر می‌شود. می‌توانید آن را استفاده کنید، تغییر دهید و منتشر کنید، به شرط اینکه نسخهٔ منتشرشدهٔ شما هم با همین مجوز و همراه کدش باشد. فونت‌ها، کتابخانه‌ها و داده‌های زیر مجوز خودشان را دارند.

© 2026 AMIRKESHAVARZINEJAD

## منابع استفاده‌شده

- فونت‌های وزیرمتن، صمیم، شبنم و ساحل (SIL OFL 1.1)؛ متن مجوزها در `app/src/main/assets/fonts/`
- [jsQR](https://github.com/cozmo/jsQR) (Apache-2.0) و QR Code Generator از Kazuhiko Arase (MIT)
- مختصات شهرها: GeoNames (CC BY 4.0)
- مرز استان‌ها: geoBoundaries، © OpenStreetMap contributors (ODbL)
- دریاها: Natural Earth

</div>

---

## English

Persian Planner is a free, offline Android planner built around the Persian (Solar Hijri) calendar. It has no ads and no `INTERNET` permission, and all data stays on the phone.

It covers day, week, month and year views, one-sentence quick add, recurring tasks, checklists, reminders, home screen widgets, a focus timer, PDF reports and prayer times for Iranian cities. The interface is available in Persian, English, Russian and Arabic.

The UI is plain HTML and JavaScript in a WebView (`app/src/main/assets/index.html`). Widgets, notifications and alarms are written in Java. There is no Gradle and no UI framework.

- **Get the app:** [Cafe Bazaar](https://cafebazaar.ir/app/com.local.persianplanner)
- **Run the tests:** `npm ci && npm test` (Node.js 22 and Python 3)
- **Build and contribute:** see [CONTRIBUTING.md](CONTRIBUTING.md)

Issues and pull requests are welcome in Persian or English.

Licensed under [GPL-3.0](LICENSE). Bundled fonts (SIL OFL 1.1), jsQR (Apache-2.0), QR Code Generator (MIT) and map data (GeoNames CC BY 4.0, OpenStreetMap ODbL, Natural Earth) keep their own licenses.
