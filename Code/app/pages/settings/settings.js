const app = getApp()

Page({
  data: {
    serverUrl: '',
    currentUrl: '',
    username: '',
    statusMsg: '',
    statusType: 'ok',
  },

  onShow() {
    this.setData({
      serverUrl: app.globalData.BASE_URL,
      currentUrl: app.globalData.BASE_URL,
      username: app.globalData.username || '',
    })
  },

  onUrlInput(e) {
    this.setData({ serverUrl: e.detail.value, statusMsg: '' })
  },

  testConnection() {
    const url = this.data.serverUrl.trim()
    if (!url) {
      this.setData({ statusMsg: '请先输入服务器地址', statusType: 'err' })
      return
    }
    this.setData({ statusMsg: '连接中…', statusType: 'ok' })
    wx.request({
      url: `${url}/api/alarms`,
      method: 'GET',
      timeout: 5000,
      success: (res) => {
        if (res.statusCode === 200) {
          this.setData({ statusMsg: '连接成功 ✓', statusType: 'ok' })
        } else {
          this.setData({ statusMsg: `服务器响应异常 (${res.statusCode})`, statusType: 'err' })
        }
      },
      fail: () => {
        this.setData({ statusMsg: '连接失败，请检查地址和网络', statusType: 'err' })
      },
    })
  },

  saveServer() {
    const url = this.data.serverUrl.trim()
    if (!url) {
      this.setData({ statusMsg: '地址不能为空', statusType: 'err' })
      return
    }
    wx.setStorageSync('serverBaseUrl', url)
    app.globalData.BASE_URL = url
    this.setData({ currentUrl: url, statusMsg: '已保存', statusType: 'ok' })
    wx.showToast({ title: '服务器地址已保存', icon: 'success' })
  },

  logout() {
    app.globalData.userId = null
    app.globalData.username = null
    this.setData({ username: '' })
    wx.reLaunch({ url: '/pages/index/index' })
  },
})
