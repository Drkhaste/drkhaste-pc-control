# 💻 دکتر خسته | کنترل لپ‌تاپ

**دکتر خسته — کنترل لپ‌تاپ** یک اپ سبک اندرویدی و مجموعه‌ی همراه آن (PC Agent + Cloudflare Worker + ربات تلگرام) برای کنترل لپ‌تاپ از روی گوشی است. این پروژه بخش دوم محصول «دکتر خسته» است؛ دستیار صوتی دانشجویان پزشکی در ریپازیتوری جداگانه `Drkhaste/drkhaste-assistant` قرار دارد.

- 📱 **اپ اندروید متمرکز و سبک** (بدون Vosk/Gemma/ابزارهای گوشی؛ حجم کم و سریع)
- 🖥 اجرای دستور شل روی لپ‌تاپ با تأیید در گوشی (تایم‌اوت و kill گروه پروسه)
- 📸 اسکرین‌شات از صفحه لپ‌تاپ (مولتی‌مانیتور)
- 🪟 باز کردن ترمینال گرافیکی روی لپ‌تاپ (با دستور اختیاری)
- 🚀 باز کردن برنامه/فایل/لینک روی لپ‌تاپ
- 🤖 مدیریت ایجنت‌های کدنویسی: OpenCode، Hermes، Claude، Codex، Aider، Gemini CLI، shell و دستور سفارشی (شروع/توقف/لاگ/لیست)
- 📊 اطلاعات سیستم: hostname، OS، RAM، load، آپ‌تایم، دیسک
- 🎤 ورودی متنی و صوتی (با موتور گفتار سیستم اندروید) و پارسر آفلاین فارسی + دستورات اسلش — بدون نیاز به کلید هوش مصنوعی
- ☁️ Worker سبک Cloudflare با Durable Object به‌عنوان رله امن WebSocket
- 🤖 ربات تلگرام (اختیاری) برای کنترل همان لپ‌تاپ بدون باز کردن اپ (با زبان طبیعی Gemini در صورت ست کردن کلید)
- 🪟🐧🍎 PC Agent سازگار با **لینوکس، مک و ویندوز** + اسکریپت‌های اجرای آماده و `.env`
- 🎨 رابط کاربری هم‌خانواده دکتر خسته: پالت بنفش/فیروزه‌ای، داشبورد گرادیان بنفش، کارت‌های تسک بنفش با متن سفید، دکمه‌های قرصی، گوشه‌های گرد و **فونت وزیر (Vazirmatn)**

---

## 📚 مستندات کامل (پوشه `docs/`)

| راهنما | فایل |
|---|---|
| نصب اپ و اتصال سریع | [docs/INSTALL_FA.md](docs/INSTALL_FA.md) |
| اجرای PC Agent و ربات تلگرام روی لینوکس/مک/ویندوز | [docs/PC_AGENT_FA.md](docs/PC_AGENT_FA.md) |
| دیپلوی Cloudflare Worker (اسکریپت و دستی) | [docs/CLOUDFLARE_FA.md](docs/CLOUDFLARE_FA.md) |
| دستورات و آموزش استفاده | [docs/USAGE_FA.md](docs/USAGE_FA.md) |
| عیب‌یابی جامع | [docs/TROUBLESHOOTING_FA.md](docs/TROUBLESHOOTING_FA.md) |

---

## 📥 نصب سریع اپ

- **دانلود APK:** https://github.com/Drkhaste/drkhaste-pc-control/releases/download/latest/drkhaste-pc-control.apk
- یا از تب **Releases** ریلیز `latest` فایل `drkhaste-pc-control.apk` (حجم کم، حدود چند مگابایت)
- یا Artifact نام `drkhaste-pc-control-apk` از تب Actions
- حداقل اندروید ۸.۰ (API 26). فقط مجوز اینترنت نیاز دارد.

---

## ⚡ راه‌اندازی در ۳ مرحله

### ۱) دیپلوی Worker (رله روی Cloudflare)
```bash
# لینوکس / مک
cd pc/worker && ./setup.sh

# ویندوز
cd pc\worker && setup.bat
```
اسکریپت لاگین می‌کند، توکن امن می‌سازد، رله را دیپلوی می‌کند و secret `TOKEN` را ذخیره می‌کند. آدرس `https://<worker>.workers.dev` و توکن را برمی‌دارید.

روش دستی:
```bash
cd pc/worker
npx wrangler login
npx wrangler deploy
npx wrangler secret put TOKEN     # حداقل ۳۲ کاراکتر
```
راهنما: [docs/CLOUDFLARE_FA.md](docs/CLOUDFLARE_FA.md)

### ۲) اجرای PC Agent روی لپ‌تاپ
```bash
cp pc/.env.example pc/.env
# در pc/.env بگذار:
# DRKHAS_URL=wss://<worker>.workers.dev
# DRKHAS_TOKEN=<همان TOKEN ورکر>
```
```bash
# لینوکس / مک
./pc/run-agent-linux-macos.sh

# ویندوز
pc\run-agent-windows.bat
```
اسکریپت‌ها خودشان `.venv` می‌سازند و `pc/requirements.txt` را نصب می‌کنند. تا دیدن پیام `[drkhaste] connected to relay` صبر کنید.
برای اجرای همیشگی در لینوکس از `pc/drkhaste-agent.service` (systemd user) استفاده کنید.

### ۳) تنظیم اپ
در اپ: `⚙ تنظیمات` ←
- آدرس رله Worker: `https://<worker>.workers.dev`
- توکن رله: `<TOKEN>`
- دکمه **«🔌 تست اتصال لپ‌تاپ»** را بزنید.

حالا از داشبورد یا کادر پایین دستور بدهید:
- «اسکرین‌شات بگیر»
- «دستور `df -h` رو تو لپ‌تاپ اجرا کن»
- «برنامه Firefox رو باز کن»
- «ترمینال رو باز کن»
- «لیست ایجنت‌ها»
- «یه ایجنت opencode اجرا کن که تست‌ها رو چک کنه»

---

## 🤖 ربات تلگرام (اختیاری)

در `pc/.env` مقادیر `TELEGRAM_BOT_TOKEN` و `TELEGRAM_ALLOWED_CHAT_IDS` (و برای زبان طبیعی `GEMINI_API_KEY`) را بگذارید و اجرا کنید:
```bash
./pc/run-telegram-linux-macos.sh     # لینوکس / مک
pc\run-telegram-windows.bat          # ویندوز
```
دستورات: `/run` `/shot` `/open` `/term` `/agents` `/startagent` `/stopagent` `/log` `/sys` `/id` `/help`  
راهنما: [docs/PC_AGENT_FA.md](docs/PC_AGENT_FA.md)

---

## 🎨 طراحی

پالت مشترک خانواده دکتر خسته: بنفش `#5135C9` / `#3921A8` / `#7160E8`، فیروزه‌ای `#19C5E8`، پس‌زمینه `#E7EEF5`، کارت `#F8FAFD`، متن `#17213D`، متن ثانویه `#8994AA`، حاشیه `#E5EAF2`. فونت **Vazirmatn** در چهار وزن داخل اپ embed شده است. داشبورد گرادیان بنفش، کارت‌های تسک بنفش با متن سفید، دکمه‌های قرصی‌شکل، گوشه‌های گرد ۲۴–۲۸dp و انیمیشن‌های ملایم fade/scale.

---

## 🗂 ساختار پروژه

```
app/src/main/java/ir/sitophil/drkhaste/pc/
  MainActivity.kt      داشبورد، کارت‌های سریع، کنسول/چت، اسکرین‌شات، ورودی صوتی
  SettingsActivity.kt  تنظیمات رله + تست اتصال + راهنماها
  PcClient.kt          کلاینت HTTP رله Worker
  PcCommands.kt        پارسر آفلاین فارسی و دستورات اسلش
  Prefs.kt
app/src/main/res/font/  فونت Vazirmatn
pc/
  agent.py             ایجنت لپ‌تاپ (لینوکس/مک/ویندوز) — WebSocket روی رله
  telegram_bot.py      ربات تلگرام + زبان طبیعی با Gemini
  .env.example         نمونه تنظیمات DRKHAS_URL / DRKHAS_TOKEN / تلگرام
  run-agent-linux-macos.sh / run-telegram-linux-macos.sh
  run-agent-windows.bat / run-telegram-windows.bat
  drkhaste-agent.service   سرویس systemd کاربری
  worker/worker.js     Cloudflare Worker (رله Durable Object)
  worker/wrangler.toml / package.json
  worker/setup.sh / setup.bat   دیپلوی خودکار Worker
docs/                  مستندات کامل فارسی
.github/workflows/build.yml   بیلد خودکار APK + انتشار ریلیز latest
```

## 🛠 ساخت محلی

```bash
git clone https://github.com/Drkhaste/drkhaste-pc-control.git
cd drkhaste-pc-control
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
gradle assembleDebug --no-daemon
# خروجی: app/build/outputs/apk/debug/app-debug.apk
```
پیش‌نیاز: JDK 17، Android SDK 35، Gradle 8.9.

## 📄 مجوز
MIT © 2026 Drkhaste — آزاد برای استفاده، تغییر و انتشار. کتابخانه‌ها و سرویس‌های شخص ثالث (Cloudflare، Python packages، OpenCode/Hermes/…) مجوزهای خودشان را دارند.
