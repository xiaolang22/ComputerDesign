@echo off
echo ========================================
echo Compiling ComputerDesign Server
echo ========================================

set PROJECT_ROOT=%~dp0..
set SRC_DIR=%PROJECT_ROOT%\src
set WEB_DIR=%PROJECT_ROOT%\web
set CLASSES_DIR=%WEB_DIR%\WEB-INF\classes
set LIB_DIR=%WEB_DIR%\WEB-INF\lib

if exist "%CLASSES_DIR%" rmdir /s /q "%CLASSES_DIR%"
mkdir "%CLASSES_DIR%"

set CLASSPATH=%LIB_DIR%\gson-2.10.1.jar;%CATALINA_HOME%\lib\servlet-api.jar

dir /s /b "%SRC_DIR%\*.java" > "%TEMP%\sources.txt"

echo Compiling...
javac -cp "%CLASSPATH%" -d "%CLASSES_DIR%" -encoding UTF-8 @"%TEMP%\sources.txt"

if errorlevel 1 (
    echo [ERROR] Compilation failed!
    pause
    exit /b 1
) else (
    echo [SUCCESS] Compiled successfully.
    del "%TEMP%\sources.txt"
)

pause
