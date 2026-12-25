#!/usr/bin/env bash
# Interactive one-command deploy helper for DrKhaste Relay Worker (Linux/macOS)
set -euo pipefail
cd "$(dirname "$0")"

if ! command -v node >/dev/null 2>&1; then
  echo "❌ Node.js نصب نیست. Node 18+ را از https://nodejs.org نصب کن."
  exit 2
fi

WRANGLER="npx --yes wrangler@latest"

echo "☁️  دیپلوی رله دکتر خسته روی Cloudflare"
echo "────────────────────────────────────────────"

if [ -n "${CLOUDFLARE_API_TOKEN:-}" ]; then
  echo "✅ از CLOUDFLARE_API_TOKEN محیط استفاده می‌شود."
else
  if ! $WRANGLER whoami >/dev/null 2>&1; then
    echo "🔐 ورود به Cloudflare…"
    $WRANGLER login || {
      echo "❌ ورود ناموفق بود. در سرور بدون مرورگر CLOUDFLARE_API_TOKEN را ست کن."
      exit 1
    }
  fi
fi

DEFAULT_TOKEN="$(python3 -c 'import secrets; print(secrets.token_hex(24))' 2>/dev/null || \
  openssl rand -hex 24 2>/dev/null || date +%s%N | sha256sum | cut -c1-48)"
echo
read -r -p "توکن رله TOKEN (Enter = تولید خودکار): " RELAY_TOKEN || true
if [ -z "${RELAY_TOKEN:-}" ]; then
  RELAY_TOKEN="$DEFAULT_TOKEN"
fi
if [ ${#RELAY_TOKEN} -lt 32 ]; then
  echo "❌ توکن رله باید حداقل ۳۲ کاراکتر باشد."
  exit 2
fi
echo

echo "🚀 در حال دیپلوی رله…"
DEPLOY_OUT="$($WRANGLER deploy 2>&1)" || {
  echo "$DEPLOY_OUT"
  echo "❌ دیپلوی ناموفق بود."
  exit 1
}
echo "$DEPLOY_OUT"

echo "🔑 ذخیره secret رله…"
printf '%s' "$RELAY_TOKEN" | $WRANGLER secret put TOKEN >/dev/null

URL="$(echo "$DEPLOY_OUT" | grep -Eo 'https://[a-zA-Z0-9.-]+\.workers\.dev' | tail -1 || true)"
echo
echo "✅ رله با موفقیت دیپلوی شد!"
echo "────────────────────────────────────────────"
if [ -n "$URL" ]; then
  echo "🌐 آدرس رله Worker: $URL"
else
  echo "آدرس Worker در خروجی بالا است (شبیه https://drkhaste-relay.xxx.workers.dev)."
fi
echo "🔐 توکن رله: $RELAY_TOKEN"
echo
echo "در اپ «دکتر خسته | کنترل لپ‌تاپ» ← تنظیمات:"
echo "  آدرس رله Worker: ${URL:-https://<worker>.workers.dev}"
echo "  توکن رله:        $RELAY_TOKEN"
echo
echo "در لپ‌تاپ فایل pc/.env را بساز و بگذار:"
echo "  DRKHAS_URL=wss://<worker>.workers.dev"
echo "  DRKHAS_TOKEN=$RELAY_TOKEN"
