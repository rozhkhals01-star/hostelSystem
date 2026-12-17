@echo off
REM NFR-08: full backup of the hostel_db MySQL database (run every night by Task Scheduler).
REM One-time set-up of the saved login (the password is stored encrypted by MySQL, not in this file):
REM   mysql_config_editor set --login-path=hostel_backup --user=root --password
REM See docs\backup-and-restore.md

setlocal
if "%MYSQL_BIN%"=="" set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.0\bin"
cd /d "%~dp0.."
if not exist backups mkdir backups

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HHmm"') do set STAMP=%%i
set "FILE=backups\hostel_db_%STAMP%.sql"

"%MYSQL_BIN%\mysqldump.exe" --login-path=hostel_backup --single-transaction --databases hostel_db --result-file="%FILE%"
if errorlevel 1 (
  echo BACKUP FAILED
  exit /b 1
)
echo Backup written to %FILE%

REM keep the last 14 days of backups
forfiles /p backups /m hostel_db_*.sql /d -14 /c "cmd /c del @path" 2>nul
exit /b 0
