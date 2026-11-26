@echo off
cd /d "%~dp0server"

rem 先检查 8080 是否已被占用，避免直接抛出 Maven 堆栈
netstat -ano | findstr ":8080" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 (
    echo.
    echo [提示] 8080 端口已被占用，后端可能已经在另一个窗口运行。
    echo.
    echo   如果是回声音乐的后端：直接打开手机 App 即可，不用重复启动。
    echo   如果是其他程序占用：先关闭它，或改 server\src\main\resources\application.yml 里的 server.port。
    echo.
    echo   想强制停掉占用 8080 的进程，可运行同目录下的 stop-server.bat。
    echo.
    pause
    exit /b 1
)

set DB_PASSWORD=123456
echo ========================================
echo  Echo Music API   http://localhost:8080
echo  手机访问地址：
ipconfig | findstr /i "IPv4"
echo ========================================
echo.
call mvnw.cmd -s .mvn/settings-aliyun.xml spring-boot:run
pause
