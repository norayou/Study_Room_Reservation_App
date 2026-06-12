@echo off
chcp 65001 >nul
cd /d "%~dp0"

call "%~dp0fix-idea-maven.bat" /nopause
if errorlevel 1 exit /b 1

set "IDEA_EXE="
for %%I in (
  "E:\idea\IntelliJ IDEA 2022.3.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA 2022.3.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA 2022.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA 2024.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA 2024.2\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA 2024.1\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA 2023.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2022.3.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2024.3\bin\idea64.exe"
  "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2024.2\bin\idea64.exe"
) do if exist %%I set "IDEA_EXE=%%~I"

if not defined IDEA_EXE (
  echo 未找到 IDEA，请手动：File -^> Open -^> 选择本目录 backend
  pause
  exit /b 1
)

echo 使用: %IDEA_EXE%
echo 打开项目: %CD%
start "" "%IDEA_EXE%" "%CD%"
echo.
echo 打开后请：
echo   1. Trust Project
echo   2. File -^> Project Structure -^> SDK 选 JDK 17
echo   3. 右侧 Maven 面板点 Reload
echo   4. 运行 StudyRoomApplication
pause
