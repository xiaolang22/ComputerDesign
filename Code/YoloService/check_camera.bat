@echo off
conda activate tomcat
cd /d "%~dp0"
python check_camera.py
pause
