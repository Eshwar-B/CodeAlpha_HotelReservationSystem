@echo off
:: ====================================================================
:: CodeAlpha Hotel Reservation System — Live Demo Startup (Windows)
:: ====================================================================
setlocal enabledelayedexpansion

cd /d "%~dp0"

:: --- Locate Java ---
set "JAVA_CMD="
if not defined JAVA_CMD (
    where java >nul 2>&1 && set "JAVA_CMD=java"
)
if not defined JAVA_CMD (
    if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
)
if not defined JAVA_CMD (
    if exist "D:\advancedJava\jdk-24\bin\java.exe" set "JAVA_CMD=D:\advancedJava\jdk-24\bin\java.exe"
)
if not defined JAVA_CMD (
    echo ERROR: Could not find java. Set JAVA_HOME or add java to PATH.>&2
    exit /b 1
)

:: --- Locate Maven ---
set "MVN_CMD="
where mvn >nul 2>&1 && set "MVN_CMD=mvn"
if not defined MVN_CMD (
    if exist "C:\Users\Eshwar Boini\.m2\wrapper\dists\apache-maven-3.9.9\977a63e90f436cd6ade95b4c0e10c20c\bin\mvn.cmd" set "MVN_CMD=C:\Users\Eshwar Boini\.m2\wrapper\dists\apache-maven-3.9.9\977a63e90f436cd6ade95b4c0e10c20c\bin\mvn.cmd"
)
if not defined MVN_CMD (
    echo ERROR: Could not find maven (mvn).>&2
    exit /b 1
)

:: --- Locate Gson runtime dependency ---
set "GSON_JAR="
for %%f in ("%USERPROFILE%\.m2\repository\com\google\code\gson\gson\*\gson-*.jar") do (
    if not defined GSON_JAR set "GSON_JAR=%%f"
)
if not defined GSON_JAR (
    echo ERROR: Could not find gson jar in %USERPROFILE%\.m2. Run 'mvn package' once to download dependencies.>&2
    exit /b 1
)

set "PORT=%1"
if not defined PORT set PORT=8088

echo ================================================================
echo CodeAlpha Hotel Reservation System
echo ================================================================
echo Java:  %JAVA_CMD%
echo Maven: %MVN_CMD%
echo Gson:  %GSON_JAR%
echo Port:  %PORT%
echo ================================================================

echo [1/2] Building with Maven...
"%MVN_CMD%" -q package

echo [2/2] Starting server on http://localhost:%PORT%/
echo    Frontend: http://localhost:%PORT%/
echo    API:      http://localhost:%PORT%/api/rooms
echo    Press Ctrl+C to stop.
echo ------------------------------------------------------------
"%JAVA_CMD%" -cp "target/classes;%GSON_JAR%" com.github.codealpha.HotelServer %PORT%
