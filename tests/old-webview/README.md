# تست روی WebView قدیمی
- نسخه‌های قدیمی Chromium: `https://storage.googleapis.com/chromium-browser-snapshots/Linux_x64/<rev>/chrome-linux.zip`
  (60=474900، 69=576753، 74=638880، 79=706915، 83=756066). هر کدام در `~/w/chr/<نسخه>/` باز شود؛ `999` یعنی `/usr/bin/google-chrome`.
- `npm i ws` کنار این فایل‌ها، پوشهٔ `/tmp/s` را بسازید.
- `node walk.js <planner> <برچسب> 768 1024 69 999` گشت کامل برنامه؛ `SEED=1` با دادهٔ نمونه، `PREF='{"lang":"en"}'` با تنظیمات دلخواه.
- `node back.js <planner> 69 999` دکمهٔ برگشت؛ `node mv.js …` انتقال کار عقب‌افتاده؛ `node cl.js …` زیرکار تکرارشونده؛ `node ideas.js …` چهار قابلیت تکمیلی ۳.۴؛ `node look.js …` تصویر در سه زبان.
- دو اجرا با یک نسخهٔ Chromium هم‌زمان نباشند (پورت یکی است).
