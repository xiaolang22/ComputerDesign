<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>智检红外 - 登录</title>
    <link rel="stylesheet" href="../css/styles.css">
</head>
<body>
<main class="auth-shell">
    <div class="bg-orb orb-a"></div>
    <div class="bg-orb orb-b"></div>
    <section id="authCard" class="auth-card">
        <p class="brand-badge">Gas Sentinel</p>
        <h1>智检红外</h1>
        <p id="subtitle" class="muted">计算机设计大赛 · 迭代一 Web 端</p>

        <div class="mode-tabs">
            <button id="loginTab" type="button" class="mode-tab mode-tab--active">登录</button>
            <button id="registerTab" type="button" class="mode-tab">注册</button>
        </div>

        <form id="authForm">
            <label>
                用户名
                <input id="username" placeholder="请输入用户名" autocomplete="username">
            </label>
            <label>
                密码
                <input id="password" type="password" placeholder="请输入密码" autocomplete="current-password">
            </label>
            <label id="confirmRow" class="hidden">
                确认密码
                <input id="confirmPassword" type="password" placeholder="再次输入密码" autocomplete="new-password">
            </label>
            <button id="submitButton" type="submit" class="btn-login">登录</button>
        </form>

        <p id="message" class="hint"></p>

        <p class="switch-tip">
            <span id="switchTipText">还没有账号？</span>
            <button id="switchLink" type="button" class="link-btn">立即注册</button>
        </p>
    </section>
</main>
<script src="../js/login.js"></script>
</body>
</html>
