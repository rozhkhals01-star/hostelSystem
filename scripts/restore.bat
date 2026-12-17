@echo off
REM NFR-08: restore hostel_db from a backup file. Stop the app first!
REM Usage:  scripts\restore.bat backups\hostel_db_2026-12-01_0200.sql

setlocal
if "%~1"=="" (
  echo Usage: restore.bat path\to\backup.sql
  exit /b 1
)
if "%MYSQL_BIN%"=="" set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.0\bin"
echo This REPLACES the current hostel_db with %~1
set /p OK=Type YES to continue: 
if not "%OK%"=="YES" exit /b 1
"%MYSQL_BIN%\mysql.exe" --login-path=hostel_backup < "%~1"
if errorlevel 1 (
  echo RESTORE FAILED
  exit /b 1
)
echo Restore finished.
