@echo off
setlocal

set "APP_HOME=%~dp0"
set "WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar"
set "WRAPPER_URL=https://raw.githubusercontent.com/gradle/gradle/v9.2.1/gradle/wrapper/gradle-wrapper.jar"
set "WRAPPER_SHA256=423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9"

if not exist "%APP_HOME%gradle\wrapper" mkdir "%APP_HOME%gradle\wrapper"

if not exist "%WRAPPER_JAR%" (
    echo Gradle Wrapper JAR is missing. Downloading the official Gradle 9.2.1 wrapper...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri '%WRAPPER_URL%' -OutFile '%WRAPPER_JAR%'"
    if errorlevel 1 (
        echo ERROR: Could not download Gradle Wrapper. Check your internet connection.
        exit /b 1
    )
)

for /f %%H in ('certutil -hashfile "%WRAPPER_JAR%" SHA256 ^| findstr /r /v "hash CertUtil"') do set "ACTUAL_SHA256=%%H"
if /i not "%ACTUAL_SHA256%"=="%WRAPPER_SHA256%" (
    del "%WRAPPER_JAR%" >nul 2>&1
    echo ERROR: Gradle Wrapper checksum verification failed.
    exit /b 1
)

if not defined JAVA_HOME (
    where java >nul 2>&1
    if errorlevel 1 (
        echo ERROR: Java was not found. Install Java 25 and set JAVA_HOME.
        exit /b 1
    )
    set "JAVA_CMD=java"
) else (
    set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
)

"%JAVA_CMD%" -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%
