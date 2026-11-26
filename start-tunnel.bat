@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title 回声音乐 · 公网隧道

rem ---------------------------------------------------------------
rem  把本机 8080 暴露成一个临时 https 地址，供 Cloudflare Worker 反代。
rem  免费临时隧道每次重启地址都会变，变了之后要去改 Worker 的
rem  BACKEND_ORIGIN 变量并重新部署一次（前端不用重新构建）。
rem ---------------------------------------------------------------

set "CF=%~dp0tools\bin\cloudflared.exe"
set "LOG=%~dp0tools\tunnel.log"
set "METRICS=127.0.0.1:20241"

if not exist "%CF%" goto :no_cf

echo 检查本机后端...
curl -s -m 3 -o nul http://localhost:8080/api/app/home
if errorlevel 1 goto :no_backend
echo   后端在线（localhost:8080）
echo.

if exist "%LOG%" del /q "%LOG%" >nul 2>&1

echo 建立隧道中（约 5~10 秒）...
start /b "" "%CF%" tunnel --url http://localhost:8080 --no-autoupdate --metrics %METRICS% --logfile "%LOG%"

set "PUBLIC_URL="
for /l %%i in (1,1,25) do (
    if not defined PUBLIC_URL (
        ping -n 2 127.0.0.1 >nul
        for /f "usebackq delims=" %%J in (`curl -s -m 2 http://%METRICS%/quicktunnel 2^>nul`) do (
            for /f "tokens=2 delims=:," %%u in ("%%J") do (
                set "TMP=%%u"
                set TMP=!TMP: =!
                set TMP=!TMP:"=!
                set TMP=!TMP:}=!
                if not "!TMP!"=="" set "PUBLIC_URL=https://!TMP!"
            )
        )
    )
)

if not defined PUBLIC_URL goto :no_url

echo.
echo ============================================================
echo   公网地址：!PUBLIC_URL!
echo ============================================================
echo.
echo 后台入口： https://hui-sheng-music-app.1510579670.workers.dev
echo.
echo 重启过隧道的话地址会变，需要同步到 Worker：
echo   1. Cloudflare 控制台 -^> Workers and Pages -^> hui-sheng-music-app
echo   2. 设置 -^> 变量和密钥 -^> 把 BACKEND_ORIGIN 改成上面那行地址
echo   3. 保存后点一次「部署」
echo.
echo 这个窗口关掉，隧道就断，外网立刻打不开。
echo 要停掉隧道，按任意键。
echo.
pause >nul
taskkill /f /im cloudflared.exe >nul 2>&1
echo 隧道已停止。
exit /b 0

:no_cf
echo.
echo [错误] 没找到 tools\bin\cloudflared.exe
echo        下载地址：https://github.com/cloudflare/cloudflared/releases/latest
echo        选 cloudflared-windows-amd64.exe，改名 cloudflared.exe 放进 tools\bin\
echo.
pause
exit /b 1

:no_backend
echo.
echo [错误] 本机 8080 没响应，隧道建了也拿不到数据。
echo        先双击 start-server.bat 把后端跑起来，再运行本脚本。
echo.
pause
exit /b 1

:no_url
echo.
echo [错误] 25 秒内没取到隧道地址。日志里含地址的行如下：
echo.
findstr /c:"trycloudflare.com" "%LOG%" 2>nul
echo.
echo        把上面形如 https://xxx.trycloudflare.com 的地址填进 Worker 变量即可。
echo.
pause
exit /b 1
