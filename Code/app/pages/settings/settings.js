const app = getApp()

Page({
  data: {
    username: '',
    password: '',
    profileLoading: false,
    profileMsg: '',
    profileMsgType: 'ok',
    devices: [],
    selectedDeviceId: null,
    selectedDeviceIndex: 0,
    configForm: {
      consecutiveFrameThreshold: '',
      confidenceThreshold: '',
      alarmIntervalSeconds: '',
      pixelSizeMeters: '',
      windSpeedMetersPerSecond: '',
      windSpeedStdMetersPerSecond: '',
      fetchUncertaintyFraction: '',
      ppmmScale: '',
      ppmmOffset: '',
      quantMinConfidence: '',
    },
  },

  onShow() {
    this.setData({
      username: app.globalData.username || '',
    })
    if (app.globalData.userId) {
      this.loadProfile()
      this.loadDevices()
    }
  },

  onProfileInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [field]: e.detail.value, profileMsg: '' })
  },

  onConfigInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`configForm.${field}`]: e.detail.value })
  },

  loadProfile() {
    this.setData({ profileLoading: true })
    wx.request({
      url: `${app.globalData.BASE_URL}/api/user/profile`,
      method: 'GET',
      success: (res) => {
        if (res.statusCode === 200 && res.data.success) {
          const profile = res.data.data || {}
          app.globalData.userId = profile.userId || profile.id || null
          app.globalData.username = profile.username || ''
          this.setData({
            username: profile.username || '',
            password: profile.password || '',
            profileLoading: false,
          })
        } else {
          this.setData({ profileLoading: false })
        }
      },
      fail: () => this.setData({ profileLoading: false }),
    })
  },

  updateProfile() {
    if (!this.data.username.trim() || !this.data.password.trim()) {
      this.setData({ profileMsg: '用户名和密码不能为空', profileMsgType: 'err' })
      return
    }
    wx.request({
      url: `${app.globalData.BASE_URL}/api/user/profile`,
      method: 'POST',
      header: { 'Content-Type': 'application/json' },
      data: {
        username: this.data.username.trim(),
        password: this.data.password.trim(),
      },
      success: (res) => {
        if (res.statusCode === 200 && res.data.success) {
          const profile = res.data.data || {}
          app.globalData.username = profile.username || ''
          this.setData({
            username: profile.username || '',
            password: profile.password || '',
            profileMsg: '账号信息已更新',
            profileMsgType: 'ok',
          })
          wx.showToast({ title: '修改成功', icon: 'success' })
        } else {
          this.setData({ profileMsg: (res.data && res.data.message) || '更新失败', profileMsgType: 'err' })
        }
      },
      fail: () => this.setData({ profileMsg: '网络错误，请稍后重试', profileMsgType: 'err' }),
    })
  },

  loadDevices() {
    wx.request({
      url: `${app.globalData.BASE_URL}/api/devices`,
      method: 'GET',
      success: (res) => {
        if (res.statusCode !== 200 || !res.data.success) return
        const devices = res.data.data || []
        this.loadSelectedDevice(devices)
      },
    })
  },

  loadSelectedDevice(devices) {
    wx.request({
      url: `${app.globalData.BASE_URL}/api/video/detection`,
      method: 'GET',
      success: (res) => {
        const config = res.statusCode === 200 && res.data.success ? (res.data.data || {}) : {}
        const selectedName = config.selectedDeviceName || ''
        let selectedIndex = devices.findIndex(device => device.name === selectedName)
        if (selectedIndex < 0) {
          selectedIndex = devices.findIndex(device => device.type === 'VIRTUAL_STREAM')
        }
        if (selectedIndex < 0) {
          selectedIndex = devices.length ? 0 : -1
        }
        const selectedDevice = selectedIndex >= 0 ? devices[selectedIndex] : null
        this.setData({
          devices,
          selectedDeviceId: selectedDevice ? selectedDevice.id : null,
          selectedDeviceIndex: selectedIndex >= 0 ? selectedIndex : 0,
        })
        this.fillDeviceConfig(selectedDevice)
      },
      fail: () => {
        const selectedDevice = devices[0] || null
        this.setData({
          devices,
          selectedDeviceId: selectedDevice ? selectedDevice.id : null,
          selectedDeviceIndex: 0,
        })
        this.fillDeviceConfig(selectedDevice)
      },
    })
  },

  fillDeviceConfig(device) {
    if (!device) return
    this.setData({
      configForm: {
        consecutiveFrameThreshold: device.consecutiveFrameThreshold,
        confidenceThreshold: device.confidenceThreshold,
        alarmIntervalSeconds: device.alarmIntervalSeconds,
        pixelSizeMeters: device.pixelSizeMeters,
        windSpeedMetersPerSecond: device.windSpeedMetersPerSecond,
        windSpeedStdMetersPerSecond: device.windSpeedStdMetersPerSecond,
        fetchUncertaintyFraction: device.fetchUncertaintyFraction,
        ppmmScale: device.ppmmScale,
        ppmmOffset: device.ppmmOffset,
        quantMinConfidence: device.quantMinConfidence,
      },
    })
  },

  saveDeviceConfig() {
    if (!this.data.selectedDeviceId) {
      wx.showToast({ title: '当前没有可配置设备', icon: 'none' })
      return
    }
    const f = this.data.configForm
    wx.request({
      url: `${app.globalData.BASE_URL}/api/devices`,
      method: 'POST',
      header: { 'Content-Type': 'application/json' },
      data: {
        deviceId: this.data.selectedDeviceId,
        consecutiveFrameThreshold: Number(f.consecutiveFrameThreshold),
        confidenceThreshold: Number(f.confidenceThreshold),
        alarmIntervalSeconds: Number(f.alarmIntervalSeconds),
        pixelSizeMeters: Number(f.pixelSizeMeters),
        windSpeedMetersPerSecond: Number(f.windSpeedMetersPerSecond),
        windSpeedStdMetersPerSecond: Number(f.windSpeedStdMetersPerSecond),
        fetchUncertaintyFraction: Number(f.fetchUncertaintyFraction),
        ppmmScale: Number(f.ppmmScale),
        ppmmOffset: Number(f.ppmmOffset),
        quantMinConfidence: Number(f.quantMinConfidence),
      },
      success: (res) => {
        if (res.statusCode === 200 && res.data.success) {
          wx.showToast({ title: '设备参数已保存', icon: 'success' })
          this.loadDevices()
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '保存失败', icon: 'none' })
        }
      },
      fail: () => wx.showToast({ title: '网络错误', icon: 'none' }),
    })
  },

  logout() {
    app.globalData.userId = null
    app.globalData.username = null
    this.setData({ username: '', password: '', devices: [] })
    wx.reLaunch({ url: '/pages/index/index' })
  },

  switchAccount() {
    this.logout()
  },
})

