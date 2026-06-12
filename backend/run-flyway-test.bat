@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo [flyway-test] 创建测试库 study_room_flyway_test ...
mysql -u root -p123456 < sql\00_create_flyway_test_db.sql
if errorlevel 1 (
  echo 请确认 MySQL 已启动且账号密码正确
  pause
  exit /b 1
)
echo [flyway-test] 使用 Flyway 配置启动（端口 8081，库 study_room_flyway_test）...
call mvn -q spring-boot:run -Dspring-boot.run.profiles=flyway-test
if errorlevel 1 pause
