const state = {
  mode: "login"
};

function setMessage(message, isError = false) {
  const hint = document.getElementById("message");
  if (!hint) {
    return;
  }
  hint.textContent = message || "";
  hint.className = `hint${isError ? " hint--error" : ""}`;
}

function setMode(mode) {
  state.mode = mode;
  const card = document.getElementById("authCard");
  const loginTab = document.getElementById("loginTab");
  const registerTab = document.getElementById("registerTab");
  const confirmRow = document.getElementById("confirmRow");
  const submitButton = document.getElementById("submitButton");
  const subtitle = document.getElementById("subtitle");
  const switchTipText = document.getElementById("switchTipText");
  const switchLink = document.getElementById("switchLink");

  const isRegister = mode === "register";
  card.classList.toggle("auth-card--register", isRegister);
  loginTab.classList.toggle("mode-tab--active", !isRegister);
  registerTab.classList.toggle("mode-tab--active", isRegister);
  confirmRow.classList.toggle("hidden", !isRegister);
  submitButton.textContent = isRegister ? "立即注册" : "登录";
  submitButton.className = isRegister ? "btn-register" : "btn-login";
  subtitle.textContent = isRegister ? "注册后即可使用全部功能" : "计算机设计大赛 · 迭代一 Web 端";
  switchTipText.textContent = isRegister ? "已有账号？" : "还没有账号？";
  switchLink.textContent = isRegister ? "去登录" : "立即注册";
  setMessage("");
}

async function submitForm(event) {
  event.preventDefault();
  const username = document.getElementById("username").value.trim();
  const password = document.getElementById("password").value.trim();
  const confirmPassword = document.getElementById("confirmPassword").value.trim();
  const submitButton = document.getElementById("submitButton");

  if (!username || !password) {
    setMessage("用户名和密码不能为空", true);
    return;
  }

  if (state.mode === "register" && password !== confirmPassword) {
    setMessage("两次输入的密码不一致", true);
    return;
  }

  submitButton.disabled = true;
  submitButton.textContent = "请稍候…";

  try {
    const url = state.mode === "register" ? "../register" : "../login";
    const response = await fetch(url, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify({ username, password })
    });
    const result = await response.json();
    if (!response.ok || !result.success) {
      throw new Error(result.message || (state.mode === "register" ? "注册失败" : "登录失败"));
    }

    if (state.mode === "register") {
      setMessage(result.message + "，请切换到登录页面登录");
      document.getElementById("password").value = "";
      document.getElementById("confirmPassword").value = "";
      setMode("login");
    } else {
      setMessage("登录成功，正在进入监控台…");
      window.location.href = "dashboard.jsp";
    }
  } catch (error) {
    setMessage(error.message || "操作失败", true);
  } finally {
    submitButton.disabled = false;
    submitButton.textContent = state.mode === "register" ? "立即注册" : "登录";
  }
}

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("loginTab").addEventListener("click", () => setMode("login"));
  document.getElementById("registerTab").addEventListener("click", () => setMode("register"));
  document.getElementById("switchLink").addEventListener("click", () => setMode(state.mode === "register" ? "login" : "register"));
  document.getElementById("authForm").addEventListener("submit", submitForm);
  setMode("login");
});
