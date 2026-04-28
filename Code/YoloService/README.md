# YoloService 使用说明

1. 先运行 `Code/Server/scripts/deploy.bat` 部署 Java Web 应用。
2. 进入你为 Tomcat/YOLO 准备的 Python 虚拟环境。
3. 在 `Code/YoloService/` 目录运行 `start.bat`，启动本地检测服务（默认 `127.0.0.1:5000`）。
4. 再启动 Tomcat，访问 `http://localhost:8081/ComputerDesign/`。
5. 登录后，在监控台选择 uploads 目录中的视频，点击“目标检测模式”即可查看逐帧检测结果。

说明：
- 推理使用 `best.pt`，不再依赖原始 `yolo26` 目录。
- 前端通过 SSE 直接接收逐帧检测结果，边检测边显示。
- Python 环境需要已安装 `ultralytics`、`fastapi`、`uvicorn`、`opencv-python`、`requests`。
- 检测到高置信度目标后，Python 服务会调用 `http://127.0.0.1:8081/ComputerDesign/api/alarms/detected` 写入报警记录；如端口不同，可通过环境变量 `COMPUTER_DESIGN_ALARM_API` 覆盖。
- 服务启动后会在控制台输出性能日志：前 5 帧逐帧打印，之后每 30 帧打印一次，并在视频流结束后输出平均耗时汇总。
