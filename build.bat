@echo off
setlocal
cd /d "%~dp0"

echo ==========================================
echo          Stop Spawn Kills - Build
echo ==========================================
echo.

where java >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java was not found in PATH.
    echo Install a JDK and make sure java.exe is available.
    pause
    exit /b 1
)

for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VERSION=%%~V"
echo Detected Java: %JAVA_VERSION%
echo.

call "%~dp0gradlew.bat" clean build
if errorlevel 1 (
    echo.
    echo BUILD FAILED. Review the errors above.
    pause
    exit /b 1
)

echo.
echo BUILD SUCCESSFUL.
echo JAR: build\libs\StopSpawnKills-1.0.0.jar
pause
