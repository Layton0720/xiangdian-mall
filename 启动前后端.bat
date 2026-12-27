@echo off
set "ROOT=%~dp0"
cd /d "%ROOT%"
echo ==========================================================
echo   XiangDian Mall  -  start backend + frontend
echo   (MySQL 3306 is a Windows service "MySQL80", already running)
echo ==========================================================

netstat -ano | findstr ":8080" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo [1/2] Starting backend on port 8080, please wait about 15s ...
    start "xd-mall-backend" "%ROOT%_tmp\start_backend.bat"
    ping -n 19 127.0.0.1 >nul
) else (
    echo [1/2] Backend 8080 is already running
)

netstat -ano | findstr ":5173" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo [2/2] Starting frontend on port 5173 ...
    start "xd-mall-frontend" "%ROOT%_tmp\start_frontend.bat"
    ping -n 9 127.0.0.1 >nul
) else (
    echo [2/2] Frontend 5173 is already running
)

echo.
echo Done. Opening http://127.0.0.1:5173
echo API docs:     http://127.0.0.1:8080/api/v1/doc.html
start "" "http://127.0.0.1:5173"
