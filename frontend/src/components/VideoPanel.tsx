type Props = {
  streamUrl: string;
  detectionText: string;
};

export default function VideoPanel({ streamUrl, detectionText }: Props) {
  return (
    <section className="panel panel-video">
      <h2>实时视频流</h2>
      <div className="video-stage">
        <div className="scan-line" />
        <div className="live-pill">LIVE</div>
        <div className="target-box" />
        <p className="video-url">流地址: {streamUrl}</p>
      </div>
      <p className="muted">检测结果: {detectionText}</p>
    </section>
  );
}
