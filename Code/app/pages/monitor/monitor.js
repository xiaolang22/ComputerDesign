const app = getApp()
const POLL_INTERVAL = 1500

Page({
  data: {
    streaming: false,
    frameData: '',
    deviceName: '--',
    timestamp: '--',
    detectionCount: 0,
    detections: [],
  },

  _timer: null,

  onUnload() {
    this._stopStream()
  },

  onHide() {
    this._stopStream()
  },

  toggleStream() {
    if (this.data.streaming) {
      this._stopStream()
    } else {
      this._startStream()
    }
  },

  _startStream() {
    this.setData({ streaming: true })
    this._fetchSnapshot()
    this._timer = setInterval(() => this._fetchSnapshot(), POLL_INTERVAL)
  },

  _stopStream() {
    if (this._timer) {
      clearInterval(this._timer)
      this._timer = null
    }
    this.setData({ streaming: false })
  },

  _fetchSnapshot() {
    wx.request({
      url: `${app.globalData.BASE_URL}/api/monitor/snapshot`,
      method: 'GET',
      success: (res) => {
        if (res.statusCode !== 200 || !res.data.success) return
        const d = res.data.data
        if (!d) return
        const detections = (d.detections || []).map(det => ({
          label: det.label,
          pct: (det.confidence * 100).toFixed(1),
        }))
        this.setData({
          frameData: `data:image/jpeg;base64,${d.frame}`,
          deviceName: d.deviceName || '--',
          timestamp: d.timestamp || '--',
          detectionCount: detections.length,
          detections,
        })
      },
      fail: () => {}
    })
  },
})
