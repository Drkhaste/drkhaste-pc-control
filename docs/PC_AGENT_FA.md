# 💻 راهنمای اجرای DrKhaste PC Agent و ربات تلگرام (لینوکس / مک / ویندوز)

`pc/agent.py` روی لپ‌تاپ اجرا می‌شود و از طریق رله Cloudflare به اپ «دکتر خسته | کنترل لپ‌تاپ» (و ربات تلگرام) وصل می‌شود.

قابلیت‌ها: اجرای دستور شل، اسکرین‌شات، باز کردن برنامه/فایل/لینک، ترمینال گرافیکی، مدیریت ایجنت‌ها (OpenCode/Hermes/Claude/Codex/Aider/Gemini/shell/سفارشی)، لاگ ایجنت، اطلاعات سیستم.

---

## ۱) پیش‌نیاز

- **Python 3.10+**
- لینوکس (اوبونتو/دبیان): در صورت نیاز `sudo apt install python3-venv`
- **Node.js 18+** فقط برای دیپلوی Worker ([CLOUDFLARE_FA.md](CLOUDFLARE_FA.md))

اسکریپت‌های آماده خودشان `.venv` می‌سازند و `pc/requirements.txt` را نصب می‌کنند.

---

## ۲) تنظیم `pc/.env`

```bash
cp pc/.env.example pc/.env
```

مقادیر اصلی:
```env
DRKHAS_URL=wss://<worker>.workers.dev
DRKHAS_TOKEN=<همان TOKEN ورکر، ۳۲+ کاراکتر>
```

اختیاری (تلگرام):
```env
TELEGRAM_BOT_TOKEN=123456:ABC...
TELEGRAM_ALLOWED_CHAT_IDS=111111111
GEMINI_API_KEY=<کلید Gemini برای زبان طبیعی در تلگرام>
GEMINI_MODEL=gemini-2.5-flash
# GEMINI_BASE_URL=https://generativelanguage.googleapis.com
```

متغیرهای اختیاری دیگر:
| متغیر | پیش‌فرض | کاربرد |
|---|---|---|
| `DRKHAS_STATE_DIR` | `~/.drkhaste` | محل وضعیت و لاگ ایجنت‌ها |
| `DRKHAS_CMD_TIMEOUT` | `60` | تایم‌اوت دستور شل (ثانیه) |

---

## ۳) لینوکس / مک

```bash
chmod +x pc/run-agent-linux-macos.sh
./pc/run-agent-linux-macos.sh
```
خروجی موفق: `[drkhaste] connected to relay`

### اجرای همیشگی با systemd (لینوکس)
```bash
# یک‌بار اجرای دستی برای ساخت .venv
./pc/run-agent-linux-macos.sh    # سپس Ctrl+C

mkdir -p ~/.config/systemd/user
cp pc/drkhaste-agent.service ~/.config/systemd/user/
# اگر مسیر پروژه ~/drkhaste-pc-control نیست، فایل سرویس را ویرایش کنید
systemctl --user daemon-reload
systemctl --user enable --now drkhaste-agent
journalctl --user -u drkhaste-agent -f
```

> اسکرین‌شات و باز کردن ترمینال/برنامه در لینوکس نیاز به اجرا در سشن گرافیکی دارد. اگر از SSH اجرا می‌کنید `DISPLAY` و `XAUTHORITY` را ست کنید. در Wayland معمولاً از XWayland کار می‌کند؛ اگر تصویر سیاه شد سشن X11 را امتحان کنید.

### تلگرام
```bash
./pc/run-telegram-linux-macos.sh
```

---

## ۴) ویندوز

Python 3.10+ را از https://python.org نصب کنید (گزینه Add to PATH را تیک بزنید).

```bat
copy pc\.env.example pc\.env
REM فایل pc\.env را باز کنید و DRKHAS_URL و DRKHAS_TOKEN را بگذارید
pc\run-agent-windows.bat
```
- تلگرام: `pc\run-telegram-windows.bat`
- اجرای خودکار در استارتاپ: Shortcut از `pc\run-agent-windows.bat` در `shell:startup` بسازید.
- اسکرین‌شات با `mss` کار می‌کند؛ در سشن قفل/سرویس ممکن است سیاه شود.
- ایجنت‌های `cmd.exe` و `powershell` همیشه شناسایی می‌شوند؛ برای ابزارهای دیگر باید در PATH باشند.

---

## ۵) ربات تلگرام

1. در تلگرام به **@BotFather** پیام بدهید: `/newbot` و توکن را بردارید.
2. `TELEGRAM_BOT_TOKEN` و `TELEGRAM_ALLOWED_CHAT_IDS` را در `pc/.env` بگذارید. برای گرفتن chat id از **@userinfobot** استفاده کنید (یا موقتاً یک عدد بگذارید و `ignored message from unauthorized chat <id>` را در لاگ ببینید).
3. برای پیام‌های طبیعی فارسی/انگلیسی `GEMINI_API_KEY` را هم بگذارید.
4. اجرا کنید و به ربات پیام بدهید:
   - `/start` / `/help` / `/id`
   - `/run uname -a`
   - `/shot` (اسکرین‌شات می‌فرستد)
   - `/open firefox`
   - `/term`
   - `/agents`
   - `/startagent opencode تست‌ها را بررسی کن`
   - `/stopagent <id>` و `/log <id>`
   - `/sys`
   - پیام طبیعی: «اسکرین‌شات بگیر»، «تو پوشه پروژه یه ایجنت باز کن که باگ‌ها رو چک کنه»

> ربات فقط به chat idهای مجاز جواب می‌دهد. توکن ربات را مثل رمز نگه دارید.

---

## ۶) دستورهای ایجنت‌ها
| kind | دستور پیش‌فرض |
|---|---|
| `opencode` | `opencode run "<prompt>"` (برای حالت headless باید prompt بدهید) |
| `hermes` | `hermes "<prompt>"` یا `hermes` |
| `claude` | `claude -p "<prompt>"` یا `claude` |
| `codex` | `codex exec "<prompt>"` یا `codex` |
| `aider` | `aider --message "<prompt>"` یا `aider` |
| `gemini` | `gemini -p "<prompt>"` یا `gemini` |
| `shell` | خود prompt به‌عنوان دستور شل |
| دستور سفارشی | با فیلد `command` در ابزار `start_agent` یا ویرایش `_agent_command` |

---

## ۷) عیب‌یابی
| مشکل | راه‌حل |
|---|---|
| `python3 -m venv` خطا داد | `python3-venv` را نصب کنید یا Python رسمی را استفاده کنید |
| `connected to relay` نمی‌آید | `DRKHAS_URL` باید `wss://` باشد؛ توکن را با `TOKEN` ورکر مقایسه کنید؛ `wrangler tail` را ببینید |
| اپ می‌گوید «لپ‌تاپ وصل نیست» | PC Agent اجرا و متصل باشد؛ از تنظیمات «تست اتصال لپ‌تاپ» بزنید |
| اسکرین‌شات خطا/سیاه | `pip install mss pillow`، اجرا در سشن گرافیکی، `DISPLAY` معتبر؛ در مک اجازه Screen Recording بدهید |
| ترمینال/برنامه باز نمی‌شود | لینوکس: نصب بودن gnome-terminal/konsole/xfce4-terminal/xterm و DISPLAY معتبر؛ مک: اجازه Automation |
| ایجنت پیدا نمی‌شود | ابزار در PATH همان محیط باشد (`which opencode hermes claude codex aider gemini`) |
| تلگرام جواب نمی‌دهد | توکن ربات و `TELEGRAM_ALLOWED_CHAT_IDS` درست باشد؛ برای پیام طبیعی `GEMINI_API_KEY` لازم است |
| دستور طبیعی در تلگرام خطای Google می‌دهد | در ایران به‌جای `GEMINI_BASE_URL` مستقیم، کلید/پروکسی مناسب شبکه خودتان را ست کنید |
