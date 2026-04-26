import { FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { login, register } from "../api";

type Mode = "login" | "register";

export default function LoginPage() {
  const navigate = useNavigate();
  const [mode, setMode] = useState<Mode>("login");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [isError, setIsError] = useState(false);

  const switchMode = (next: Mode) => {
    setMode(next);
    setUsername("");
    setPassword("");
    setConfirmPassword("");
    setMessage("");
    setIsError(false);
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!username.trim() || !password.trim()) {
      setIsError(true);
      setMessage("用户名和密码不能为空");
      return;
    }
    if (mode === "register") {
      if (password !== confirmPassword) {
        setIsError(true);
        setMessage("两次输入的密码不一致");
        return;
      }
      setLoading(true);
      try {
        const res = await register(username, password);
        setIsError(false);
        setMessage(res.message + "，请切换到登录页面登录");
      } catch (error: any) {
        setIsError(true);
        setMessage(error?.response?.data?.message ?? "注册失败");
      } finally {
        setLoading(false);
      }
    } else {
      setLoading(true);
      try {
        const res = await login(username, password);
        localStorage.setItem("token", res.data.token);
        setIsError(false);
        setMessage("登录成功，正在进入监控台…");
        navigate("/dashboard");
      } catch (error: any) {
        setIsError(true);
        setMessage(error?.response?.data?.message ?? "登录失败");
      } finally {
        setLoading(false);
      }
    }
  };

  const isRegister = mode === "register";

  return (
    <main className="auth-shell">
      <div className="bg-orb orb-a" />
      <div className="bg-orb orb-b" />
      <section className={`auth-card ${isRegister ? "auth-card--register" : ""}`}>
        <p className="brand-badge">Gas Sentinel</p>
        <h1>智检红外</h1>
        <p className="muted">{isRegister ? "注册后即可使用全部功能" : "计算机设计大赛 · 迭代一 Web 端"}</p>

        {/* 模式切换标签 */}
        <div className="mode-tabs">
          <button
            type="button"
            className={`mode-tab ${!isRegister ? "mode-tab--active" : ""}`}
            onClick={() => switchMode("login")}
          >
            登录
          </button>
          <button
            type="button"
            className={`mode-tab ${isRegister ? "mode-tab--active" : ""}`}
            onClick={() => switchMode("register")}
          >
            注册
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <label>
            用户名
            <input
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="请输入用户名"
              autoComplete="username"
            />
          </label>
          <label>
            密码
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="请输入密码"
              autoComplete={isRegister ? "new-password" : "current-password"}
            />
          </label>
          {isRegister && (
            <label>
              确认密码
              <input
                type="password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                placeholder="再次输入密码"
                autoComplete="new-password"
              />
            </label>
          )}
          <button type="submit" disabled={loading} className={isRegister ? "btn-register" : "btn-login"}>
            {loading ? "请稍候…" : isRegister ? "立即注册" : "登录"}
          </button>
        </form>

        {message && <p className={`hint ${isError ? "hint--error" : ""}`}>{message}</p>}

        <p className="switch-tip">
          {isRegister ? "已有账号？" : "还没有账号？"}
          <button type="button" className="link-btn" onClick={() => switchMode(isRegister ? "login" : "register")}>
            {isRegister ? "去登录" : "立即注册"}
          </button>
        </p>
      </section>
    </main>
  );
}
