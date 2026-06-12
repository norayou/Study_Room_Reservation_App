@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo [study-room] 正在启动后端 http://localhost:8080 ...
call mvn -q spring-boot:run
if errorlevel 1 pause
