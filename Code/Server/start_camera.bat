@echo off
REM 快速启动摄像头采集脚本
REM 这个脚本会自动激活 Conda 环境并启动摄像头采集

setlocal enabledelayedexpansion

echo ===============================================
echo Gas Sentinel - 实时摄像头采集启动脚本
echo ===============================================

REM 检查 Conda 是否可用
where conda >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Conda 未找到，请确保已安装 Anaconda/Miniconda
    echo [INFO] 请从以下地址下载：https://docs.conda.io/projects/conda/en/latest/user-guide/install/index.html
    pause
    exit /b 1
)

echo [INFO] 激活 Conda 环境 "tomcat"...
call conda activate tomcat

if errorlevel 1 (
    echo [ERROR] 无法激活 Conda 环境 "tomcat"
    echo [INFO] 请确保已创建环境：conda create -n tomcat python=3.10
    pause
    exit /b 1
)

echo [OK] Conda 环境激活成功

REM 进入 Server 目录
cd /d "%~dp0"
if errorlevel 1 (
    echo [ERROR] 无法进入 Server 目录
    pause
    exit /b 1
)

echo [INFO] 当前目录: %CD%

REM 检查摄像头采集脚本是否存在
if not exist "camera_capture.py" (
    echo [ERROR] 未找到 camera_capture.py 脚本
    echo [INFO] 请确保脚本位于: %CD%\camera_capture.py
    pause
    exit /b 1
)

echo.
echo ===============================================
echo 启动摄像头采集...
echo ===============================================
echo [INFO] 按 Ctrl+C 停止采集

python camera_capture.py

REM 如果 Python 执行失败
if errorlevel 1 (
    echo.
    echo [ERROR] 摄像头采集脚本执行失败
    echo [INFO] 常见原因：
    echo   1. 未安装 OpenCV: pip install opencv-python
    echo   2. 摄像头被占用
    echo   3. Python 版本不支持
    pause
    exit /b 1
)

pause
