<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>气体泄漏监控台</title>
    <link rel="stylesheet" href="../css/styles.css">
</head>
<body>
<main class="dash-shell">
    <div class="grid-overlay"></div>
    <header class="dash-header panel">
        <div>
            <p class="brand-badge">Command Center</p>
            <h1>气体泄漏监控台</h1>
            <p class="muted">在线设备 <span id="onlineCount">0</span> / <span id="totalCount">0</span></p>
        </div>
        <div class="row">
            <button id="logoutButton" type="button" class="btn-ghost">退出登录</button>
        </div>
    </header>

    <section class="dash-grid">
        <section class="panel panel-video">
            <div class="video-panel-head">
                <div>
                    <h2>实时视频流</h2>
                    <p class="muted">点击设备列表中的选择按钮启动对应设备检测</p>
                </div>
            </div>
            <div class="video-stage video-stage--canvas">
                <div class="scan-line"></div>
                <div class="live-pill">LIVE</div>
                <canvas id="videoCanvas" class="video-canvas" width="960" height="540"></canvas>
                <div id="videoEmptyState" class="video-empty-state">请选择设备开始分析视频流</div>
                <p class="video-url">流地址: <span id="streamUrl">-</span></p>
            </div>
            <div class="video-meta-row">
                <p class="muted">检测结果: <span id="detectionText">等待检测结果</span></p>
                <p class="muted">当前设备: <span id="currentVideoName">-</span></p>
            </div>
        </section>

        <section class="panel panel-device">
            <h2>设备状态</h2>
            <ul id="deviceList" class="device-list"></ul>
        </section>
    </section>

    <section class="panel panel-alert">
        <div class="alarm-header">
            <h2>报警记录与人工核验</h2>
            <div class="alarm-stats">
                <span class="stat-chip stat-pending">待核验 <span id="pendingCount">0</span></span>
                <span class="stat-chip stat-confirmed">已确认 <span id="confirmedCount">0</span></span>
                <span class="stat-chip stat-rejected">误判 <span id="rejectedCount">0</span></span>
            </div>
        </div>
        <div id="alarmList" class="alert-list"></div>
    </section>

    <section id="deviceConfigModal" class="modal hidden">
        <div class="modal-backdrop"></div>
        <div class="modal-card panel">
            <div class="modal-head">
                <div>
                    <h2>设备参数设置</h2>
                    <p id="deviceConfigName" class="muted">-</p>
                </div>
                <button id="closeDeviceConfigButton" type="button" class="btn-ghost btn-sm">关闭</button>
            </div>
            <form id="deviceConfigForm" class="device-config-form">
                <label>
                    连续帧数阈值 n
                    <input id="configConsecutiveFrameThreshold" type="number" min="1" step="1" required>
                </label>
                <label>
                    置信度阈值 c
                    <input id="configConfidenceThreshold" type="number" min="0.01" max="1" step="0.01" required>
                </label>
                <label>
                    报警间隔时间 t（秒）
                    <input id="configAlarmIntervalSeconds" type="number" min="0" step="1" required>
                </label>
                <button id="saveDeviceConfigButton" type="submit" class="btn-login">保存参数</button>
            </form>
        </div>
    </section>

    <p id="dashboardMessage" class="hint"></p>
</main>
<script src="../js/dashboard.js"></script>
</body>
</html>
