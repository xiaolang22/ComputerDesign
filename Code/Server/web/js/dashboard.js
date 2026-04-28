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

const detectorState = {
  config: null,
  eventSource: null,
  active: false,
  image: new Image(),
  canvasReady: false
};

function setDashboardMessage(message, isError = false) {
  const hint = document.getElementById("dashboardMessage");
  hint.textContent = message || "";
  hint.className = `hint${isError ? " hint--error" : ""}`;
}

async function fetchJson(url, options) {
  const response = await fetch(url, options);
  const result = await response.json();
  if (!response.ok || !result.success) {
    throw new Error(result.message || "请求失败");
  }
  return result.data;
}

function renderDevices(devices) {
  document.getElementById("onlineCount").textContent = devices.filter((item) => item.status === "online").length;
  document.getElementById("totalCount").textContent = devices.length;
  document.getElementById("deviceList").innerHTML = devices.map((item) => `
    <li>
      <span>${item.name}</span>
      <strong class="${item.status === "online" ? "ok" : "offline"}">${item.status}</strong>
    </li>
  `).join("");
}

function renderVideo(payload) {
  document.getElementById("streamUrl").textContent = payload.streamUrl || "-";
  const firstDet = payload.detections && payload.detections[0];
  document.getElementById("detectionText").textContent = firstDet
    ? `${firstDet.label} (${(firstDet.confidence * 100).toFixed(1)}%)`
    : "等待检测结果";
}

function renderAlarms(alarms) {
  const pending = alarms.filter((item) => item.status === "PENDING").length;
  const confirmed = alarms.filter((item) => item.status === "CONFIRMED").length;
  const rejected = alarms.filter((item) => item.status === "REJECTED").length;

  document.getElementById("pendingCount").textContent = pending;
  document.getElementById("confirmedCount").textContent = confirmed;
  document.getElementById("rejectedCount").textContent = rejected;

  const list = document.getElementById("alarmList");
  if (!alarms.length) {
    list.innerHTML = '<p class="muted" style="margin-top: 12px">暂无报警记录</p>';
    return;
  }

  list.innerHTML = alarms.map((item) => {
    const done = item.status !== "PENDING";
    return `
      <article class="alert-item ${done ? "alert-item--done" : ""}">
        <div class="alert-item-top">
          <span class="warn-icon">⚠</span>
          <span class="alert-id">#${item.id}</span>
          <span class="${statusClass[item.status] || "badge"}">${statusLabel[item.status] || item.status}</span>
        </div>
        <div class="alert-meta">
          <span>设备：${item.deviceName}</span>
          <span>置信度：${(item.confidence * 100).toFixed(1)}%</span>
          <span>帧号：${item.frameNo}</span>
        </div>
        <p class="muted alert-time">时间：${item.alarmTime} &nbsp;|&nbsp; 区域：${item.leakRegion}</p>
        ${done ? `
          <div class="review-result ${item.status === "CONFIRMED" ? "review-result--ok" : "review-result--bad"}">
            ${item.status === "CONFIRMED" ? "✓ 已确认为有效报警" : "✗ 已标记为误判"}
          </div>
        ` : `
          <div class="row">
            <button class="btn-login btn-sm" data-action="confirm" data-id="${item.id}">✓ 确认有效</button>
            <button class="btn-ghost btn-sm" data-action="reject" data-id="${item.id}">✗ 标记误判</button>
          </div>
        `}
      </article>
    `;
  }).join("");
}

function getCanvasContext() {
  const canvas = document.getElementById("videoCanvas");
  return {
    canvas,
    ctx: canvas.getContext("2d")
  };
}

function clearCanvasPlaceholder() {
  const { canvas, ctx } = getCanvasContext();
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  ctx.fillStyle = "#0b1730";
  ctx.fillRect(0, 0, canvas.width, canvas.height);
}

function drawFrame(framePayload) {
  const { canvas, ctx } = getCanvasContext();
  const emptyState = document.getElementById("videoEmptyState");
  emptyState.classList.add("hidden");

  detectorState.image.onload = () => {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.drawImage(detectorState.image, 0, 0, canvas.width, canvas.height);
    drawDetections(ctx, canvas, framePayload);
  };
  detectorState.image.src = `data:image/jpeg;base64,${framePayload.frame}`;
}

function drawDetections(ctx, canvas, framePayload) {
  const sourceWidth = framePayload.imageWidth || canvas.width;
  const sourceHeight = framePayload.imageHeight || canvas.height;
  const scaleX = canvas.width / sourceWidth;
  const scaleY = canvas.height / sourceHeight;
  const detections = framePayload.detections || [];

  ctx.lineWidth = 2;
  ctx.font = "16px 'Segoe UI'";
  detections.forEach((item) => {
    const box = item.bbox || {};
    const x = (box.x || 0) * scaleX;
    const y = (box.y || 0) * scaleY;
    const w = (box.w || 0) * scaleX;
    const h = (box.h || 0) * scaleY;
    const label = `${item.label} ${(item.confidence * 100).toFixed(1)}%`;

    ctx.strokeStyle = "#5dffcb";
    ctx.fillStyle = "rgba(16, 26, 52, 0.78)";
    ctx.strokeRect(x, y, w, h);
    ctx.fillRect(x, Math.max(0, y - 24), Math.max(140, label.length * 8), 22);
    ctx.fillStyle = "#d6fff4";
    ctx.fillText(label, x + 8, Math.max(16, y - 8));
  });

  const firstDet = detections[0];
  document.getElementById("detectionText").textContent = firstDet
    ? `${firstDet.label} (${(firstDet.confidence * 100).toFixed(1)}%)`
    : "当前帧未检测到目标";
}

function stopDetectionMode(resetMessage = true) {
  if (detectorState.eventSource) {
    detectorState.eventSource.close();
    detectorState.eventSource = null;
  }
  detectorState.active = false;
  document.getElementById("detectToggleButton").textContent = "目标检测模式";
  document.getElementById("videoEmptyState").classList.remove("hidden");
  if (resetMessage) {
    setDashboardMessage("已停止目标检测模式");
  }
}

function startDetectionMode() {
  if (!detectorState.config || !detectorState.config.streamUrl) {
    setDashboardMessage("当前没有可用测试视频，请先在 uploads 目录放入视频", true);
    return;
  }
  stopDetectionMode(false);
  clearCanvasPlaceholder();
  detectorState.active = true;
  document.getElementById("detectToggleButton").textContent = "停止检测";
  const eventSource = new EventSource(detectorState.config.streamUrl);
  detectorState.eventSource = eventSource;

  eventSource.onmessage = (event) => {
    const payload = JSON.parse(event.data);
    drawFrame(payload);
    document.getElementById("currentVideoName").textContent = payload.videoName || detectorState.config.selectedVideo || "-";
  };

  eventSource.onerror = () => {
    stopDetectionMode(false);
    setDashboardMessage("检测流已中断，请确认 Python 检测服务已启动", true);
  };

  setDashboardMessage("目标检测模式已开启");
}

function renderDetectionConfig(config) {
  detectorState.config = config;
  const select = document.getElementById("videoSelect");
  select.innerHTML = "";
  config.videos.forEach((videoName) => {
    const option = document.createElement("option");
    option.value = videoName;
    option.textContent = videoName;
    option.selected = videoName === config.selectedVideo;
    select.appendChild(option);
  });

  select.disabled = !config.videos.length;
  document.getElementById("currentVideoName").textContent = config.selectedVideo || "-";
  document.getElementById("streamUrl").textContent = config.streamUrl || "-";
  document.getElementById("videoEmptyState").textContent = config.videos.length
    ? (config.detectorOnline ? "请选择检测模式开始分析视频流" : "检测服务未启动，开启后可显示逐帧推理结果")
    : "uploads 目录中暂无可用视频";
}

async function loadDetectionConfig() {
  const config = await fetchJson("../api/video/detection");
  renderDetectionConfig(config);
}

async function changeSelectedVideo(videoName) {
  const config = await fetchJson("../api/video/detection", {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify({ videoName })
  });
  renderDetectionConfig(config);
  if (detectorState.active) {
    startDetectionMode();
  }
}

async function refreshData() {
  const [devices, alarms, payload] = await Promise.all([
    fetchJson("../api/devices"),
    fetchJson("../api/alarms"),
    fetchJson("../api/video/realtime")
  ]);
  renderDevices(devices);
  renderAlarms(alarms);
  renderVideo(payload);
}

async function createMockAlarm() {
  try {
    await fetchJson("../api/alarms/mock?userId=1", { method: "POST" });
    setDashboardMessage("已生成一条模拟报警");
    await refreshData();
  } catch (error) {
    setDashboardMessage(error.message || "生成模拟报警失败", true);
  }
}

async function reviewAlarm(alarmId, correct) {
  try {
    await fetchJson(`../api/alarms/review?alarmId=${alarmId}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        userId: 1,
        correct,
        comment: correct ? "确认有效报警" : "人工判定误报"
      })
    });
    setDashboardMessage(correct ? "✓ 已确认为有效报警" : "✗ 已标记为误判");
    await refreshData();
  } catch (error) {
    setDashboardMessage(error.message || "核验提交失败", true);
  }
}

document.addEventListener("DOMContentLoaded", async () => {
  clearCanvasPlaceholder();
  document.getElementById("mockAlarmButton").addEventListener("click", createMockAlarm);
  document.getElementById("logoutButton").addEventListener("click", () => {
    stopDetectionMode(false);
    window.location.href = "../logout";
  });
  document.getElementById("detectToggleButton").addEventListener("click", () => {
    if (detectorState.active) {
      stopDetectionMode();
      return;
    }
    startDetectionMode();
  });
  document.getElementById("videoSelect").addEventListener("change", async (event) => {
    await changeSelectedVideo(event.target.value);
  });
  document.getElementById("alarmList").addEventListener("click", async (event) => {
    const target = event.target;
    if (!(target instanceof HTMLElement)) {
      return;
    }
    const action = target.dataset.action;
    const alarmId = target.dataset.id;
    if (!action || !alarmId) {
      return;
    }
    await reviewAlarm(Number(alarmId), action === "confirm");
  });

  try {
    await Promise.all([refreshData(), loadDetectionConfig()]);
    setDashboardMessage("系统运行中");
  } catch (error) {
    setDashboardMessage(error.message || "数据加载失败，请检查服务状态", true);
  }
});
