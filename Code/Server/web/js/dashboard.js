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
  document.getElementById("streamUrl").textContent = payload.streamUrl || "/mock/video/live";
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
  document.getElementById("mockAlarmButton").addEventListener("click", createMockAlarm);
  document.getElementById("logoutButton").addEventListener("click", () => {
    window.location.href = "../logout";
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
    await refreshData();
    setDashboardMessage("系统运行中");
  } catch (error) {
    setDashboardMessage(error.message || "数据加载失败，请检查服务状态", true);
  }
});
