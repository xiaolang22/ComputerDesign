# ComputerDesign

计算机设计大赛项目（迭代一）实现。

本版本以 `需求划分.md` 的迭代一为主，聚焦 PC 端最小可运行系统，往年方案仅作参考。

## 迭代一已实现功能

- 用户注册与登录
- 设备状态展示（USB 摄像头接入占位）
- 实时视频流可视化占位与检测框展示
- 预警展示（图形化提示 + 文本提示）
- 人工核验（确认有效 / 标记误判）
- 报警记录与核验记录存储（当前为内存存储）
- 微信小程序预留 HTTP 接口（仅后端接口）

## 技术栈

- 后端：Spring MVC + Maven + Jetty 11
- 前端：React + TypeScript + Vite
- JDK：21

## 项目结构

```text
ComputerDesign/
├─ Code/
│  └─ Server/
│     ├─ backend/    # 后端工程（Maven）
│     └─ frontend/   # 前端工程（React + Vite）
└─ docs/
```

## 启动方式（一条命令）

进入 `Code/Server/backend` 目录执行：

```powershell
mvn jetty:run
```

说明：

- 该命令会自动执行前端依赖安装、前端构建，并由 Jetty 同时提供前后端服务。
- 首次启动会稍慢（需要下载依赖与 Node 运行时）。

启动后访问：

- http://localhost:8080/

## 主要接口

### 认证

- POST `/api/auth/register`
- POST `/api/auth/login`

### 设备与视频

- GET `/api/devices`
- GET `/api/video/realtime`

### 报警与核验

- GET `/api/alarms`
- POST `/api/alarms/mock`
- POST `/api/alarms/{alarmId}/review`

### 小程序预留接口

- GET `/api/open/miniprogram/latest-alert`
- POST `/api/open/miniprogram/pair`

## 常见问题

### 1. `Address already in use: bind`（8080 端口被占用）

关闭占用 8080 的进程后重新执行：

```powershell
mvn jetty:run
```

### 2. 登录后直接进入监控页

属于正常行为：浏览器 `localStorage` 中存在 `token` 时会自动跳转到监控页。

## 后续规划（迭代二/三）

- 多设备切换与并行检测
- 定量检测与阈值告警增强
- 与微信小程序联动完善
- 算法模块工程化接入
