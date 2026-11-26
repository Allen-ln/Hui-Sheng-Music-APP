@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title 回声音乐 · 公网访问

rem ---------------------------------------------------------------
rem  一条命令把「后台页面 + 接口」一起发布到公网：
rem    本机 8787 由一个 node 小服务承担：静态文件取自 admin-web\dist，
rem    /api 与 /uploads 转发到本机 8080，然后 cloudflared 把 8787 映射出去。
rem  所以对外只有一个地址，页面和接口同源，不存在跨域问题。
rem ---------------------------------------------------------------

set "CF=%~dp0tools\bin\cloudflared.exe"
set "LOG=%~dp0tools\tunnel.log"
set "METRICS=127.0.0.1:20241"
set "PORT=8787"

if not exist "%CF%" goto :no_cf
if not exist "%~dp0admin-web\dist\index.html" goto :no_dist
where node >nul 2>&1
if errorlevel 1 goto :no_node

echo 检查本机后端...
curl -s -m 3 -o nul http://localhost:8080/api/app/home
if errorlevel 1 goto :no_backend
echo   后端在线 localhost:8080

echo 启动发布服务 127.0.0.1:%PORT% ...
start /b "" node "%~dp0tools\serve-public.mjs" %PORT%
ping -n 3 127.0.0.1 >nul

curl -s -m 3 -o nul http://127.0.0.1:%PORT%/
if errorlevel 1 goto :no_local
echo   发布服务就绪

if exist "%LOG%" del /q "%LOG%" >nul 2>&1
echo 建立隧道 约 5 到 10 秒 ...
start /b "" "%CF%" tunnel --url http://127.0.0.1:%PORT% --no-autoupdate --metrics %METRICS% --logfile "%LOG%"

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
echo   公网地址  !PUBLIC_URL!
echo ============================================================
echo.
echo 浏览器直接打开这个地址就是管理后台，账号 admin 密码 admin123。
echo App 端如果要连这条地址，在代码里改 BASE_URL 后重新打包；
echo 手机 App 本身仍建议走局域网 192.168.130.161:8080。
echo.
echo 注意 关掉这个窗口 或者电脑睡眠，外网立刻打不开。
echo 另外地址每次重启都会变 想固定得用自己域名做具名隧道。
echo.
echo 按任意键停止发布。

pause >nul
taskkill /f /im cloudflared.exe >nul 2>&1
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":%PORT%" ^| findstr LISTENING') do taskkill /f /pid %%p >nul 2>&1
echo 已停止。
exit /b 0

:no_cf
echo.
echo [错误] 没找到 tools\bin\cloudflared.exe
echo        下载 https://github.com/cloudflare/cloudflared/releases/latest
echo        选 cloudflared-windows-amd64.exe 改名 cloudflared.exe 放进 tools\bin\
echo.
pause
exit /b 1

:no_dist
echo.
echo [错误] 没找到 admin-web\dist\index.html
echo        先在 admin-web 目录执行 npm run build
echo.
pause
exit /b 1

:no_node
echo.
echo [错误] 找不到 node，无法启动本地发布服务。
echo        装 Node 22 LTS 后重试 https://nodejs.org/
echo.
pause
exit /b 1

:no_backend
echo.
echo [错误] 本机 8080 没响应，隧道建了也拿不到数据。
echo        先双击 start-server.bat 把后端跑起来。
echo.
pause
exit /b 1

:no_local
echo.
echo [错误] 8787 端口的发布服务起不来，可能被占用。
echo        换端口 命令行执行 node tools\serve-public.mjs 8788
echo.
pause
exit /b 1

:no_url
echo.
echo [错误] 25 秒内没拿到隧道地址，看 tools\tunnel.log 里的报错。
echo        常见原因是网络到不了 Cloudflare 或者临时隧道被限流 等一两分钟再试。
echo.
pause
exit /b 1
