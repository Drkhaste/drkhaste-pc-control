# ☁️ دیپلوی رله Cloudflare (DrKhaste Relay)

Worker رله یک Durable Object است که بین اپ اندروید (HTTP) و PC Agent (WebSocket) پل می‌زند.

| مسیر | کاربرد |
|---|---|
| `WS /relay` | اتصال ماندگار `pc/agent.py` (با هدر `Authorization: Bearer TOKEN`) |
| `POST /relay` | ارسال دستور از اپ به لپ‌تاپ (اپ به `/` یا `/relay` می‌فرستد؛ هر دو کار می‌کنند) |
| `GET /health` | تست سلامت: `{"ok":true,"service":"drkhaste-relay"}` |

---

## روش ۱: اسکریپت خودکار (پیشنهادی) ⚡

```bash
# لینوکس / مک
cd pc/worker
./setup.sh

# ویندوز
cd pc\worker
setup.bat
```

اسکریپت:
1. Node.js را بررسی می‌کند
2. به Cloudflare لاگین می‌کند (یا از `CLOUDFLARE_API_TOKEN` استفاده می‌کند)
3. `TOKEN` رله امن (۶۴ کاراکتر) می‌سازد یا از شما می‌گیرد
4. Worker را با نام `drkhaste-relay` دیپلوی می‌کند
5. secret `TOKEN` را ذخیره می‌کند
6. آدرس Worker و توکن را برای اپ و `pc/.env` چاپ می‌کند

> در سرور بدون مرورگر: `export CLOUDFLARE_API_TOKEN=...` سپس اجرا کنید.

---

## روش ۲: دستی با Wrangler

```bash
cd pc/worker
npx wrangler login
npx wrangler deploy
npx wrangler secret put TOKEN      # حداقل ۳۲ کاراکتر (اجباری)
```

تست:
```bash
curl https://<worker>.workers.dev/health
# {"ok":true,"service":"drkhaste-relay"}
```

---

## روش ۳: داشبورد Cloudflare

1. **Workers & Pages ← Create Worker** (نام مثلاً `drkhaste-relay`).
2. کد `pc/worker/worker.js` را کامل جای‌گذاری و Deploy کنید.
3. در **Settings ← Bindings** یک Durable Object binding با نام `RELAY` و کلاس `Relay` اضافه کنید.
4. در **Migrations** (یا هنگام ایجاد) migration با tag `v1` و کلاس `Relay` از نوع SQLite ایجاد کنید.
5. در **Settings ← Variables and Secrets** یک Secret با نام `TOKEN` (۳۲+ کاراکتر) اضافه کنید.
6. آدرس `https://drkhaste-relay.<subdomain>.workers.dev` را بردارید.
   > ساده‌ترین راه، استفاده از `setup.sh`/`setup.bat` است چون `wrangler.toml` این binding و migration را خودکار انجام می‌دهد.

---

## مقادیر موردنیاز اپ و PC Agent

| کجا | فیلد | مقدار |
|---|---|---|
| اپ ← تنظیمات | آدرس رله Worker | `https://<worker>.workers.dev` |
| اپ ← تنظیمات | توکن رله | همان `TOKEN` |
| `pc/.env` | `DRKHAS_URL` | `wss://<worker>.workers.dev` |
| `pc/.env` | `DRKHAS_TOKEN` | همان `TOKEN` |

نکته: اپ آدرس `https://` یا `wss://` را می‌پذیرد و خودش تبدیل می‌کند، اما PC Agent باید `wss://` بگیرد.

---

## امنیت و به‌روزرسانی
- `TOKEN` را در گیت commit نکنید. نشت کرد؟ با `npx wrangler secret put TOKEN` عوض کنید و در اپ و `pc/.env` به‌روزرسانی کنید.
- فقط یک اتصال PC Agent در لحظه نگه داشته می‌شود؛ اتصال جدید جای قبلی را می‌گیرد.
- به‌روزرسانی Worker بعد از `git pull`: `cd pc/worker && npx wrangler deploy` (secretها حفظ می‌شوند).
- لاگ زنده: `cd pc/worker && npx wrangler tail`

## عیب‌یابی
| علامت | راه‌حل |
|---|---|
| `unauthorized` (401) | `DRKHAS_TOKEN` یا توکن اپ با `TOKEN` ورکر یکی نیست |
| `Worker TOKEN secret must be at least 32 characters` | توکن کوتاه است؛ از `setup.sh` استفاده کنید یا ۳۲+ کاراکتر بگذارید |
| خطای Durable Object / 500 | binding `RELAY` و migration `Relay` را تنظیم کنید یا با `wrangler deploy` دیپلوی کنید |
| `لپ‌تاپ وصل نیست` | PC Agent اجرا نشده یا به رله وصل نشده؛ لاگ `connected to relay` را ببینید |
| `/health` باز نمی‌شود | آدرس/دیپلوی را چک کنید |
