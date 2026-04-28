@echo off
setlocal

set SCRIPT_DIR=%~dp0
cd /d "%SCRIPT_DIR%"

echo Starting YOLO detection service...
python -m uvicorn detect_server:app --host 127.0.0.1 --port 5000
