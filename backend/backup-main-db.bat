@echo off
chcp 65001 >nul
cd /d "%~dp0"
set TS=%date:~0,4%%date:~5,2%%date:~8,2%_%time:~0,2%%time:~3,2%%time:~6,2%
set TS=%TS: =0%
set OUT=backup\study_room_%TS%.sql
if not exist backup mkdir backup
echo [backup] 正在导出 study_room 到 %OUT% ...
mysqldump -u root -p123456 --single-transaction --routines --triggers study_room > "%OUT%"
if errorlevel 1 (
  echo 备份失败，请检查 MySQL 与账号密码
  pause
  exit /b 1
)
echo [backup] 完成：%OUT%
pause
