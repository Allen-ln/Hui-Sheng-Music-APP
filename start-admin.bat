@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0admin-web"

rem ---------------------------------------------------------------
rem  Vite 8 需要 Node 20.19+（rolldown 用了 Node 20 才有的 util.styleText）。
rem  本机 D 盘的 Node 是 18.17.1，直接跑会报 does not provide an export named styleText。
rem  所以这里先探测一个够新的 Node，再启动，不去改系统环境。
rem  想指定某个绿色版 Node，先 set ECHO_NODE_DIR=它的目录 再运行本脚本。
rem ---------------------------------------------------------------

netstat -ano | findstr ":5173" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 goto :busy

set "NODE_DIR="
if defined ECHO_NODE_DIR call :probe "%ECHO_NODE_DIR%"
if not defined NODE_DIR call :probe_latest "%USERPROFILE%\.workbuddy\binaries\node\versions"
if not defined NODE_DIR call :probe "%LOCALAPPDATA%\Programs\nodejs"
if not defined NODE_DIR call :probe "%PROGRAMFILES%\nodejs"
if not defined NODE_DIR call :probe_from_path
if not defined NODE_DIR goto :no_node

set "PATH=%NODE_DIR%;%PATH%"

echo ========================================
echo  Echo Music Admin   http://localhost:5173
echo  账号 admin / 密码 admin123
echo  需先启动 start-server.bat（后端 8080）
echo ========================================
for /f "tokens=*" %%v in ('"%NODE_DIR%\node.exe" -v') do echo  运行时 Node %%v
echo.
call npm run dev
pause
exit /b 0

:busy
echo.
echo [提示] 5173 端口已被占用，管理后台可能已经在另一个窗口运行。
echo   直接在浏览器打开 http://localhost:5173 即可。
echo.
pause
exit /b 1

:no_node
echo.
echo [错误] 没找到 Node 20.19 或更高版本，Vite 8 起不来。
echo        当前 PATH 里的 node：
where node >nul 2>&1
if not errorlevel 1 node -v
echo.
echo   三种解决办法，任选一个：
echo    1) 装 Node 22 LTS：https://nodejs.org/  （装完关掉这个窗口重新运行）
echo    2) 已经有绿色版 Node 22，把它的目录直接告诉脚本：
echo         set ECHO_NODE_DIR=D:\node22
echo       set 之后再运行 start-admin.bat
echo    3) 想彻底换掉系统里的 18，把 D:\Node 改名备份，解开新版覆盖同名目录即可
echo.
pause
exit /b 1

:probe
rem 用法: call :probe "某个 Node 目录"；合格且之前没找到时写入 NODE_DIR
if defined NODE_DIR goto :eof
if not exist "%~1\node.exe" goto :eof
set "MAJOR="
for /f "usebackq tokens=1 delims=." %%a in (`"%~1\node.exe" -v`) do set "MAJOR=%%a"
if not defined MAJOR goto :eof
set "MAJOR=!MAJOR:v=!"
if !MAJOR! LSS 20 goto :eof
set "NODE_DIR=%~1"
goto :eof

:probe_latest
rem 用法: call :probe_latest "版本根目录"，按 22 优先、20 其次取最新
for /d %%d in ("%~1\22*") do call :probe "%%~fd"
for /d %%d in ("%~1\20*") do call :probe "%%~fd"
rem 版本号换了（比如以后升到 24）也能兜住：遍历全部，合格即用
for /d %%d in ("%~1\*") do call :probe "%%~fd"
goto :eof

:probe_from_path
for /f "delims=" %%n in ('where node 2^>nul') do call :probe "%%~dpn"
goto :eof
