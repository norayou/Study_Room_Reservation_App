@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo 删除本项目的 IDEA 缓存（不影响代码）...
if exist ".idea\workspace.xml" del /f /q ".idea\workspace.xml"
if exist ".idea\shelf" rmdir /s /q ".idea\shelf"
for %%f in (*.iml) do del /f /q "%%f"
echo 完成。请重新运行 open-idea.bat 或 File -^> Open 本目录。
pause
