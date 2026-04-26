import { useEffect, useMemo, useState } from "react";
import { createMockAlarm, getRealtimePayload, listAlarms, listDevices, reviewAlarm } from "../api";
import type { AlarmRecord, Device } from "../types";
import VideoPanel from "../components/VideoPanel";
import AlarmPanel from "../components/AlarmPanel";

export default function DashboardPage() {
  const [devices, setDevices] = useState<Device[]>([]);
  const [alarms, setAlarms] = useState<AlarmRecord[]>([]);
  const [streamUrl, setStreamUrl] = useState("/mock/video/live");
  const [detectionText, setDetectionText] = useState("等待检测结果");
  const [message, setMessage] = useState("系统运行中");

  async function refreshData() {
    try {
      const [devRes, alarmRes, videoRes] = await Promise.all([listDevices(), listAlarms(), getRealtimePayload()]);
      setDevices(devRes.data);
      setAlarms(alarmRes.data);
      const payload = videoRes.data as any;
      setStreamUrl(payload.streamUrl ?? "/mock/video/live");
      const firstDet = payload?.detections?.[0];
      if (firstDet) {
        setDetectionText(`${firstDet.label} (${(firstDet.confidence * 100).toFixed(1)}%)`);
      }
    } catch {
      setMessage("数据加载失败，请检查服务状态");
    }
  }

  useEffect(() => {
    void refreshData();
  }, []);

  const onlineCount = useMemo(() => devices.filter((d) => d.status === "online").length, [devices]);

  const handleReview = async (alarmId: number, correct: boolean): Promise<void> => {
    try {
      await reviewAlarm(alarmId, correct, correct ? "确认有效报警" : "人工判定误报");
      setMessage(correct ? "✓ 已确认为有效报警" : "✗ 已标记为误判");
      await refreshData();
    } catch {
      setMessage("核验提交失败");
    }
  };

  const handleCreateMockAlarm = async () => {
    try {
      await createMockAlarm();
      setMessage("已生成一条模拟报警");
      await refreshData();
    } catch {
      setMessage("生成模拟报警失败");
    }
  };

  const logout = () => {
    localStorage.removeItem("token");
    window.location.hash = "#/login";
  };

  return (
    <main className="dash-shell">
      <div className="grid-overlay" />
      <header className="dash-header panel">
        <div>
          <p className="brand-badge">Command Center</p>
          <h1>气体泄漏监控台</h1>
          <p className="muted">在线设备 {onlineCount} / {devices.length}</p>
        </div>
        <div className="row">
          <button onClick={handleCreateMockAlarm}>生成模拟报警</button>
          <button className="btn-ghost" onClick={logout}>退出登录</button>
        </div>
      </header>

      <section className="dash-grid">
        <VideoPanel streamUrl={streamUrl} detectionText={detectionText} />
        <section className="panel panel-device">
          <h2>设备状态</h2>
          <ul className="device-list">
            {devices.map((d) => (
              <li key={d.id}>
                <span>{d.name}</span>
                <strong className={d.status === "online" ? "ok" : "offline"}>{d.status}</strong>
              </li>
            ))}
          </ul>
        </section>
      </section>

      <AlarmPanel alarms={alarms} onReview={handleReview} />
      <p className="hint">{message}</p>
    </main>
  );
}
