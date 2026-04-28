const api = require("../../utils/api");

Page({
  data: {
    username: "",
    password: "",
    message: "",
    messageType: ""
  },

  setMessage(message, messageType = "") {
    this.setData({ message, messageType });
  },

  onUsernameInput(event) {
    this.setData({ username: event.detail.value });
  },

  onPasswordInput(event) {
    this.setData({ password: event.detail.value });
  },

  async onSubmit() {
    const username = this.data.username.trim();
    const password = this.data.password.trim();

    if (!username || !password) {
      this.setMessage("请输入用户名和密码", "error");
      return;
    }

    wx.showLoading({ title: "登录中", mask: true });

    try {
      const result = await api.post("/login", { username, password });

      const token = result && result.token ? result.token : "";
      const userId = result && result.userId ? result.userId : "";
      wx.setStorageSync("token", token);
      wx.setStorageSync("userId", userId);
      wx.setStorageSync("username", username);
      this.setMessage("登录成功，正在进入设备配对页…", "success");
      setTimeout(() => {
        wx.redirectTo({ url: "/pages/pairing/pairing" });
      }, 500);
    } catch (error) {
      this.setMessage(error.message || "请求失败，请稍后重试", "error");
    } finally {
      wx.hideLoading();
    }
  }
});