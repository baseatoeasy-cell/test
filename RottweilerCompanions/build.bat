@echo off
setlocal
set "GRADLE_VERSION=8.8"
set "GRADLE_HOME_LOCAL=%USERPROFILE%\.rottweiler-gradle\gradle-%GRADLE_VERSION%"
where java >nul 2>nul
if errorlevel 1 (
  echo Java 17 is required. Install JDK 17 and reopen this window.
  pause
  exit /b 1
)
java -version 2>&1 | findstr /C:"17." >nul
if errorlevel 1 (
  echo WARNING: This project targets Java 17. Make sure JAVA_HOME points to JDK 17.
)
where gradle >nul 2>nul
if not errorlevel 1 (
  gradle --version | findstr /C:"Gradle 8.8" >nul
  if not errorlevel 1 (
    echo Using system Gradle 8.8...
    gradle --no-daemon clean build
    goto result
  )
)
if not exist "%GRADLE_HOME_LOCAL%\bin\gradle.bat" (
  echo Downloading Gradle %GRADLE_VERSION%...
  if not exist "%USERPROFILE%\.rottweiler-gradle" mkdir "%USERPROFILE%\.rottweiler-gradle"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%TEMP%\gradle-%GRADLE_VERSION%-bin.zip'"
  if errorlevel 1 goto failed
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -Force '%TEMP%\gradle-%GRADLE_VERSION%-bin.zip' '%USERPROFILE%\.rottweiler-gradle'"
  if errorlevel 1 goto failed
)
call "%GRADLE_HOME_LOCAL%\bin\gradle.bat" --no-daemon clean build
:result
if errorlevel 1 goto failed
echo.
echo BUILD OK. The mod jar is in build\libs\
echo Install that jar plus GeckoLib 4.7.2 on the client and server.
pause
exit /b 0
:failed
echo.
echo BUILD FAILED. Copy the complete error message so it can be fixed.
pause
exit /b 1
