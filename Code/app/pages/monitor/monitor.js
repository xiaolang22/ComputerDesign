const app = getApp()
const INFO_POLL_INTERVAL = 1500

Page({
  data: {
    streaming: false,
    streamUrl: '',
    frameData: '',
    deviceName: '--',
    timestamp: '--',
    detections: [],
    useSnapshotMode: false,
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
    wx.request({
      url: `${app.globalData.BASE_URL}/api/monitor/stream`,
      method: 'GET',
      success: (res) => {
        if (res.statusCode !== 200 || !res.data.success || !res.data.data || !res.data.data.streamUrl) {
          this._startSnapshotMode((res.data && res.data.message) || '实时流不可用，已切换为刷新画面')
          return
        }
        const data = res.data.data
        this.setData({
          streaming: true,
          streamUrl: data.streamUrl,
          frameData: '',
          deviceName: data.deviceName || '--',
          timestamp: '--',
          detections: [],
          useSnapshotMode: false,
        })
        this._fetchSnapshotInfo()
        this._timer = setInterval(() => this._fetchSnapshotInfo(), INFO_POLL_INTERVAL)
      },
      fail: () => {
        this._startSnapshotMode('获取实时流失败，已切换为刷新画面')
      },
    })
  },

  _startSnapshotMode(message) {
    this._stopStream()
    this.setData({
      streaming: true,
      streamUrl: '',
      frameData: '',
      timestamp: '--',
      detections: [],
      useSnapshotMode: true,
    })
    wx.showToast({ title: message, icon: 'none' })
    this._fetchSnapshotFrame()
    this._timer = setInterval(() => this._fetchSnapshotFrame(), INFO_POLL_INTERVAL)
  },

  _stopStream() {
    if (this._timer) {
      clearInterval(this._timer)
      this._timer = null
    }
    this.setData({
      streaming: false,
      streamUrl: '',
      frameData: '',
      timestamp: '--',
      detections: [],
      useSnapshotMode: false,
    })
  },

  _fetchSnapshotInfo() {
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
          deviceName: d.deviceName || this.data.deviceName || '--',
          timestamp: d.timestamp || '--',
          detections,
        })
      },
      fail: () => {},
    })
  },

  _fetchSnapshotFrame() {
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
          frameData: d.frame ? `data:image/jpeg;base64,${d.frame}` : '',
          deviceName: d.deviceName || '--',
          timestamp: d.timestamp || '--',
          detections,
        })
      },
      fail: () => {},
    })
  },
})


