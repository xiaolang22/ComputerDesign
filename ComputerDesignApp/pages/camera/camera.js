const api = require("../../utils/api");

Page({
  data: {
    cameraUrl: "",
    cameraStatus: "未连接",
    statusType: "loading",
    lastUpdateTime: "",
    frameInfo: {},
    detectionResults: [],
    pollingInterval: 1000, // 每 1 秒刷新一次
    isPolling: true,
    cameraHealthy: false
  },

  onLoad() {
    this.checkCameraStatus();
    this.startCameraPolling();
  },

  onUnload() {
    this.stopCameraPolling();
  },

  onPullDownRefresh() {
    this.manualRefresh();
    wx.stopPullDownRefresh();
  },

  // 检查摄像头状态
  async checkCameraStatus() {
    try {
      const response = await api.get("/api/camera?action=status");
      const isHealthy = response.running || false;
      
      this.setData({
        cameraHealthy: isHealthy,
        cameraStatus: isHealthy ? "摄像头在线" : "摄像头离线，请启动采集脚本",
        statusType: isHealthy ? "success" : "error"
      });
      
      if (isHealthy) {
        this.loadLatestFrame();
      }
    } catch (error) {
      console.error("检查摄像头状态失败:", error);
      this.setData({
        cameraStatus: "状态查询失败: " + (error.message || "未知错误"),
        statusType: "error",
        cameraHealthy: false
      });
    }
  },

  // 加载最新摄像头帧
  async loadLatestFrame() {
    try {
      // 获取图像 URL（添加时间戳防止缓存）
      const timestamp = Date.now();
      const imageUrl = `http://localhost:8080/ComputerDesign/api/camera?action=image&t=${timestamp}`;
      
      this.setData({
        cameraUrl: imageUrl,
        lastUpdateTime: new Date().toLocaleTimeString()
      });
      
      // 同时加载元数据
      this.loadFrameMetadata();
    } catch (error) {
      console.error("加载摄像头帧失败:", error);
      this.setData({
        cameraStatus: "加载图像失败: " + (error.message || "未知错误"),
        statusType: "error"
      });
    }
  },

  // 加载帧元数据
  async loadFrameMetadata() {
    try {
      const metadata = await api.get("/api/camera?action=meta");
      
      this.setData({
        frameInfo: {
          timestamp: metadata.timestamp || "-",
          frameCount: metadata.frame_count || 0,
          width: metadata.width || 0,
          height: metadata.height || 0
        }
      });
    } catch (error) {
      console.warn("加载元数据失败:", error);
      // 元数据失败不影响图像显示
    }
  },

  // 启动摄像头轮询
  startCameraPolling() {
    this.stopCameraPolling();
    
    // 首先进行一次完整检查
    this.checkCameraStatus();
    
    // 然后定期更新图像
    this.pollingTimer = setInterval(() => {
      if (this.data.isPolling && this.data.cameraHealthy) {
        this.loadLatestFrame();
      }
    }, this.data.pollingInterval);
    
    // 每 10 秒检查一次摄像头状态
    this.statusCheckTimer = setInterval(() => {
      this.checkCameraStatus();
    }, 10000);
  },

  // 停止摄像头轮询
  stopCameraPolling() {
    if (this.pollingTimer) {
      clearInterval(this.pollingTimer);
      this.pollingTimer = null;
    }
    if (this.statusCheckTimer) {
      clearInterval(this.statusCheckTimer);
      this.statusCheckTimer = null;
    }
  },

  // 改变轮询间隔
  changePollingInterval(newInterval) {
    this.setData({
      pollingInterval: newInterval
    });
    this.startCameraPolling();
  },

  // 手动刷新
  manualRefresh() {
    this.setData({
      statusType: "loading"
    });
    this.checkCameraStatus();
  },

  // 切换轮询状态
  togglePolling() {
    const newState = !this.data.isPolling;
    this.setData({
      isPolling: newState
    });
    
    if (newState) {
      this.startCameraPolling();
    } else {
      this.stopCameraPolling();
    }
  }
});