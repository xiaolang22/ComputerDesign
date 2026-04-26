import { FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { login, register } from "../api";

export default function LoginPage() {
  const navigate = useNavigate();
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("123456");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("首次使用请先注册，再登录");

  const handleRegister = async () => {
    setLoading(true);
    try {
      const res = await register(username, password);
      setMessage(res.message);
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

  return (
    <main className="auth-shell">
      <div className="bg-orb orb-a" />
      <div className="bg-orb orb-b" />
      <section className="auth-card">
        <p className="brand-badge">Gas Sentinel</p>
        <h1>智检红外</h1>
        <p className="muted">计算机设计大赛 · 迭代一 Web 端</p>
        <form onSubmit={handleLogin}>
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
            <button type="button" disabled={loading} onClick={handleRegister}>
              注册
            </button>
            <button type="submit" disabled={loading}>
              登录
            </button>
          </div>
        </form>
        <p className="hint">{message}</p>
      </section>
    </main>
  );
}
