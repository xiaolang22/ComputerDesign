const api = require("../../utils/api");

Page({
  data: {
    selectedDeviceId: null,
    message: "",
    messageType: "",
    loading: false,
    devices: []
  },

  onLoad() {
    this.loadDevices();
  },

  async loadDevices() {
    this.setData({ loading: true, message: "", messageType: "" });
    try {
      const devices = await api.get("/api/devices");
      const mappedDevices = (devices || []).map((item) => {
        const online = String(item.status || "").toLowerCase() === "online";
        return {
          id: item.id,
          name: item.name,
          location: online ? "在线设备" : "离线设备",
          code: `DEV-${String(item.id).padStart(3, "0")}`,
          status: online ? "在线" : "离线",
          statusClass: online ? "device-tag--online" : "device-tag--offline",
          online
        };
      });

      this.setData({
        devices: mappedDevices,
        selectedDeviceId: mappedDevices.length ? mappedDevices[0].id : null,
        message: mappedDevices.length ? "设备列表已加载" : "当前没有可用设备",
        messageType: mappedDevices.length ? "success" : "error"
      });
    } catch (error) {
      this.setData({
        message: error.message || "设备列表加载失败",
        messageType: "error"
      });
    } finally {
      this.setData({ loading: false });
    }
  },

  selectDevice(event) {
    const selectedDeviceId = Number(event.currentTarget.dataset.id);
    this.setData({
      selectedDeviceId,
      message: `已选择设备 #${selectedDeviceId}`,
      messageType: "success"
    });
  },

  confirmPairing() {
    const device = this.data.devices.find((item) => item.id === this.data.selectedDeviceId);
    if (!device) {
      this.setData({ message: "请先选择设备", messageType: "error" });
      return;
    }

    wx.setStorageSync("deviceId", device.id);
    wx.setStorageSync("deviceName", device.name);

    this.setData({
      message: `已配对到 ${device.name}，即将进入预警页`,
      messageType: "success"
    });

    setTimeout(() => {
      wx.redirectTo({ url: "/pages/alert/alert" });
    }, 500);
  },

  openCameraPage() {
    wx.navigateTo({ url: "/pages/camera/camera" });
  }
});