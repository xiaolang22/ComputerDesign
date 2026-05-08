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
  devices: [],
  alarms: [],
  profile: null,
  eventSource: null,
  active: false,
  image: new Image(),
  selectedDeviceId: null,
  editingDeviceId: null,
  alarmPollingTimer: null,
  previewFrameSrc: null,
  currentView: "monitor"
};

function setDashboardMessage(message, isError = false) {
  const hint = document.getElementById("dashboardMessage");
  const shouldShow = detectorState.currentView === "monitor" && !!message;
  hint.textContent = shouldShow ? message : "";
  hint.className = `hint${isError ? " hint--error" : ""}`;
  hint.classList.toggle("hidden", !shouldShow);
}

async function fetchJson(url, options) {
  const response = await fetch(url, options);
  const result = await response.json();
  if (!response.ok || !result.success) {
    throw new Error(result.message || "请求失败");
  }
  return result.data;
}

function switchView(view) {
  detectorState.currentView = view;
  document.querySelectorAll(".dash-view").forEach((section) => {
    section.classList.toggle("hidden", section.id !== `${view}View`);
  });
  document.querySelectorAll(".nav-tab").forEach((button) => {
    button.classList.toggle("nav-tab--active", button.dataset.view === view);
  });
  setDashboardMessage(document.getElementById("dashboardMessage").textContent, document.getElementById("dashboardMessage").classList.contains("hint--error"));
}

function renderDevices(devices) {
  detectorState.devices = devices;
  document.getElementById("onlineCount").textContent = devices.filter((item) => item.status === "online").length;
  document.getElementById("totalCount").textContent = devices.length;
  document.getElementById("deviceList").innerHTML = devices.map((item) => `
    <li class="device-item ${item.id === detectorState.selectedDeviceId ? "device-item--selected" : ""}">
      <div>
        <div class="device-item-title-row">
          <span>${item.name}</span>
          <span class="device-type-pill">${item.type === "VIRTUAL_STREAM" ? "虚拟流" : "实体设备"}</span>
        </div>
        <p class="device-item-meta muted">状态：<strong class="${item.status === "online" ? "ok" : "offline"}">${item.status}</strong></p>
        <p class="device-item-meta muted">参数：n=${item.consecutiveFrameThreshold} / c=${item.confidenceThreshold} / t=${item.alarmIntervalSeconds}s</p>
      </div>
      <div class="device-actions">
        <button type="button" class="btn-login btn-sm" data-action="select-device" data-id="${item.id}" title="选择该设备并启动检测">▶</button>
        <button type="button" class="btn-ghost btn-sm" data-action="config-device" data-id="${item.id}" title="设置该设备参数">⚙</button>
      </div>
    </li>
  `).join("");
}

function renderVideo(payload) {
  const firstDet = payload.detections && payload.detections[0];
  document.getElementById("detectionText").textContent = firstDet
    ? `${firstDet.label} (${(firstDet.confidence * 100).toFixed(1)}%)`
    : "等待检测结果";
}

function buildAlarmFrameCards(frames) {
  if (!Array.isArray(frames) || !frames.length) {
    return '<p class="muted">暂无异常帧可视化</p>';
  }
  return `
    <div class="alarm-frame-strip">
      <div class="alarm-frame-track">
        ${frames.map((frame, index) => {
          const emissionText = frame.estimatedEmissionKgPerHour == null
            ? "--"
            : `${Number(frame.estimatedEmissionKgPerHour).toFixed(2)} kg/h`;
          const imageSrc = frame.frameImageBase64
            ? `data:image/jpeg;base64,${frame.frameImageBase64}`
            : "";
          return `
            <article class="alarm-frame-card">
              <button
                type="button"
                class="alarm-frame-button"
                data-action="preview-alarm-frame"
                data-src="${imageSrc}"
                data-meta="报警 #${index + 1} / 帧号 ${frame.frameNo || '-'}"
              >
                ${imageSrc ? `<img class="alarm-frame-image" src="${imageSrc}" alt="异常帧 ${frame.frameNo || index + 1}">` : '<div class="alarm-frame-image alarm-frame-image--empty">暂无图像</div>'}
              </button>
              <div class="alarm-frame-meta">
                <span>帧号：${frame.frameNo || '-'}</span>
                <span>置信度：${((frame.confidence || 0) * 100).toFixed(1)}%</span>
                <span>单帧排放速率：${emissionText}</span>
              </div>
            </article>
          `;
        }).join("")}
      </div>
    </div>
  `;
}

function buildDetectionSummary(item) {
  const confidenceText = item.confidence == null ? "--" : `${(item.confidence * 100).toFixed(1)}%`;
  return `
    <div class="alarm-info-block">
      <div class="alarm-info-title">气体检测结果</div>
      <div class="alarm-info-body">
        <p>检测区域：${item.leakRegion || "--"}</p>
        <p>置信度：${confidenceText}</p>
        <p>帧号：${item.frameNo || "--"}</p>
      </div>
    </div>
  `;
}

function buildEmissionSummary(item) {
  const emissionValue = item.estimatedEmissionKgPerHour == null
    ? "--"
    : Number(item.estimatedEmissionKgPerHour).toFixed(2);
  const uncertaintyValue = item.emissionUncertaintyKgPerHour == null
    ? ""
    : ` ± ${Number(item.emissionUncertaintyKgPerHour).toFixed(2)}`;
  return `
    <div class="alarm-info-block alarm-info-block--emission">
      <div class="alarm-info-title">排放速率估计</div>
      <div class="alarm-info-body">
        <p>估计值：${emissionValue === "--" ? "--" : `${emissionValue}${uncertaintyValue} kg/h`}</p>
      </div>
    </div>
  `;
}

function buildAlarmCard(item) {
  const done = item.status !== "PENDING";
  return `
    <article class="alert-item ${done ? "alert-item--done" : ""}">
      <div class="alert-card-head">
        <div class="alert-card-title-row">
          <span class="warn-icon">⚠</span>
          <span class="alert-card-title">${item.deviceName}设备发现气体泄漏</span>
        </div>
        <span class="${statusClass[item.status] || "badge"}">${statusLabel[item.status] || item.status}</span>
      </div>
      <p class="muted alert-time">时间：${item.alarmTime || "-"}</p>
      <div class="alarm-info-grid">
        ${buildDetectionSummary(item)}
        ${buildEmissionSummary(item)}
        <div class="alarm-info-block alarm-info-block--frames">
          <div class="alarm-info-title">异常帧可视化</div>
          <div class="alarm-info-body alarm-info-body--frames">
            ${buildAlarmFrameCards(item.frames)}
          </div>
        </div>
      </div>
      ${done ? "" : `
        <div class="row">
          <button class="btn-login btn-sm" data-action="confirm" data-id="${item.id}">✓ 确认有效</button>
          <button class="btn-ghost btn-sm" data-action="reject" data-id="${item.id}">✗ 标记误判</button>
        </div>
      `}
    </article>
  `;
}

function renderAlarmStats(alarms, pendingId, confirmedId, rejectedId) {
  const pending = alarms.filter((item) => item.status === "PENDING").length;
  const confirmed = alarms.filter((item) => item.status === "CONFIRMED").length;
  const rejected = alarms.filter((item) => item.status === "REJECTED").length;
  document.getElementById(pendingId).textContent = pending;
  document.getElementById(confirmedId).textContent = confirmed;
  document.getElementById(rejectedId).textContent = rejected;
  document.getElementById("alarmNavDot").classList.toggle("hidden", pending === 0);
}

function renderAlarmList(targetId, alarms) {
  const list = document.getElementById(targetId);
  if (!alarms.length) {
    list.innerHTML = '<p class="muted" style="margin-top: 12px">暂无报警记录</p>';
    return;
  }
  list.innerHTML = alarms.map(buildAlarmCard).join("");
}

function renderAlarms(alarms) {
  detectorState.alarms = alarms;
  renderAlarmStats(alarms, "pendingCount", "confirmedCount", "rejectedCount");
  renderAlarmStats(alarms, "pendingCountFull", "confirmedCountFull", "rejectedCountFull");
  renderAlarmList("alarmSummaryList", alarms.slice(0, 3));
  renderAlarmList("alarmList", alarms);
}

function renderProfile(profile) {
  detectorState.profile = profile;
  document.getElementById("profileUsername").textContent = profile.username || "-";
  document.getElementById("profilePassword").textContent = profile.password || "-";
  document.getElementById("profileUsernameInput").value = profile.username || "";
  document.getElementById("profilePasswordInput").value = profile.password || "";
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
  document.getElementById("videoEmptyState").classList.add("hidden");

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

    ctx.strokeStyle = "#ff3b30";
    ctx.fillStyle = "#ffb3ad";
    ctx.strokeRect(x, y, w, h);
    ctx.fillText(label, x + 8, Math.max(16, y - 8));
  });

  const firstDet = detections[0];
  document.getElementById("detectionText").textContent = firstDet
    ? `${firstDet.label} (${(firstDet.confidence * 100).toFixed(1)}%)`
    : "当前帧未检测到目标";
}

async function refreshAlarmsOnly() {
  const alarms = await fetchJson("../api/alarms");
  renderAlarms(alarms);
}

function stopAlarmPolling() {
  if (detectorState.alarmPollingTimer) {
    window.clearInterval(detectorState.alarmPollingTimer);
    detectorState.alarmPollingTimer = null;
  }
}

function startAlarmPolling() {
  stopAlarmPolling();
  detectorState.alarmPollingTimer = window.setInterval(async () => {
    try {
      await refreshAlarmsOnly();
    } catch (error) {
      setDashboardMessage(error.message || "报警数据刷新失败", true);
    }
  }, 1000);
}

function stopDetectionMode(resetMessage = false) {
  stopAlarmPolling();
  if (detectorState.eventSource) {
    detectorState.eventSource.close();
    detectorState.eventSource = null;
  }
  detectorState.active = false;
  if (resetMessage) {
    setDashboardMessage("已停止检测");
  }
}

async function selectDevice(deviceId) {
  const config = await fetchJson("../api/video/detection", {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify({ deviceId })
  });
  detectorState.selectedDeviceId = deviceId;
  detectorState.config = config;
  renderDevices(detectorState.devices.map((device) => device.id === deviceId ? { ...device } : device));
  document.getElementById("currentVideoName").textContent = config.selectedDeviceName || "-";
  startDetectionMode();
}

function startDetectionMode() {
  if (!detectorState.config || !detectorState.config.streamUrl) {
    setDashboardMessage("当前设备没有可用视频流", true);
    return;
  }
  stopDetectionMode(false);
  clearCanvasPlaceholder();
  detectorState.active = true;
  const eventSource = new EventSource(detectorState.config.streamUrl);
  detectorState.eventSource = eventSource;

  eventSource.onmessage = (event) => {
    const payload = JSON.parse(event.data);
    drawFrame(payload);
    document.getElementById("currentVideoName").textContent = payload.deviceName || payload.videoName || "-";
  };

  eventSource.onerror = () => {
    stopDetectionMode(false);
    setDashboardMessage("检测流已中断，请确认 Python 检测服务已启动", true);
  };

  startAlarmPolling();
  setDashboardMessage("设备检测已启动");
}

function openDeviceConfig(deviceId) {
  const device = detectorState.devices.find((item) => item.id === deviceId);
  if (!device) {
    return;
  }
  detectorState.editingDeviceId = deviceId;
  document.getElementById("deviceConfigName").textContent = device.name;
  document.getElementById("configConsecutiveFrameThreshold").value = device.consecutiveFrameThreshold;
  document.getElementById("configConfidenceThreshold").value = device.confidenceThreshold;
  document.getElementById("configAlarmIntervalSeconds").value = device.alarmIntervalSeconds;
  document.getElementById("configPixelSizeMeters").value = device.pixelSizeMeters;
  document.getElementById("configWindSpeedMetersPerSecond").value = device.windSpeedMetersPerSecond;
  document.getElementById("configWindSpeedStdMetersPerSecond").value = device.windSpeedStdMetersPerSecond;
  document.getElementById("configFetchUncertaintyFraction").value = device.fetchUncertaintyFraction;
  document.getElementById("configPpmmScale").value = device.ppmmScale;
  document.getElementById("configPpmmOffset").value = device.ppmmOffset;
  document.getElementById("configQuantMinConfidence").value = device.quantMinConfidence;
  document.getElementById("deviceConfigModal").classList.remove("hidden");
}

function openAlarmFramePreview(src, metaText) {
  if (!src) {
    return;
  }
  detectorState.previewFrameSrc = src;
  document.getElementById("alarmFramePreviewImage").src = src;
  document.getElementById("alarmFramePreviewMeta").textContent = metaText || "异常帧预览";
  document.getElementById("alarmFramePreviewModal").classList.remove("hidden");
}

function closeAlarmFramePreview() {
  detectorState.previewFrameSrc = null;
  document.getElementById("alarmFramePreviewImage").src = "";
  document.getElementById("alarmFramePreviewMeta").textContent = "-";
  document.getElementById("alarmFramePreviewModal").classList.add("hidden");
}

function closeDeviceConfig() {
  detectorState.editingDeviceId = null;
  document.getElementById("deviceConfigModal").classList.add("hidden");
}

async function saveDeviceConfig(event) {
  event.preventDefault();
  if (!detectorState.editingDeviceId) {
    return;
  }
  await fetchJson("../api/devices", {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify({
      deviceId: detectorState.editingDeviceId,
      consecutiveFrameThreshold: Number(document.getElementById("configConsecutiveFrameThreshold").value),
      confidenceThreshold: Number(document.getElementById("configConfidenceThreshold").value),
      alarmIntervalSeconds: Number(document.getElementById("configAlarmIntervalSeconds").value),
      pixelSizeMeters: Number(document.getElementById("configPixelSizeMeters").value),
      windSpeedMetersPerSecond: Number(document.getElementById("configWindSpeedMetersPerSecond").value),
      windSpeedStdMetersPerSecond: Number(document.getElementById("configWindSpeedStdMetersPerSecond").value),
      fetchUncertaintyFraction: Number(document.getElementById("configFetchUncertaintyFraction").value),
      ppmmScale: Number(document.getElementById("configPpmmScale").value),
      ppmmOffset: Number(document.getElementById("configPpmmOffset").value),
      quantMinConfidence: Number(document.getElementById("configQuantMinConfidence").value)
    })
  });
  closeDeviceConfig();
  await refreshData();
  setDashboardMessage("设备参数已更新");
}

async function loadDevices() {
  const devices = await fetchJson("../api/devices");
  detectorState.devices = devices;
  renderDevices(devices);
}

async function loadDetectionConfig() {
  const config = await fetchJson("../api/video/detection");
  detectorState.config = config;
  document.getElementById("currentVideoName").textContent = config.selectedDeviceName || "-";
  document.getElementById("videoEmptyState").textContent = config.streamUrl
    ? "请选择设备开始分析视频流"
    : "当前没有可用视频流设备";
}

async function loadProfile() {
  const profile = await fetchJson("../api/user/profile");
  renderProfile(profile);
}

async function refreshData() {
  const [devices, alarms, payload] = await Promise.all([
    fetchJson("../api/devices"),
    fetchJson("../api/alarms"),
    fetchJson("../api/video/realtime")
  ]);
  detectorState.devices = devices;
  renderDevices(devices);
  renderAlarms(alarms);
  renderVideo(payload);
}

async function reviewAlarm(alarmId, correct) {
  try {
    if (!detectorState.profile || !detectorState.profile.userId) {
      throw new Error("当前用户信息未加载");
    }
    await fetchJson(`../api/alarms/review?alarmId=${alarmId}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        userId: detectorState.profile.userId,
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

async function saveProfile(event) {
  event.preventDefault();
  try {
    const profile = await fetchJson("../api/user/profile", {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        username: document.getElementById("profileUsernameInput").value,
        password: document.getElementById("profilePasswordInput").value
      })
    });
    renderProfile(profile);
    setDashboardMessage("用户资料已更新");
  } catch (error) {
    setDashboardMessage(error.message || "用户资料更新失败", true);
  }
}

document.addEventListener("DOMContentLoaded", async () => {
  clearCanvasPlaceholder();
  document.getElementById("logoutButton").addEventListener("click", () => {
    stopDetectionMode(false);
    window.location.href = "../logout";
  });
  document.getElementById("navTabs").addEventListener("click", (event) => {
    const target = event.target.closest("[data-view]");
    if (!(target instanceof HTMLElement)) {
      return;
    }
    switchView(target.dataset.view);
  });
  document.getElementById("deviceList").addEventListener("click", async (event) => {
    const target = event.target;
    if (!(target instanceof HTMLElement)) {
      return;
    }
    const action = target.dataset.action;
    const deviceId = Number(target.dataset.id);
    if (action === "select-device") {
      await selectDevice(deviceId);
      return;
    }
    if (action === "config-device") {
      openDeviceConfig(deviceId);
    }
  });
  ["alarmList", "alarmSummaryList"].forEach((id) => {
    document.getElementById(id).addEventListener("click", async (event) => {
      const target = event.target;
      if (!(target instanceof HTMLElement)) {
        return;
      }
      const previewTarget = target.closest("[data-action='preview-alarm-frame']");
      if (previewTarget instanceof HTMLElement) {
        openAlarmFramePreview(previewTarget.dataset.src, previewTarget.dataset.meta);
        return;
      }
      const action = target.dataset.action;
      const alarmId = target.dataset.id;
      if (!action || !alarmId) {
        return;
      }
      await reviewAlarm(Number(alarmId), action === "confirm");
    });
  });
  document.getElementById("closeDeviceConfigButton").addEventListener("click", closeDeviceConfig);
  document.getElementById("closeAlarmFramePreviewButton").addEventListener("click", closeAlarmFramePreview);
  document.getElementById("deviceConfigForm").addEventListener("submit", saveDeviceConfig);
  document.getElementById("profileForm").addEventListener("submit", saveProfile);

  try {
    await Promise.all([refreshData(), loadDetectionConfig(), loadDevices(), loadProfile()]);
    switchView("monitor");
    setDashboardMessage("系统运行中");
  } catch (error) {
    setDashboardMessage(error.message || "数据加载失败，请检查服务状态", true);
  }
});
