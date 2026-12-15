@echo off
setlocal EnableExtensions
title ErrorBook
cd /d "%~dp0"

echo ==========================================================
echo   ErrorBook - Programming Error Knowledge Base
echo ==========================================================
echo.

rem ---- Optional settings from the .env file (copy .env.example to .env) ----
if exist ".env" (
  for /f "usebackq eol=# tokens=1,* delims==" %%A in (".env") do set "%%A=%%B"
)
set "APP_PORT=8080"
if defined ERRORBOOK_PORT set "APP_PORT=%ERRORBOOK_PORT%"

rem ---- Step 1: check the project files ----
echo [1/4] Checking project files...
if not exist "pom.xml" goto :missingfiles
if not exist "mvnw.cmd" goto :missingfiles
if not exist ".mvn\wrapper\maven-wrapper.properties" goto :missingfiles
if not exist "src\main\java\com\errorbook\ErrorbookApplication.java" goto :missingfiles
if not exist "src\main\resources\application.properties" goto :missingfiles
if not exist "data" mkdir "data"

rem ---- Step 2: check Java ----
echo [2/4] Checking Java...
if defined JAVA_HOME if not exist "%JAVA_HOME%\bin\java.exe" (
  echo [WARN] JAVA_HOME points to a folder without java.exe, ignoring it for this run.
  set "JAVA_HOME="
)
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where java >nul 2>nul
if errorlevel 1 goto :nojava
set "JAVA_VER="
for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i /c:" version "') do set "JAVA_VER=%%~V"
if not defined JAVA_VER goto :badjavaversion
set "JAVA_MAJOR="
for /f "tokens=1 delims=.-+" %%M in ("%JAVA_VER%") do set "JAVA_MAJOR=%%M"
set /a JAVA_NUM=0
set /a JAVA_NUM=%JAVA_MAJOR% 2>nul
if %JAVA_NUM% LSS 21 goto :oldjava
echo       Found Java %JAVA_VER%

rem ---- Step 3: build when needed ----
set "NEED_BUILD=1"
if not exist "target\errorbook.jar" goto :buildcheckdone
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\check-build.ps1" >nul 2>nul
if %errorlevel%==0 set "NEED_BUILD=0"
:buildcheckdone
if "%NEED_BUILD%"=="0" (
  echo [3/4] Application is already built - skipping the build.
  goto :start
)
where javac >nul 2>nul
if errorlevel 1 goto :nojdk
echo [3/4] Building ErrorBook with Maven Wrapper...
echo       The first build downloads Maven and libraries (needs internet, 1-3 minutes).
echo.
call "%~dp0mvnw.cmd" -B -ntp clean package -DskipTests
if errorlevel 1 goto :buildfailed
if not exist "target\errorbook.jar" goto :buildfailed
echo.
echo       Build finished.

:start
rem ---- Step 4: start the server ----
netstat -ano | findstr /R /C:":%APP_PORT% .*LISTENING" >nul 2>nul
if not errorlevel 1 goto :portbusy
echo [4/4] Starting ErrorBook on http://localhost:%APP_PORT% ...
echo       Your browser opens automatically when the server is ready.
echo.
start "" /b powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\wait-and-open.ps1" -Port %APP_PORT%
java -Dfile.encoding=UTF-8 -Xmx512m -jar "target\errorbook.jar"
set "EXITCODE=%errorlevel%"
echo.
if "%EXITCODE%"=="0" (
  echo ErrorBook has stopped.
  goto :end
)
echo [ERROR] ErrorBook stopped with exit code %EXITCODE%. Read the messages above.
echo         More details: logs\errorbook.log
goto :fail

:missingfiles
echo.
echo [ERROR] Some project files are missing. Extract the complete ZIP file first
echo         (right-click, Extract All) and run run.bat from the extracted ErrorBook folder.
goto :fail

:nojava
echo.
echo [ERROR] Java was not found.
echo         Install Java 21 (JDK), for example from https://adoptium.net, then open a NEW window and run run.bat again.
goto :fail

:badjavaversion
echo.
echo [ERROR] Could not read the Java version. Run "java -version" in this window and check that it works.
goto :fail

:oldjava
echo.
echo [ERROR] Java %JAVA_VER% is too old. ErrorBook needs Java 21 or newer.
echo         Install Java 21 (JDK) from https://adoptium.net and run run.bat again.
echo         If you have several Java versions, set JAVA_HOME to the Java 21 folder.
goto :fail

:nojdk
echo.
echo [ERROR] Java was found, but it is only a runtime (JRE): the compiler "javac" is missing.
echo         Install the Java 21 JDK (not JRE) from https://adoptium.net and run run.bat again.
goto :fail

:buildfailed
echo.
echo [ERROR] The build failed. The real Maven error is printed above this message.
echo         Common fixes:
echo           - First build needs internet access to download Maven and libraries.
echo           - Behind a school or company proxy? Set HTTPS_PROXY or ask for repo.maven.apache.org access.
echo           - Make sure "javac -version" shows 21 or newer (a JDK, not a JRE).
echo           - Delete the "target" folder and run run.bat again.
goto :fail

:portbusy
echo.
echo [ERROR] Port %APP_PORT% is already in use.
echo         ErrorBook may already be running: run stop.bat, or open http://localhost:%APP_PORT%
echo         To use another port, copy .env.example to .env and set ERRORBOOK_PORT=8081
goto :fail

:fail
echo.
pause
exit /b 1

:end
pause
exit /b 0
