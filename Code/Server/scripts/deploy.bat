@echo off
echo ========================================
echo Deploying ComputerDesign Server to Tomcat
echo ========================================

rem Get project root (parent of this script)
set PROJECT_ROOT=%~dp0..
set WEB_DIR=%PROJECT_ROOT%\web
set DATA_DIR=%PROJECT_ROOT%\data
set APP_NAME=ComputerDesign
set TOMCAT_APP_DIR=%CATALINA_HOME%\webapps\%APP_NAME%

rem Check Tomcat directory exists
if not exist "%CATALINA_HOME%" (
    echo [ERROR] CATALINA_HOME is not set or Tomcat not found at %CATALINA_HOME%
    pause
    exit /b 1
)

rem Compile
call "%~dp0compile.bat"
if errorlevel 1 (
    echo [ERROR] Compilation failed, deployment aborted.
    pause
    exit /b 1
)

rem Remove old deployment directory if exists
if exist "%TOMCAT_APP_DIR%" (
    echo Removing old deployment...
    rmdir /s /q "%TOMCAT_APP_DIR%"
)

rem Create application directory
mkdir "%TOMCAT_APP_DIR%"

echo Copying web content...
xcopy "%WEB_DIR%\*" "%TOMCAT_APP_DIR%\" /E /I /Y /Q

echo Copying data directory...
xcopy "%DATA_DIR%" "%TOMCAT_APP_DIR%\data\" /E /I /Y /Q

rem Ensure uploads directory exists
if not exist "%TOMCAT_APP_DIR%\uploads" (
    mkdir "%TOMCAT_APP_DIR%\uploads"
)

rem Remove local classes folder to avoid committing compiled classes
set LOCAL_CLASSES_DIR=%WEB_DIR%\WEB-INF\classes
if exist "%LOCAL_CLASSES_DIR%" (
    echo Removing local classes folder: %LOCAL_CLASSES_DIR%
    rmdir /s /q "%LOCAL_CLASSES_DIR%"
)

echo [SUCCESS] Deployment finished.
echo You can now start Tomcat and visit: http://localhost:8080/%APP_NAME%/
pause
