const app = getApp()

Page({
  data: {
    mode: 'login',
    username: '',
    password: '',
    errMsg: '',
  },

  switchMode(e) {
    this.setData({ mode: e.currentTarget.dataset.mode, errMsg: '' })
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value })
  },

  openSettings() {
    wx.switchTab({ url: '/pages/settings/settings' })
  },

  submit() {
    const { mode, username, password } = this.data
    if (!username.trim() || !password.trim()) {
      this.setData({ errMsg: '用户名和密码不能为空' })
      return
    }
    const url = `${app.globalData.BASE_URL}/api/auth/${mode}`
    wx.request({
      url,
      method: 'POST',
      header: { 'Content-Type': 'application/json' },
      data: { username: username.trim(), password: password.trim() },
      success: (res) => {
        if (res.statusCode === 200 && res.data.success) {
          if (mode === 'login') {
            app.globalData.userId = res.data.data.userId
            app.globalData.username = res.data.data.username
            wx.switchTab({ url: '/pages/alarm/alarm' })
          } else {
            this.setData({ mode: 'login', errMsg: '', password: '' })
            wx.showToast({ title: '注册成功，请登录', icon: 'success' })
          }
        } else {
          this.setData({ errMsg: res.data.message || '操作失败' })
        }
      },
      fail: () => {
        this.setData({ errMsg: '网络错误，请检查服务是否启动' })
      },
    })
  },
})
