// app.js
const DEFAULT_BASE_URL = 'http://10.29.102.74:8080/ComputerDesign'

App({
  globalData: {
    BASE_URL: DEFAULT_BASE_URL,
    userId: null,
    username: null,
  },

  onLaunch() {
    // 读取用户保存的服务器地址
    const saved = wx.getStorageSync('serverBaseUrl')
    if (saved) {
      this.globalData.BASE_URL = saved
    }
  },
})
