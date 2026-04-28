const api = require("../../utils/api");

Page({
  data: {
    currentDevice: "未选择设备",
    alarmCount: 0,
    sections: [],
    message: "",
    messageType: ""
  },

  onLoad() {
    this.loadAlarms();
    this.pollingTimer = setInterval(() => {
      this.loadAlarms();
    }, 10000);
  },

  onShow() {
    this.loadAlarms();
  },

  onUnload() {
    if (this.pollingTimer) {
      clearInterval(this.pollingTimer);
      this.pollingTimer = null;
    }
  },

  normalizeAlarm(alarm) {
    const status = String(alarm.status || "PENDING").toUpperCase();
    const score = Math.round((Number(alarm.confidence) || 0) * 100);
    const amount = `${(Number(alarm.confidence) || 0).toFixed(2)} ppm`;
    const level = status === "CONFIRMED" ? "已确认" : status === "REJECTED" ? "误报" : score >= 90 ? "高危" : "待核验";

    return {
      id: alarm.id,
      deviceName: alarm.deviceName || "未知设备",
      time: String(alarm.alarmTime || "-").replace('T', ' '),
      level,
      score,
      area: alarm.leakRegion || "-",
      amount,
      frame: alarm.frameNo != null ? String(alarm.frameNo) : "-",
      status
    };
  },

  buildSections(alarms) {
    const pending = [];
    const confirmed = [];
    const rejected = [];

    alarms.forEach((alarm) => {
      const normalized = this.normalizeAlarm(alarm);
      if (normalized.status === "CONFIRMED") {
        confirmed.push(normalized);
      } else if (normalized.status === "REJECTED") {
        rejected.push(normalized);
      } else {
        pending.push(normalized);
      }
    });

    return [
      { key: "pending", title: "待核验", count: pending.length, items: pending },
      { key: "confirmed", title: "已确认有效", count: confirmed.length, items: confirmed },
      { key: "rejected", title: "已标记误报", count: rejected.length, items: rejected }
    ];
  },

  async loadAlarms() {
    try {
      const alarms = await api.get("/api/alarms");
      const sections = this.buildSections(alarms || []);
      const currentDevice = (alarms && alarms.length > 0 && alarms[0].deviceName) || wx.getStorageSync("deviceName") || "未选择设备";

      this.setData({
        currentDevice,
        alarmCount: (alarms || []).length,
        sections,
        message: (alarms || []).length ? "报警数据已刷新" : "当前没有报警记录",
        messageType: (alarms || []).length ? "success" : "error"
      });
    } catch (error) {
      this.setData({
        message: error.message || "报警数据加载失败",
        messageType: "error"
      });
    }
  },

  async reviewAlarm(alarmId, correct, comment) {
    const userId = wx.getStorageSync("userId");
    if (!userId) {
      throw new Error("请先登录后再进行核验");
    }

    await new Promise((resolve, reject) => {
      wx.request({
        url: `${api.BASE_URL}/api/alarms/review?alarmId=${encodeURIComponent(alarmId)}`,
        method: "POST",
        header: {
          "content-type": "application/json"
        },
        data: {
          userId,
          correct,
          comment
        },
        success: (response) => {
          const result = response.data || {};
          if (!result.success) {
            reject(new Error(result.message || "核验失败"));
            return;
          }
          resolve(result.data);
        },
        fail: (error) => reject(new Error(error.errMsg || "网络请求失败"))
      });
    });
  },

  async confirmAlarm(event) {
    const alarmId = event.currentTarget.dataset.id;
    try {
      await this.reviewAlarm(alarmId, true, "确认有效");
      wx.showToast({ title: "已确认有效", icon: "success" });
      await this.loadAlarms();
    } catch (error) {
      wx.showToast({ title: error.message || "核验失败", icon: "none" });
    }
  },

  async markFalseAlarm(event) {
    const alarmId = event.currentTarget.dataset.id;
    try {
      await this.reviewAlarm(alarmId, false, "标记误报");
      wx.showToast({ title: "已标记误报", icon: "none" });
      await this.loadAlarms();
    } catch (error) {
      wx.showToast({ title: error.message || "核验失败", icon: "none" });
    }
  }
});