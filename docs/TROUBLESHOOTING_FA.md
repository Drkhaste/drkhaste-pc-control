# 🧪 عیب‌یابی «دکتر خسته | کنترل لپ‌تاپ»

## اپ اندروید
- **نصب نمی‌شود:** APK را از ریلیز `latest` (`drkhaste-pc-control.apk`) دوباره دانلود کنید؛ اندروید ۸+ لازم است.
- **تست اتصال خطای ۴۰۱ می‌دهد:** توکن رله اپ با `TOKEN` ورکر یکی نیست.
- **«لپ‌تاپ وصل نیست» / «پاسخی نرسید»:** PC Agent اجرا نشده یا به رله وصل نشده است. روی لپ‌تاپ باید `[drkhaste] connected to relay` دیده شود.
- **آدرس رله را https یا wss وارد می‌کنم:** هر دو پذیرفته می‌شوند و اپ خودش تبدیل می‌کند.
- **اسکرین‌شات نمایش داده نمی‌شود:** خروجی `mss`/`PIL` روی لپ‌تاپ را بررسی کنید؛ در لینوکس باید در سشن گرافیکی با `DISPLAY` معتبر اجرا شود.
- **صدا کار نمی‌کند:** موتور تشخیص گفتار سیستم (Google Speech Services) روی گوشی نصب/فعال باشد. اپ به میکروفون مستقیماً دسترسی نمی‌گیرد و از اپ سیستم استفاده می‌کند.
- **دستور فارسی را نفهمید:** از `/help` یا دستور اسلش مستقیم (`/cmd`, `/shot`, `/agents`, `/start`, `/stop`, `/log`, `/sys`) استفاده کنید.

## PC Agent
- **venv خطا می‌دهد:** اوبونتو/دبیان `sudo apt install python3-venv`؛ فدورا `python3-virtualenv`؛ مک `brew install python`.
- **`connected to relay` نمی‌آید:** `DRKHAS_URL=wss://...` و `DRKHAS_TOKEN=<TOKEN>` را چک کنید؛ `npx wrangler tail` در `pc/worker` را ببینید؛ فایروال/پروکسی را بررسی کنید.
- **فقط یک لپ‌تاپ همزمان:** اتصال جدید جای اتصال قبلی را در رله می‌گیرد.
- **دستور اجرا نمی‌شود:** پنجره تأیید گوشی را بپذیرید؛ خروجی و خطای دستور در کارت نتیجه می‌آید. تایم‌اوت پیش‌فرض ۶۰ ثانیه است (`DRKHAS_CMD_TIMEOUT`).
- **ایجنت پیدا نمی‌شود:** ابزار در `PATH` محیط اجرای agent باشد؛ با «لیست ایجنت‌ها» بخش «ابزارهای نصب‌شده» را ببینید.
- **OpenCode اجرا نمی‌شود:** برای حالت غیرتعاملی پرامپت بدهید: «یه ایجنت opencode اجرا کن که ...» یا `/startagent opencode <prompt>`.
- **باز کردن ترمینال/برنامه:** لینوکس یکی از `gnome-terminal`, `konsole`, `xfce4-terminal`, `xterm` نصب باشد؛ مک اجازه Automation/Terminal؛ ویندوز `cmd.exe` یا Windows Terminal.
- **اسکرین‌شات سیاه/خطا:** `pip install mss pillow`؛ لینوکس `echo $DISPLAY`؛ ویندوز در سشن دسکتاپ؛ مک اجازه Screen Recording به Terminal/Python.

## Worker
| خطا | راه‌حل |
|---|---|
| `unauthorized` | `DRKHAS_TOKEN` یا توکن اپ با `TOKEN` ورکر یکی نیست |
| `TOKEN secret must be at least 32 characters` | توکن ۳۲+ کاراکتری بسازید (`cd pc/worker && ./setup.sh` خودکار می‌سازد) |
| خطای ۵۰۰/Durable Object | binding `RELAY` و migration `new_sqlite_classes=["Relay"]` در `wrangler.toml` وجود دارد؛ با `wrangler deploy` دیپلوی کنید |
| `/health` باز نمی‌شود | آدرس/دیپلوی را بررسی کنید؛ `npx wrangler tail` |

## تلگرام
- توکن ربات را با `curl https://api.telegram.org/bot<TOKEN>/getMe` تست کنید.
- `TELEGRAM_ALLOWED_CHAT_IDS` باید شامل chat id شما باشد (از `@userinfobot`).
- برای پیام طبیعی فارسی `GEMINI_API_KEY` لازم است.
- اگر به Google دسترسی مستقیم ندارید، `GEMINI_BASE_URL` را به یک پروکسی سازگار با Gemini (که مسیر `/v1beta/...` را فوروارد کند) ست کنید.

## دریافت لاگ
- اپ: متن خطای کارت نتیجه در صفحه.
- Worker: `cd pc/worker && npx wrangler tail`
- Agent: خروجی ترمینال و فایل‌های `~/.drkhaste/logs/*.log`
- Actions: تب Actions ← job `apk` / `checks`

گزارش مشکل: https://github.com/Drkhaste/drkhaste-pc-control/issues
