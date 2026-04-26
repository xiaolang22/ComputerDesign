import { FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { login, register } from "../api";

export default function LoginPage() {
  const navigate = useNavigate();
  const [mode, setMode] = useState<"login" | "register">("login");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("请先注册，注册完成后切换到登录模式");

  const handleRegister = async () => {
    setLoading(true);
    try {
      const res = await register(username, password);
      setMessage(res.message);
      setMode("login");
    } catch (error: any) {
      setMessage(error?.response?.data?.message ?? "注册失败");
    } finally {
      setLoading(false);
    }
  };

  const handleLogin = async (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    try {
      const res = await login(username, password);
      localStorage.setItem("token", res.data.token);
      setMessage("登录成功，正在进入监控台");
      navigate("/dashboard");
    } catch (error: any) {
      setMessage(error?.response?.data?.message ?? "登录失败");
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (event: FormEvent) => {
    if (mode === "login") {
      void handleLogin(event);
      return;
    }
    event.preventDefault();
    void handleRegister();
  };

  return (
    <main className={`auth-shell auth-${mode}`}>
      <div className="bg-orb orb-a" />
      <div className="bg-orb orb-b" />
      <section className="auth-card">
        <div className="auth-hero">
          <p className="brand-badge">Gas Sentinel</p>
          <h1>智检红外</h1>
          <p className="muted">计算机设计大赛 · 迭代一 Web 端</p>
        </div>
        <div className="mode-switch">
          <button type="button" className={mode === "login" ? "mode-active" : "mode-inactive"} onClick={() => setMode("login")}>
            登录
          </button>
          <button type="button" className={mode === "register" ? "mode-active" : "mode-inactive"} onClick={() => setMode("register")}>
            注册
          </button>
        </div>
        <form onSubmit={handleSubmit}>
          <label>
            用户名
            <input value={username} onChange={(e) => setUsername(e.target.value)} placeholder="请输入用户名" />
          </label>
          <label>
            密码
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="请输入密码"
            />
          </label>
          <div className="row">
            <button type="submit" disabled={loading}>
              {mode === "register" ? "确认注册" : "登录"}
            </button>
            <button type="button" className="btn-ghost" disabled={loading} onClick={() => setMode(mode === "login" ? "register" : "login")}>
              {mode === "login" ? "去注册" : "返回登录"}
            </button>
          </div>
        </form>
        <div className={`mode-panel mode-${mode}`}>
          <p className="mode-title">{mode === "login" ? "登录模式" : "注册模式"}</p>
          <p className="mode-desc">
            {mode === "login"
              ? "使用已有账号进入监控台。"
              : "填写新账号后点击确认注册，随后可切换回登录模式。"}
          </p>
        </div>
        <p className="hint">{message}</p>
      </section>
    </main>
  );
}
