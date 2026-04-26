/* ========== 常量 & 状态 ========== */
const statusLabel = {
  PENDING: "待核验",
  CONFIRMED: "已确认",
  REJECTED: "标记误判"
};

const statusClass = {
  PENDING: "badge badge--pending",
  CONFIRMED: "badge badge--confirmed",
  REJECTED: "badge badge--rejected"
};

let detectionData = null;    // 当前视频的检测结果
let detectionFps = 30;       // 视频帧率
let videoWidth = 0;
let videoHeight = 0;
let animFrameId = null;      // requestAnimationFrame ID

/* ========== 工具函数 ========== */
function setDashboardMessage(message, isError) {
  var hint = document.getElementById("dashboardMessage");
  hint.textContent = message || "";
  hint.className = "hint" + (isError ? " hint--error" : "");
}

async function fetchJson(url, options) {
  var response = await fetch(url, options);
  var result = await response.json();
  if (!response.ok || !result.success) {
    throw new Error(result.message || "请求失败");
  }
  return result.data;
}

/* ========== 设备渲染 ========== */
function renderDevices(devices) {
  document.getElementById("onlineCount").textContent = devices.filter(function(item) { return item.status === "online"; }).length;
  document.getElementById("totalCount").textContent = devices.length;
  document.getElementById("deviceList").innerHTML = devices.map(function(item) {
    return '<li><span>' + item.name + '</span><strong class="' + (item.status === "online" ? "ok" : "offline") + '">' + item.status + '</strong></li>';
  }).join("");
}

/* ========== 报警渲染 ========== */
function renderAlarms(alarms) {
  var pending = alarms.filter(function(item) { return item.status === "PENDING"; }).length;
  var confirmed = alarms.filter(function(item) { return item.status === "CONFIRMED"; }).length;
  var rejected = alarms.filter(function(item) { return item.status === "REJECTED"; }).length;

  document.getElementById("pendingCount").textContent = pending;
  document.getElementById("confirmedCount").textContent = confirmed;
  document.getElementById("rejectedCount").textContent = rejected;

  var list = document.getElementById("alarmList");
  if (!alarms.length) {
    list.innerHTML = '<p class="muted" style="margin-top:12px">暂无报警记录</p>';
    return;
  }

  list.innerHTML = alarms.map(function(item) {
    var done = item.status !== "PENDING";
    return [
      '<article class="alert-item' + (done ? " alert-item--done" : "") + '">',
        '<div class="alert-item-top">',
          '<span class="warn-icon">⚠</span>',
          '<span class="alert-id">#' + item.id + '</span>',
          '<span class="' + (statusClass[item.status] || "badge") + '">' + (statusLabel[item.status] || item.status) + '</span>',
        '</div>',
        '<div class="alert-meta">',
          '<span>设备：' + item.deviceName + '</span>',
          '<span>置信度：' + (item.confidence * 100).toFixed(1) + '%</span>',
          '<span>帧号：' + item.frameNo + '</span>',
        '</div>',
        '<p class="muted alert-time">时间：' + item.alarmTime + ' &nbsp;|&nbsp; 区域：' + item.leakRegion + '</p>',
        (done
          ? '<div class="review-result ' + (item.status === "CONFIRMED" ? "review-result--ok" : "review-result--bad") + '">' + (item.status === "CONFIRMED" ? "✓ 已确认为有效报警" : "✗ 已标记为误判") + '</div>'
          : '<div class="row"><button class="btn-login btn-sm" data-action="confirm" data-id="' + item.id + '">✓ 确认有效</button><button class="btn-ghost btn-sm" data-action="reject" data-id="' + item.id + '">✗ 标记误判</button></div>'
        ),
      '</article>'
    ].join("");
  }).join("");
}

/* ========== 视频与检测 ========== */

/** 获取视频列表并填充选择器 */
async function loadVideoList() {
  try {
    var videos = await fetchJson("../api/detect/videos");
    var sel = document.getElementById("videoSelector");
    sel.innerHTML = '<option value="">— 选择视频 —</option>';
    videos.forEach(function(v) {
      var opt = document.createElement("option");
      opt.value = v.name;
      opt.textContent = v.name + (v.status === "COMPLETED" ? " (已检测)" : "");
      if (v.status === "RUNNING") {
        opt.textContent += " (检测中)";
        opt.disabled = true;
      }
      sel.appendChild(opt);
    });
    // 如果有视频且当前未选中，自动选第一个
    if (videos.length > 0 && !sel.value) {
      sel.value = videos[0].name;
      sel.dispatchEvent(new Event("change"));
    }
    return videos;
  } catch (e) {
    setDashboardMessage("加载视频列表失败: " + e.message, true);
    return [];
  }
}

/** 播放选中的视频 */
function playVideo(videoName) {
  var video = document.getElementById("videoPlayer");
  var canvas = document.getElementById("detectionCanvas");
  var ctx = canvas.getContext("2d");

  // 停止旧动画循环
  if (animFrameId) {
    cancelAnimationFrame(animFrameId);
    animFrameId = null;
  }

  if (!videoName) {
    video.removeAttribute("src");
    video.load();
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    document.getElementById("videoResolution").textContent = "—";
    document.getElementById("videoDuration").textContent = "—";
    document.getElementById("detectionText").textContent = "等待检测";
    document.getElementById("livePill").style.display = "none";
    return;
  }

  var streamUrl = "../api/video/stream?file=" + encodeURIComponent(videoName);
  video.src = streamUrl;
  video.load();
  video.play().catch(function() { /* 自动播放可能被浏览器阻止，静默处理 */ });

  document.getElementById("livePill").style.display = "block";
  document.getElementById("detectionText").textContent = "加载视频中...";
}

/** 运行 YOLO 检测 */
async function runDetection() {
  var sel = document.getElementById("videoSelector");
  var videoName = sel.value;
  if (!videoName) {
    setDashboardMessage("请先选择一个视频", true);
    return;
  }

  var btn = document.getElementById("detectButton");
  var statusEl = document.getElementById("videoStatus");

  btn.disabled = true;
  btn.textContent = "检测中...";
  statusEl.textContent = "YOLO 检测进行中，请稍候...";

  try {
    detectionData = await fetchJson("../api/detect?video=" + encodeURIComponent(videoName));
    if (detectionData && detectionData.video_info) {
      detectionFps = detectionData.video_info.fps || 30;
    }
    statusEl.textContent = "检测完成 ✓";
    setDashboardMessage("目标检测完成，共 " + (detectionData.frames ? detectionData.frames.length : 0) + " 帧");
  } catch (e) {
    statusEl.textContent = "检测失败 ✗";
    setDashboardMessage("检测失败: " + e.message, true);
  } finally {
    btn.disabled = false;
    btn.textContent = "运行检测";
  }
}

/** 同步绘制检测框到 Canvas */
function startDetectionOverlay() {
  var video = document.getElementById("videoPlayer");
  var canvas = document.getElementById("detectionCanvas");
  var ctx = canvas.getContext("2d");

  if (animFrameId) {
    cancelAnimationFrame(animFrameId);
  }

  function draw() {
    if (!video.videoWidth || video.paused || video.ended) {
      animFrameId = requestAnimationFrame(draw);
      return;
    }

    // Canvas 尺寸与视频保持一致
    if (canvas.width !== video.videoWidth || canvas.height !== video.videoHeight) {
      canvas.width = video.videoWidth;
      canvas.height = video.videoHeight;
      videoWidth = video.videoWidth;
      videoHeight = video.videoHeight;
      document.getElementById("videoResolution").textContent = videoWidth + "x" + videoHeight;
      document.getElementById("videoDuration").textContent = formatDuration(video.duration);
    }

    ctx.clearRect(0, 0, canvas.width, canvas.height);

    // 计算当前帧
    if (detectionData && detectionData.frames && detectionFps > 0) {
      var frameIndex = Math.floor(video.currentTime * detectionFps);
      if (frameIndex >= 0 && frameIndex < detectionData.frames.length) {
        var frameData = detectionData.frames[frameIndex];
        if (frameData && frameData.detections && frameData.detections.length > 0) {
          drawDetections(ctx, frameData.detections, canvas.width, canvas.height);
          document.getElementById("detectionText").textContent =
            "检测到 " + frameData.detections.length + " 个目标 (帧 " + frameData.frame + ")";
        } else if (frameData) {
          document.getElementById("detectionText").textContent =
            "帧 " + frameData.frame + ": 无检测结果";
        }
      }
    }

    animFrameId = requestAnimationFrame(draw);
  }

  animFrameId = requestAnimationFrame(draw);
}

/** 在 Canvas 上绘制检测框（坐标为原始像素值，与 canvas 尺寸对应） */
function drawDetections(ctx, detections, cw, ch) {
  // 如果 canvas 分辨率与检测分辨率不同，计算缩放比例
  var scaleX = 1;
  var scaleY = 1;
  if (detectionData && detectionData.video_info) {
    var vw = detectionData.video_info.width;
    var vh = detectionData.video_info.height;
    if (vw > 0 && vh > 0) {
      scaleX = cw / vw;
      scaleY = ch / vh;
    }
  }

  detections.forEach(function(d) {
    var x = d.x * scaleX;
    var y = d.y * scaleY;
    var w = d.w * scaleX;
    var h = d.h * scaleY;

    // 检测框
    ctx.strokeStyle = "#5dffcb";
    ctx.lineWidth = 3;
    ctx.strokeRect(x, y, w, h);

    // 发光效果
    ctx.shadowColor = "#5dffcb";
    ctx.shadowBlur = 12;
    ctx.strokeRect(x, y, w, h);
    ctx.shadowBlur = 0;

    // 标签背景
    var label = d.label || "gas_leak";
    var conf = (d.confidence * 100).toFixed(1) + "%";
    var text = label + " " + conf;
    ctx.font = "bold 14px 'Segoe UI', sans-serif";
    var tw = ctx.measureText(text).width;

    ctx.fillStyle = "rgba(0, 200, 160, 0.85)";
    ctx.fillRect(x, y - 24, tw + 12, 22);

    // 标签文字
    ctx.fillStyle = "#fff";
    ctx.fillText(text, x + 6, y - 7);
  });
}

/** 格式化时长 */
function formatDuration(seconds) {
  if (!seconds || !isFinite(seconds)) return "—";
  var m = Math.floor(seconds / 60);
  var s = Math.floor(seconds % 60);
  return m + "分" + (s < 10 ? "0" : "") + s + "秒";
}

/* ========== 数据刷新 ========== */
async function refreshData() {
  var results = await Promise.all([
    fetchJson("../api/devices"),
    fetchJson("../api/alarms")
  ]);
  renderDevices(results[0]);
  renderAlarms(results[1]);
}

/* ========== 模拟报警 ========== */
async function createMockAlarm() {
  try {
    await fetchJson("../api/alarms/mock?userId=1", { method: "POST" });
    setDashboardMessage("已生成一条模拟报警");
    await refreshData();
  } catch (error) {
    setDashboardMessage(error.message || "生成模拟报警失败", true);
  }
}

/* ========== 核验报警 ========== */
async function reviewAlarm(alarmId, correct) {
  try {
    await fetchJson("../api/alarms/review?alarmId=" + alarmId, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        userId: 1,
        correct: correct,
        comment: correct ? "确认有效报警" : "人工判定误报"
      })
    });
    setDashboardMessage(correct ? "✓ 已确认为有效报警" : "✗ 已标记为误判");
    await refreshData();
  } catch (error) {
    setDashboardMessage(error.message || "核验提交失败", true);
  }
}

/* ========== 事件绑定 ========== */
document.addEventListener("DOMContentLoaded", async function() {
  // --- 报警 & 设备 ---
  document.getElementById("mockAlarmButton").addEventListener("click", createMockAlarm);
  document.getElementById("logoutButton").addEventListener("click", function() {
    window.location.href = "../logout";
  });
  document.getElementById("alarmList").addEventListener("click", async function(event) {
    var target = event.target;
    if (!(target instanceof HTMLElement)) return;
    var action = target.dataset.action;
    var alarmId = target.dataset.id;
    if (!action || !alarmId) return;
    await reviewAlarm(Number(alarmId), action === "confirm");
  });

  // --- 视频 & 检测 ---
  var videoSelector = document.getElementById("videoSelector");
  var videoPlayer = document.getElementById("videoPlayer");

  videoSelector.addEventListener("change", function() {
    playVideo(this.value);
    // 切换视频时重置检测数据
    detectionData = null;
    var canvas = document.getElementById("detectionCanvas");
    var ctx = canvas.getContext("2d");
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    document.getElementById("videoStatus").textContent = "";
  });

  document.getElementById("detectButton").addEventListener("click", runDetection);

  // 视频元数据加载完成后初始化画布尺寸
  videoPlayer.addEventListener("loadedmetadata", function() {
    var canvas = document.getElementById("detectionCanvas");
    canvas.width = videoPlayer.videoWidth;
    canvas.height = videoPlayer.videoHeight;
    videoWidth = videoPlayer.videoWidth;
    videoHeight = videoPlayer.videoHeight;
    document.getElementById("videoResolution").textContent = videoWidth + "x" + videoHeight;
    document.getElementById("videoDuration").textContent = formatDuration(videoPlayer.duration);
    document.getElementById("detectionText").textContent = "视频已加载，点击「运行检测」开始 YOLO 检测";
  });

  // 视频播放时启动检测框同步
  videoPlayer.addEventListener("play", function() {
    if (!animFrameId) {
      startDetectionOverlay();
    }
  });

  // 检测数据加载完成后启动绘制
  // (runDetection 会设置 detectionData)

  // --- 初始化 ---
  try {
    await loadVideoList();
    await refreshData();
    setDashboardMessage("系统运行中");
  } catch (error) {
    setDashboardMessage(error.message || "数据加载失败，请检查服务状态", true);
  }
});
