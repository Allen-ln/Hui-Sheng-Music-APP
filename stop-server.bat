@echo off

set FOUND=0
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
    set FOUND=1
    echo 发现占用 8080 的进程 PID=%%p
    tasklist /FI "PID eq %%p" | findstr /I "java.exe"
)

if "%FOUND%"=="0" (
    echo 8080 端口当前空闲，没有需要停止的进程。
    pause
    exit /b 0
)

echo.
set /p CONFIRM=确认结束上述进程？(Y/N):
if /i not "%CONFIRM%"=="Y" (
    echo 已取消。
    pause
    exit /b 0
)

for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
    taskkill /PID %%p /F
)

echo 完成。
pause
