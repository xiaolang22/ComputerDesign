const app = getApp()

const STATUS_MAP = {
  PENDING: { cls: 'pending', text: '待检验' },
  CONFIRMED: { cls: 'confirmed', text: '已确认' },
  REJECTED: { cls: 'rejected', text: '误判' },
}

Page({
  data: {
    alarms: [],
    loading: true,
  },

  _timer: null,
  _knownIds: new Set(),

  onShow() {
    this._fetchAlarms()
    this._timer = setInterval(() => this._fetchAlarms(), 5000)
  },

  onHide() {
    this._stopPoll()
  },

  onUnload() {
    this._stopPoll()
  },

  _stopPoll() {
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
        const list = (res.data.data || []).map(a => {
          const s = STATUS_MAP[a.status] || { cls: 'pending', text: a.status }
          const emission = a.estimatedEmissionKgPerHour
          const emissionUncertainty = a.emissionUncertaintyKgPerHour
          const frames = Array.isArray(a.frames)
            ? a.frames.map(frame => ({
                ...frame,
                confidenceText: frame.confidence == null ? '--' : `${(frame.confidence * 100).toFixed(1)}%`,
                frameImageSrc: frame.frameImageBase64 ? `data:image/jpeg;base64,${frame.frameImageBase64}` : '',
              }))
            : []
          return {
            ...a,
            frames,
            statusClass: s.cls,
            statusText: s.text,
            confidenceText: a.confidence == null ? '--' : `${(a.confidence * 100).toFixed(1)}%`,
            emissionText: emission == null
              ? '--'
              : `${emission.toFixed(2)}${emissionUncertainty == null ? '' : ` ± ${emissionUncertainty.toFixed(2)}`} kg/h`,
            frameCount: frames.length,
          }
        })
        this._notifyNew(list)
        this.setData({ alarms: list, loading: false })
      },
      fail: () => {
        this.setData({ loading: false })
      },
    })
  },

  _notifyNew(list) {
    const newOnes = list.filter(a => !this._knownIds.has(a.id))
    list.forEach(a => this._knownIds.add(a.id))
    if (newOnes.length === 0 || this.data.loading) return
    const a = newOnes[0]
    wx.vibrateLong()
    wx.showModal({
      title: '新报警',
      content: `设备：${a.deviceName || '--'}\n区域：${a.leakRegion || '--'}\n置信度：${a.confidenceText}\n排放速率：${a.emissionText}`,
      showCancel: false,
      confirmText: '知道了',
    })
  },

  onConfirm(e) {
    const alarmId = e.currentTarget.dataset.id
    this._submitReview(alarmId, true)
  },

  onReject(e) {
    const alarmId = e.currentTarget.dataset.id
    this._submitReview(alarmId, false)
  },

  previewFrame(e) {
    const src = e.currentTarget.dataset.src
    if (!src) return
    wx.previewImage({ urls: [src], current: src })
  },

  _submitReview(alarmId, correct) {
    const userId = app.globalData.userId || 1
    wx.request({
      url: `${app.globalData.BASE_URL}/api/alarms/review?alarmId=${alarmId}`,
      method: 'POST',
      header: { 'Content-Type': 'application/json' },
      data: { userId, correct, comment: correct ? '确认有效报警' : '人工判定误报' },
      success: (res) => {
        if (res.statusCode === 200 && res.data.success) {
          wx.showToast({ title: correct ? '已确认' : '已标记误判', icon: 'success' })
          this._fetchAlarms()
        } else {
          wx.showToast({ title: '操作失败', icon: 'error' })
        }
      },
      fail: () => wx.showToast({ title: '网络错误', icon: 'error' }),
    })
  },
})

