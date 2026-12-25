@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

where node >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Node.js is not installed. Install Node 18+ from https://nodejs.org
  exit /b 2
)

echo ============================================
echo   DrKhaste Relay Worker - Cloudflare Deploy
echo ============================================

if "%CLOUDFLARE_API_TOKEN%"=="" (
  npx --yes wrangler@latest whoami >nul 2>nul
  if errorlevel 1 (
    echo Logging in to Cloudflare...
    npx --yes wrangler@latest login
    if errorlevel 1 (
      echo [ERROR] Login failed. Set CLOUDFLARE_API_TOKEN and try again.
      exit /b 1
    )
  )
)

set "DEFAULT_TOKEN="
for /f %%T in ('powershell -NoProfile -Command "[guid]::NewGuid().ToString('N')+[guid]::NewGuid().ToString('N')"') do set "DEFAULT_TOKEN=%%T"

set /p RELAY_TOKEN=Relay TOKEN (Enter = auto generate): 
if "%RELAY_TOKEN%"=="" set "RELAY_TOKEN=%DEFAULT_TOKEN%"

echo.
echo Deploying relay...
npx --yes wrangler@latest deploy
if errorlevel 1 (
  echo [ERROR] Deploy failed. Check the output above.
  exit /b 1
)

echo Storing secret...
> "%TEMP%\drkhaste_secret.txt" echo %RELAY_TOKEN%
npx --yes wrangler@latest secret put TOKEN < "%TEMP%\drkhaste_secret.txt"
del "%TEMP%\drkhaste_secret.txt" >nul 2>nul

echo.
echo ============================================
echo Relay deployed successfully!
echo Copy the https://....workers.dev URL from the output above, then in the Android app Settings:
echo   Relay URL:   ^<worker-url^>
echo   Relay token: %RELAY_TOKEN%
echo.
echo On the laptop, create pc\.env with:
echo   DRKHAS_URL=wss://^<worker-url^>
echo   DRKHAS_TOKEN=%RELAY_TOKEN%
echo ============================================
endlocal
