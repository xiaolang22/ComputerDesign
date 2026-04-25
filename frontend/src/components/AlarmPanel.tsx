import type { AlarmRecord } from "../types";

type Props = {
  alarms: AlarmRecord[];
  onReview: (alarmId: number, correct: boolean) => void;
};

export default function AlarmPanel({ alarms, onReview }: Props) {
  return (
    <section className="panel panel-alert">
      <h2>报警记录与人工核验</h2>
      {alarms.length === 0 ? <p className="muted">暂无报警记录</p> : null}
      <div className="alert-list">
        {alarms.map((item) => (
          <article key={item.id} className="alert-item">
            <p>
              <span className="warn-icon">⚠</span> #{item.id} | 设备: {item.deviceName} | 置信度: {(item.confidence * 100).toFixed(1)}%
            </p>
            <p className="muted">时间: {item.alarmTime} | 区域: {item.leakRegion}</p>
            <div className="row">
              <button onClick={() => onReview(item.id, true)}>确认有效</button>
              <button className="btn-ghost" onClick={() => onReview(item.id, false)}>
                标记误判
              </button>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
