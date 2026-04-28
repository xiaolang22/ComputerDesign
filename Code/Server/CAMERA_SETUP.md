# Python 实时摄像头采集系统 - 启动指南

## 系统概述

该系统使用 **Python + OpenCV** 替代 OpenNI2 SDK，实现实时摄像头采集、图像保存和后端服务集成。

### 架构设计

```
┌─────────────────────────────────────────────────────────────┐
│                                                               │
│  摄像头采集进程 (Python)                                      │
│  ├─ 实时读取摄像头帧                                         │
│  ├─ 保存最新帧 (latest.jpg)                                 │
│  └─ 保存元数据 (latest_meta.json)                          │
│                     ↓                                         │
│  后端图像服务 (Java Servlet)                                 │
│  ├─ /api/camera?action=image     → 获取最新摄像头帧          │
│  ├─ /api/camera?action=meta      → 获取帧元数据             │
│  └─ /api/camera?action=status    → 获取摄像头状态           │
│                     ↓                                         │
│  Mini Program 前端                                            │
│  └─ 轮询请求最新图像 (1秒一次)                               │
│                                                               │
└─────────────────────────────────────────────────────────────┘
```

## 前置准备

### 1. 确认 Python 环境

```bash
# 使用已有的 conda 环境 "tomcat"
conda activate tomcat

# 验证 Python 版本
python --version

# 验证 OpenCV 已安装
python -c "import cv2; print(f'OpenCV version: {cv2.__version__}')"
```

### 2. 检查摄像头权限（Windows）

- 如果无法打开摄像头，检查 Windows 设置 → 隐私和安全 → 摄像头
- 确保允许应用访问摄像头

### 3. 验证后端部署

- Tomcat 应运行在 `http://localhost:8080`
- ComputerDesign 应用已部署
- `/api/camera` 端点已注册（参考 web.xml）

## 启动步骤

### 步骤 1：启动 Tomcat 后端

```bash
# 进入服务器目录
cd "c:\Users\zhengyi\Desktop\computer design\ComputerDesign\Code\Server"

# 部署脚本（如需）
.\scripts\deploy.bat
```

### 步骤 2：启动摄像头采集脚本

在新的终端窗口中：

```bash
# 激活 Conda 环境
conda activate tomcat

# 进入服务器目录
cd "c:\Users\zhengyi\Desktop\computer design\ComputerDesign\Code\Server"

# 启动摄像头采集
python camera_capture.py
```

**预期输出：**

```
============================================================
OpenNI2 替代方案：Python + OpenCV 实时摄像头采集
============================================================
[INFO] 正在打开摄像头 0...
[INFO] 摄像头已打开 - 分辨率: 1280x720, FPS: 30
[INFO] 摄像头采集开始...
[INFO] 帧数: 30, 实际 FPS: 30.2
[INFO] 帧数: 60, 实际 FPS: 30.1
...
```

### 步骤 3：验证采集效果

检查生成的文件：

```bash
# 查看最新帧
.\web\uploads\latest.jpg

# 查看元数据
.\web\uploads\latest_meta.json
```

**latest_meta.json 示例：**

```json
{
  "timestamp": "2026-04-28T15:30:45.123456",
  "frame_count": 150,
  "width": 1280,
  "height": 720,
  "channels": 3
}
```

### 步骤 4：在 Mini Program 中查看

打开微信开发者工具，进入**相机**页面（camera 页面）：

- 页面应显示实时摄像头画面
- 显示当前帧的分辨率、帧数、更新时间
- 可使用"刷新图像"按钮手动更新
- 可使用"停止/启动轮询"按钮控制自动更新

## API 端点说明

### 获取最新摄像头帧

**请求：**
```
GET /api/camera?action=image
```

**响应：** JPEG 图像二进制数据

**HTTP 响应头：**
```
Content-Type: image/jpeg
Cache-Control: no-cache, no-store, must-revalidate
```

### 获取摄像头元数据

**请求：**
```
GET /api/camera?action=meta
```

**响应示例：**
```json
{
  "timestamp": "2026-04-28T15:30:45.123456",
  "frame_count": 150,
  "width": 1280,
  "height": 720,
  "channels": 3
}
```

### 获取摄像头状态

**请求：**
```
GET /api/camera?action=status
```

**响应示例：**
```json
{
  "running": true,
  "latestFrameExists": true,
  "lastUpdateTime": 1714312245123,
  "message": "摄像头正常运行"
}
```

## 故障排查

### 问题 1：摄像头无法打开

**症状：** `[ERROR] 无法打开摄像头 0`

**解决方案：**

```bash
# 检查摄像头设备
# Windows 下列出所有摄像头
python -c "
import cv2
for i in range(10):
    cap = cv2.VideoCapture(i)
    if cap.isOpened():
        print(f'摄像头 {i} 可用')
        cap.release()
"

# 如果没有摄像头 0，修改脚本中的参数
# 将 CameraCapture(camera_id=0, ...) 改为对应的 ID
```

### 问题 2：后端无法读取图像

**症状：** Mini Program 显示"摄像头暂无图像"

**解决方案：**

```bash
# 检查 latest.jpg 是否存在
ls -la "web\uploads\latest.jpg"

# 检查文件大小（应 > 10KB）
# 如果为 0 字节，摄像头采集脚本可能未运行

# 验证后端是否正常工作
curl "http://localhost:8080/ComputerDesign/api/camera?action=status"
```

### 问题 3：性能问题（FPS 过低）

**症状：** 图像更新缓慢，FPS < 15

**解决方案：**

```python
# 修改 camera_capture.py 中的分辨率和帧率
camera = CameraCapture(
    camera_id=0,
    output_dir="web/uploads",
    fps=15,  # 从 30 降低到 15
    target_width=640,  # 降低分辨率
    target_height=480
)
```

## 集成 YOLO 实时检测

### 下一步计划

实时摄像头采集完成后，可以集成 YOLO 检测：

1. **创建检测脚本** `detect_realtime.py`：
   - 读取最新帧 (latest.jpg)
   - 运行 YOLO 推理
   - 保存检测结果 (latest_result.json)

2. **添加后端端点** `/api/camera/detect`：
   - 返回最新检测结果

3. **更新 Mini Program** 显示检测框和标签

### 示例代码

```python
# detect_realtime.py
from ultralytics import YOLO
import json
import cv2
import os

model = YOLO('best.pt')

while True:
    frame_path = 'web/uploads/latest.jpg'
    if os.path.exists(frame_path):
        frame = cv2.imread(frame_path)
        results = model(frame, conf=0.25)
        
        detections = []
        for result in results:
            for box in result.boxes:
                detections.append({
                    'class': int(box.cls),
                    'confidence': float(box.conf),
                    'bbox': {
                        'x': float(box.xyxy[0][0]),
                        'y': float(box.xyxy[0][1]),
                        'w': float(box.xyxy[0][2] - box.xyxy[0][0]),
                        'h': float(box.xyxy[0][3] - box.xyxy[0][1])
                    }
                })
        
        with open('web/uploads/latest_result.json', 'w') as f:
            json.dump({'detections': detections}, f)
```

## 日志文件

摄像头采集脚本的日志输出可重定向到文件：

```bash
# 运行并保存日志
python camera_capture.py > camera.log 2>&1
```

## 停止服务

### 停止摄像头采集

在摄像头采集终端中按 **Ctrl + C**

### 停止 Tomcat

使用 shutdown 脚本或在 Tomcat Manager 中停止应用

## 文件清单

| 文件 | 位置 | 说明 |
|-----|------|------|
| camera_capture.py | Server/ | 摄像头采集脚本 |
| CameraStreamServlet.java | Server/src/com/servlet/ | Java 图像服务 Servlet |
| web.xml | Server/web/WEB-INF/ | 已注册 /api/camera 端点 |
| camera.wxml | ComputerDesignApp/pages/camera/ | Mini Program UI |
| camera.js | ComputerDesignApp/pages/camera/ | Mini Program 逻辑 |
| camera.wxss | ComputerDesignApp/pages/camera/ | Mini Program 样式 |

## 常用命令速查

```bash
# 完整启动流程
cd "c:\Users\zhengyi\Desktop\computer design\ComputerDesign\Code\Server"
conda activate tomcat
python camera_capture.py

# 检查状态
curl "http://localhost:8080/ComputerDesign/api/camera?action=status"

# 下载最新帧
curl "http://localhost:8080/ComputerDesign/api/camera?action=image" -o latest.jpg

# 查看元数据
curl "http://localhost:8080/ComputerDesign/api/camera?action=meta"
```

---

**更新时间：** 2026-04-28  
**版本：** 1.0  
**作者：** Gas Sentinel 开发团队
