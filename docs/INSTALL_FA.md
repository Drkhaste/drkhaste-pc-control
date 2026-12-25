# 📲 نصب و اتصال «دکتر خسته | کنترل لپ‌تاپ»

## ۱) دانلود APK
- ریلیز: https://github.com/Drkhaste/drkhaste-pc-control/releases/tag/latest
- فایل: `drkhaste-pc-control.apk` (سبک؛ بدون Vosk/MediaPipe)
- یا Artifact `drkhaste-pc-control-apk` از تب Actions
- حداقل اندروید ۸.۰ (API 26)

## ۲) نصب
فایل را روی گوشی نصب کنید (اجازه نصب از منابع ناشناس). APK فعلی با کلید Debug امضا شده است.

```bash
adb install -r drkhaste-pc-control.apk
```

## ۳) راه‌اندازی سریع (۳ مرحله)

### الف) Worker را دیپلوی کنید
- لینوکس/مک: `cd pc/worker && ./setup.sh`
- ویندوز: `cd pc\worker && setup.bat`
- خروجی: آدرس `https://<worker>.workers.dev` و `TOKEN`

جزئیات و روش دستی: [CLOUDFLARE_FA.md](CLOUDFLARE_FA.md)

### ب) PC Agent را روی لپ‌تاپ اجرا کنید
```bash
cp pc/.env.example pc/.env
# DRKHAS_URL=wss://<worker>.workers.dev
# DRKHAS_TOKEN=<TOKEN>
```
- لینوکس/مک: `./pc/run-agent-linux-macos.sh`
- ویندوز: `pc\run-agent-windows.bat`
- منتظر پیام `[drkhaste] connected to relay` بمانید.

جزئیات: [PC_AGENT_FA.md](PC_AGENT_FA.md)

### ج) در اپ تنظیم کنید
`⚙ تنظیمات` ←
- آدرس رله Worker: `https://<worker>.workers.dev`
- توکن رله: `<TOKEN>`
- **«🔌 تست اتصال لپ‌تاپ»** را بزنید؛ باید اطلاعات سیستم برگردد.
- ذخیره کنید و به صفحه اصلی برگردید.

## ۴) اولین دستور
روی کارت‌ها بزنید یا بنویسید/بگویید:
- «اسکرین‌شات بگیر»
- «ترمینال رو باز کن»
- «دستور `uname -a` رو تو لپ‌تاپ اجرا کن»
- «لیست ایجنت‌ها»

راهنمای کامل دستورها: [USAGE_FA.md](USAGE_FA.md)

## ۵) مجوزها
اپ فقط به **اینترنت** نیاز دارد. برای ورودی صوتی از اپلیکیشن تشخیص گفتار سیستم استفاده می‌شود؛ اگر موتور گفتار فارسی روی گوشی نصب باشد، صدا هم کار می‌کند.

## ۶) ساخت محلی APK
```bash
git clone https://github.com/Drkhaste/drkhaste-pc-control.git
cd drkhaste-pc-control
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
gradle assembleDebug --no-daemon
# app/build/outputs/apk/debug/app-debug.apk
```
پیش‌نیاز: JDK 17، Android SDK 35، Gradle 8.9. بیلد خودکار هر push روی `main` در GitHub Actions انجام می‌شود و APK در ریلیز `latest` قرار می‌گیرد.
