@echo off
setlocal

set CONDA_ENV=tomcat
set PROJECT_ROOT=%~dp0..
set YOLO_DIR=%PROJECT_ROOT%\YoloService
set SCRIPTS_DIR=%PROJECT_ROOT%\Server\scripts

echo ========================================
echo  ComputerDesign 一键启动
echo ========================================

rem 激活 conda 环境
echo [1/4] 激活 conda 环境 %CONDA_ENV%...
call conda activate %CONDA_ENV%
if errorlevel 1 (
    echo [ERROR] conda activate %CONDA_ENV% 失败，请确认环境名称正确
    pause
    exit /b 1
)

rem 编译部署
echo [2/4] 编译并部署到 Tomcat...
call "%SCRIPTS_DIR%\deploy.bat"
if errorlevel 1 (
    echo [ERROR] 部署失败
    pause
    exit /b 1
)

rem 重启 Tomcat
echo [3/4] 重启 Tomcat...
call "%CATALINA_HOME%\bin\shutdown.bat" >nul 2>&1
timeout /t 3 /nobreak >nul
call "%CATALINA_HOME%\bin\startup.bat"
if errorlevel 1 (
    echo [ERROR] Tomcat 启动失败，请检查 CATALINA_HOME 是否设置
    pause
    exit /b 1
)

rem 启动 Python 检测服务（新窗口）
echo [4/4] 启动 Python 检测服务...
start "YOLO Detection Service" cmd /k "conda activate %CONDA_ENV% && cd /d "%YOLO_DIR%" && python -m uvicorn detect_server:app --host 127.0.0.1 --port 5000"

echo ========================================
echo  启动完成
echo  访问: http://localhost:8080/ComputerDesign/
echo ========================================
pause
