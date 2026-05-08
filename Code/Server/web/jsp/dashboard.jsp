<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>智检红外：气体泄漏智能检测与预警系统</title>
    <link rel="stylesheet" href="../css/styles.css">
</head>
<body>
<main class="dash-shell">
    <div class="grid-overlay"></div>
    <header class="dash-header panel">
        <div class="dash-brand">
            <h1>智检红外：气体泄漏智能检测与预警系统</h1>
        </div>
        <div class="dash-header-actions">
            <div class="nav-tabs" id="navTabs">
                <button type="button" class="nav-tab nav-tab--active" data-view="monitor">
                    <span class="nav-tab-icon">🎥</span>
                    <span>监控台</span>
                </button>
                <button type="button" class="nav-tab" data-view="alarms">
                    <span class="nav-tab-icon nav-tab-icon--with-dot">
                        <span>🚨</span>
                        <span id="alarmNavDot" class="nav-dot hidden"></span>
                    </span>
                    <span>报警记录</span>
                </button>
                <button type="button" class="nav-tab" data-view="profile">
                    <span class="nav-tab-icon">👤</span>
                    <span>用户中心</span>
                </button>
            </div>
            <button id="logoutButton" type="button" class="btn-ghost">退出登录</button>
        </div>
    </header>

    <section id="monitorView" class="dash-view">
        <section class="dash-grid dash-grid--monitor">
            <section class="panel panel-video">
                <div class="video-panel-head">
                    <div>
                        <h2>实时监控台</h2>
                        <p class="muted">点击设备列表中的选择按钮启动对应设备检测</p>
                    </div>
                </div>
                <div class="video-stage video-stage--canvas video-stage--large">
                    <div class="scan-line"></div>
                    <div class="live-pill">LIVE</div>
                    <canvas id="videoCanvas" class="video-canvas" width="960" height="540"></canvas>
                    <div id="videoEmptyState" class="video-empty-state">请选择设备开始分析视频流</div>
                </div>
                <div class="video-meta-row">
                    <p class="muted">检测结果：<span id="detectionText">等待检测结果</span></p>
                    <p class="muted">当前设备：<span id="currentVideoName">-</span></p>
                </div>
            </section>

            <section class="panel panel-device panel-device--compact">
                <div class="panel-device-head">
                    <h2>设备状态</h2>
                    <p class="muted">在线设备 <span id="onlineCount">0</span> / <span id="totalCount">0</span></p>
                </div>
                <ul id="deviceList" class="device-list"></ul>
            </section>
        </section>

        <section class="panel panel-alert panel-alert--summary">
            <div class="alarm-header">
                <div>
                    <h2>最新报警摘要</h2>
                    <p class="muted">仅显示最近三条报警记录</p>
                </div>
                <div class="alarm-stats">
                    <span class="stat-chip stat-pending">待核验 <span id="pendingCount">0</span></span>
                    <span class="stat-chip stat-confirmed">已确认 <span id="confirmedCount">0</span></span>
                    <span class="stat-chip stat-rejected">误判 <span id="rejectedCount">0</span></span>
                </div>
            </div>
            <div id="alarmSummaryList" class="alert-list"></div>
        </section>
    </section>

    <section id="alarmsView" class="dash-view hidden">
        <section class="panel panel-alert panel-alert--full">
            <div class="alarm-header">
                <div>
                    <h2>报警记录与人工核验</h2>
                    <p class="muted">按最新到最旧排序显示全部报警记录</p>
                </div>
                <div class="alarm-stats">
                    <span class="stat-chip stat-pending">待核验 <span id="pendingCountFull">0</span></span>
                    <span class="stat-chip stat-confirmed">已确认 <span id="confirmedCountFull">0</span></span>
                    <span class="stat-chip stat-rejected">误判 <span id="rejectedCountFull">0</span></span>
                </div>
            </div>
            <div id="alarmList" class="alert-list"></div>
        </section>
    </section>

    <section id="profileView" class="dash-view hidden">
        <section class="panel profile-panel">
            <div class="profile-head">
                <div>
                    <h2>用户中心</h2>
                    <p class="muted">查看并修改当前登录用户的用户名和密码</p>
                </div>
            </div>
            <div class="profile-grid">
                <section class="profile-card">
                    <h3>当前资料</h3>
                    <div class="profile-item">
                        <span class="profile-label">用户名</span>
                        <strong id="profileUsername" class="profile-value">-</strong>
                    </div>
                    <div class="profile-item">
                        <span class="profile-label">密码</span>
                        <strong id="profilePassword" class="profile-value">-</strong>
                    </div>
                </section>
                <section class="profile-card">
                    <h3>修改资料</h3>
                    <form id="profileForm" class="profile-form">
                        <label>
                            用户名
                            <input id="profileUsernameInput" type="text" required>
                        </label>
                        <label>
                            密码
                            <input id="profilePasswordInput" type="text" required>
                        </label>
                        <button type="submit" class="btn-login">保存资料</button>
                    </form>
                </section>
            </div>
        </section>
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
                <section class="config-section">
                    <div class="config-section-head">
                        <h3 class="config-section-title">报警条件</h3>
                        <p class="config-section-desc">配置视频流在什么条件下触发报警，控制连续命中、置信度门槛和重复报警间隔。</p>
                    </div>
                    <label>
                        连续帧数阈值 n
                        <span class="config-field-desc">连续多少帧检测到目标后，才允许触发一次报警。</span>
                        <input id="configConsecutiveFrameThreshold" type="number" min="1" step="1" required>
                    </label>
                    <label>
                        置信度阈值 c
                        <span class="config-field-desc">只有检测框置信度高于该阈值时，才计入连续命中帧。</span>
                        <input id="configConfidenceThreshold" type="number" min="0.01" max="1" step="0.01" required>
                    </label>
                    <label>
                        报警间隔时间 t（秒）
                        <span class="config-field-desc">报警触发后进入静默时间，静默期内即使持续检出也不重复报警。</span>
                        <input id="configAlarmIntervalSeconds" type="number" min="0" step="1" required>
                    </label>
                </section>

                <section class="config-section">
                    <div class="config-section-head">
                        <h3 class="config-section-title">定量检测参数</h3>
                        <p class="config-section-desc">配置排放速率估算所需的像素尺度、风速和浓度映射参数，用于计算报警记录中的排放速率估计值。</p>
                    </div>
                    <label>
                        像素尺寸（米/像素）
                        <span class="config-field-desc">单个像素对应的真实世界长度，用于把检测框尺寸换算到实际空间。</span>
                        <input id="configPixelSizeMeters" type="number" min="0.0001" step="0.0001" required>
                    </label>
                    <label>
                        风速（米/秒）
                        <span class="config-field-desc">用于将羽流浓度积分换算为排放速率的现场风速。</span>
                        <input id="configWindSpeedMetersPerSecond" type="number" min="0.0001" step="0.1" required>
                    </label>
                    <label>
                        风速标准差（米/秒）
                        <span class="config-field-desc">用于估算排放速率不确定度的风速波动范围。</span>
                        <input id="configWindSpeedStdMetersPerSecond" type="number" min="0" step="0.1" required>
                    </label>
                    <label>
                        fetch 长度相对不确定度
                        <span class="config-field-desc">用于描述羽流长度估计误差，参与定量结果的不确定度计算。</span>
                        <input id="configFetchUncertaintyFraction" type="number" min="0" step="0.01" required>
                    </label>
                    <label>
                        浓度比例系数
                        <span class="config-field-desc">用于把图像像素值线性映射为浓度长度值的比例项。</span>
                        <input id="configPpmmScale" type="number" min="0" step="0.01" required>
                    </label>
                    <label>
                        浓度偏移量
                        <span class="config-field-desc">用于把图像像素值线性映射为浓度长度值的偏移项。</span>
                        <input id="configPpmmOffset" type="number" step="0.01" required>
                    </label>
                    <label>
                        定量最低置信度
                        <span class="config-field-desc">只有检测框置信度达到该阈值时，才参与排放速率估算。</span>
                        <input id="configQuantMinConfidence" type="number" min="0.01" max="1" step="0.01" required>
                    </label>
                </section>
                <button id="saveDeviceConfigButton" type="submit" class="btn-login">保存参数</button>
            </form>
        </div>
    </section>

    <section id="alarmFramePreviewModal" class="modal hidden">
        <div class="modal-backdrop"></div>
        <div class="modal-card modal-card--wide panel">
            <div class="modal-head">
                <div>
                    <h2>异常帧大图预览</h2>
                    <p id="alarmFramePreviewMeta" class="muted">-</p>
                </div>
                <button id="closeAlarmFramePreviewButton" type="button" class="btn-ghost btn-sm">关闭</button>
            </div>
            <img id="alarmFramePreviewImage" class="alarm-frame-preview-image" alt="异常帧大图预览">
        </div>
    </section>

    <p id="dashboardMessage" class="hint"></p>
</main>
<script src="../js/dashboard.js"></script>
</body>
</html>
