@echo off
chcp 65001 >nul
cd /d "%~dp0"
setlocal EnableDelayedExpansion

echo [study-room] Fix IDEA crash when opening backend...
echo.

set "EXTERNAL_MAVEN="
if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "EXTERNAL_MAVEN=%MAVEN_HOME%"
if not defined EXTERNAL_MAVEN if exist "E:\GDBYwork\weifuwu\software\apache-maven-3.9.6\bin\mvn.cmd" (
    set "EXTERNAL_MAVEN=E:\GDBYwork\weifuwu\software\apache-maven-3.9.6"
)
if not defined EXTERNAL_MAVEN (
    for /f "delims=" %%M in ('where mvn 2^>nul') do (
        if not defined EXTERNAL_MAVEN (
            set "MVN=%%~dpM"
            set "MVN=!MVN:~0,-5!"
            if exist "!MVN!bin\mvn.cmd" set "EXTERNAL_MAVEN=!MVN!"
        )
    )
)
if not defined EXTERNAL_MAVEN (
    echo [ERROR] Apache Maven not found. Install Maven 3.6+ or set MAVEN_HOME.
    if /i not "%~1"=="/nopause" pause
    exit /b 1
)
echo External Maven: %EXTERNAL_MAVEN%

set "PLEXUS_JAR="
for %%F in ("%EXTERNAL_MAVEN%\lib\plexus-interpolation-*.jar") do set "PLEXUS_JAR=%%F"
if not exist "%PLEXUS_JAR%" (
    echo [ERROR] Missing plexus-interpolation in %EXTERNAL_MAVEN%\lib
    if /i not "%~1"=="/nopause" pause
    exit /b 1
)

set "IDEA_FIXED=0"
for %%I in (
    "E:\idea\IntelliJ IDEA 2022.3.3\plugins\maven\lib\maven3\lib"
    "C:\Program Files\JetBrains\IntelliJ IDEA 2022.3.3\plugins\maven\lib\maven3\lib"
    "C:\Program Files\JetBrains\IntelliJ IDEA 2022.3\plugins\maven\lib\maven3\lib"
    "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2022.3.3\plugins\maven\lib\maven3\lib"
) do (
    if exist %%I (
        if not exist "%%~I\plexus-interpolation-1.26.jar" (
            copy /Y "%PLEXUS_JAR%" "%%~I\" >nul
            echo Patched: %%~I\plexus-interpolation-1.26.jar
        ) else (
            echo OK: %%~I\plexus-interpolation-1.26.jar
        )
        set "IDEA_FIXED=1"
    )
)
if "!IDEA_FIXED!"=="0" echo [INFO] IDEA 2022.3 install not found; project uses external Maven in .idea\misc.xml

if exist ".idea\workspace.xml" del /f /q ".idea\workspace.xml"
if exist ".idea\shelf" rmdir /s /q ".idea\shelf"
for %%f in (*.iml) do del /f /q "%%f"

if exist "%LOCALAPPDATA%\JetBrains\IntelliJIdea2022.3\Maven" (
    rmdir /s /q "%LOCALAPPDATA%\JetBrains\IntelliJIdea2022.3\Maven"
    echo Cleared IntelliJIdea2022.3\Maven cache
)
if exist "%LOCALAPPDATA%\JetBrains\IntelliJIdea2022.3\compile-server" (
    rmdir /s /q "%LOCALAPPDATA%\JetBrains\IntelliJIdea2022.3\compile-server"
    echo Cleared compile-server cache
)

echo.
echo [DONE] Run open-idea.bat or File -^> Open this backend folder.
echo.
if /i not "%~1"=="/nopause" pause
