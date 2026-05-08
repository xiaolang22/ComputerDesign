const DEFAULT_BASE_URL = 'http://127.0.0.1:8081/ComputerDesign'

App({
  globalData: {
    BASE_URL: DEFAULT_BASE_URL,
    userId: null,
    username: null,
  },

  onLaunch() {
    const saved = wx.getStorageSync('serverBaseUrl')
    if (saved) {
      this.globalData.BASE_URL = saved
    }
  },
})
