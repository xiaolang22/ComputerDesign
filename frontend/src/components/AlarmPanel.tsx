import { useState } from "react";
import type { AlarmRecord } from "../types";

type Props = {
  alarms: AlarmRecord[];
  onReview: (alarmId: number, correct: boolean) => Promise<void>;
};

const STATUS_LABEL: Record<string, string> = {
  PENDING: "待核验",
  CONFIRMED: "已确认",
  REJECTED: "标记误判",
};

const STATUS_CLASS: Record<string, string> = {
  PENDING: "badge badge--pending",
  CONFIRMED: "badge badge--confirmed",
  REJECTED: "badge badge--rejected",
};

export default function AlarmPanel({ alarms, onReview }: Props) {
  const [reviewing, setReviewing] = useState<number | null>(null);
  const [lastReviewed, setLastReviewed] = useState<{ id: number; correct: boolean } | null>(null);

  const pending = alarms.filter((a) => a.status === "PENDING").length;
  const confirmed = alarms.filter((a) => a.status === "CONFIRMED").length;
  const rejected = alarms.filter((a) => a.status === "REJECTED").length;

  const handleReview = async (alarmId: number, correct: boolean) => {
    setReviewing(alarmId);
    try {
      await onReview(alarmId, correct);
      setLastReviewed({ id: alarmId, correct });
    } finally {
      setReviewing(null);
    }
  };

  return (
    <section className="panel panel-alert">
      <div className="alarm-header">
        <h2>报警记录与人工核验</h2>
        <div className="alarm-stats">
          <span className="stat-chip stat-pending">待核验 {pending}</span>
          <span className="stat-chip stat-confirmed">已确认 {confirmed}</span>
          <span className="stat-chip stat-rejected">误判 {rejected}</span>
        </div>
      </div>

      {alarms.length === 0 ? (
        <p className="muted" style={{ marginTop: 12 }}>暂无报警记录</p>
      ) : null}

      <div className="alert-list">
        {alarms.map((item) => {
          const isReviewing = reviewing === item.id;
          const isDone = item.status !== "PENDING";
          const wasJustReviewed = lastReviewed?.id === item.id;

          return (
            <article key={item.id} className={`alert-item ${isDone ? "alert-item--done" : ""}`}>
              <div className="alert-item-top">
                <span className="warn-icon">⚠</span>
                <span className="alert-id">#{item.id}</span>
                <span className={STATUS_CLASS[item.status] ?? "badge"}>
                  {STATUS_LABEL[item.status] ?? item.status}
                </span>
              </div>

              <div className="alert-meta">
                <span>设备：{item.deviceName}</span>
                <span>置信度：{(item.confidence * 100).toFixed(1)}%</span>
                <span>帧号：{item.frameNo}</span>
              </div>
              <p className="muted alert-time">时间：{item.alarmTime} &nbsp;|&nbsp; 区域：{item.leakRegion}</p>

              {isDone ? (
                <div className={`review-result ${item.status === "CONFIRMED" ? "review-result--ok" : "review-result--bad"}`}>
                  {item.status === "CONFIRMED" ? "✓ 已确认为有效报警" : "✗ 已标记为误判"}
                  {wasJustReviewed && <span className="just-now"> · 刚刚提交</span>}
                </div>
              ) : (
                <div className="row">
                  <button
                    disabled={isReviewing}
                    onClick={() => handleReview(item.id, true)}
                    className="btn-login btn-sm"
                  >
                    {isReviewing ? "提交中…" : "✓ 确认有效"}
                  </button>
                  <button
                    disabled={isReviewing}
                    className="btn-ghost btn-sm"
                    onClick={() => handleReview(item.id, false)}
                  >
                    ✗ 标记误判
                  </button>
                </div>
              )}
            </article>
          );
        })}
      </div>
    </section>
  );
}
