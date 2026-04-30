const app = getApp()
const STATUS_LABEL = { PENDING: '待核验', CONFIRMED: '已确认', REJECTED: '误判' }
const STATUS_CLASS = { PENDING: 'pending', CONFIRMED: 'confirmed', REJECTED: 'rejected' }
const POLL_INTERVAL = 5000

Page({
  data: {
    alarms: [],
    pendingCount: 0,
    confirmedCount: 0,
    rejectedCount: 0,
  },

  _timer: null,
  _knownIds: null, // 首次加载前为 null，不触发提醒

  onLoad() {
    this._fetchAlarms()
  },

  onShow() {
    this._startPolling()
  },

  onHide() {
    this._stopPolling()
  },

  onUnload() {
    this._stopPolling()
  },

  _startPolling() {
    this._stopPolling()
    this._timer = setInterval(() => this._fetchAlarms(), POLL_INTERVAL)
  },

  _stopPolling() {
    if (this._timer) {
      clearInterval(this._timer)
      this._timer = null
    }
  },

  _fetchAlarms() {
    wx.request({
      url: `${app.globalData.BASE_URL}/api/alarms`,
      method: 'GET',
      success: (res) => {
        if (res.statusCode !== 200 || !res.data.success) return
        const raw = res.data.data || []
        const alarms = raw.map(a => ({
          ...a,
          statusLabel: STATUS_LABEL[a.status] || a.status,
          statusClass: STATUS_CLASS[a.status] || 'pending',
          confidencePct: a.confidence != null ? (a.confidence * 100).toFixed(1) : '--',
        }))

        // 检测新报警
        const currentIds = new Set(alarms.map(a => a.id))
        if (this._knownIds !== null) {
          const newAlarms = alarms.filter(a => !this._knownIds.has(a.id))
          if (newAlarms.length > 0) {
            this._notifyNewAlarms(newAlarms)
          }
        }
        this._knownIds = currentIds

        this.setData({
          alarms,
          pendingCount:   alarms.filter(a => a.status === 'PENDING').length,
          confirmedCount: alarms.filter(a => a.status === 'CONFIRMED').length,
          rejectedCount:  alarms.filter(a => a.status === 'REJECTED').length,
        })
      },
      fail: () => {}
    })
  },

  _notifyNewAlarms(newAlarms) {
    wx.vibrateLong()
    const first = newAlarms[0]
    const extra = newAlarms.length > 1 ? `\n共 ${newAlarms.length} 条新报警` : ''
    wx.showModal({
      title: '⚠️ 新报警',
      content: `设备：${first.deviceName}\n区域：${first.leakRegion || '未知'}\n置信度：${first.confidencePct}%${extra}`,
      confirmText: '知道了',
      showCancel: false,
    })
  },
})
