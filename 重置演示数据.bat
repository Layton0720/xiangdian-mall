@echo off
set "ROOT=%~dp0"
echo Resetting database xd_mall on 127.0.0.1:3306 ...
cd /d "%ROOT%xd-mall\sql"
"D:\0_Software\Java\MySQL\bin\mysql.exe" --host=127.0.0.1 --port=3306 --user=root --password=root --default-character-set=utf8mb4 < xd_mall_init.sql
if errorlevel 1 (
    echo.
    echo [FAILED] Check that MySQL80 service is running and root password is root.
) else (
    echo.
    echo [OK] Database reset: 4 on-shelf products, 7 orders, 5 after-sales, 4 cart items.
)
pause
