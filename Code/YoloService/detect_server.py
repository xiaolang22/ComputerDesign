from __future__ import annotations

import base64
import json
import os
import time
from datetime import datetime
from pathlib import Path
from typing import Generator
from urllib.parse import unquote

import cv2
import numpy as np
import requests
from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse, StreamingResponse
from ultralytics import YOLO

# CAP_OBSENSOR 是 OpenCV 内置的 Orbbec 后端，无需额外安装 SDK
_ORBBEC_AVAILABLE = hasattr(cv2, "CAP_OBSENSOR")

BASE_DIR = Path(__file__).resolve().parent
MODEL_PATH = BASE_DIR / "best.pt"
DEFAULT_IMG_SIZE = 640
DEFAULT_CONFIDENCE = 0.25
DEFAULT_CONSECUTIVE_FRAMES = 7
DEFAULT_CONFIDENCE_THRESHOLD = 0.5
DEFAULT_ALARM_INTERVAL_SECONDS = 5
ALARM_API_URL = os.getenv("COMPUTER_DESIGN_ALARM_API", "http://127.0.0.1:8080/ComputerDesign/api/alarms/detected")
PERF_LOG_INTERVAL = 30

app = FastAPI(title="ComputerDesign YOLO Detector")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

model = YOLO(str(MODEL_PATH))

# 最新帧缓存，供 /detect/snapshot 直接返回，与 stream 共享同一推理结果
_latest_payload: dict | None = None


class OrbbecIRCapture:
    """用 OpenCV CAP_OBSENSOR 后端读取 Orbbec 红外流，输出 BGR 帧。"""

    def __init__(self):
        # CAP_PROP_OBSENSOR_INTRINSIC_PARAMS 选择 IR 生成器
        self._cap = cv2.VideoCapture(0, cv2.CAP_OBSENSOR)
        self._cap.set(cv2.CAP_PROP_OBSENSOR_INTRINSIC_PARAMS, cv2.CAP_OBSENSOR_IR_GENERATOR)

    def isOpened(self) -> bool:
        return self._cap.isOpened()

    def read(self):
        ok, frame = self._cap.read()
        if not ok or frame is None:
            return False, None
        # IR 帧可能是单通道灰度，统一转 BGR 供 YOLO 推理
        if len(frame.shape) == 2 or frame.shape[2] == 1:
            frame = cv2.cvtColor(frame, cv2.COLOR_GRAY2BGR)
        return True, frame

    def release(self):
        self._cap.release()


def resolve_video_path(video_name: str, uploads_dir: str) -> Path:
    if not video_name:
        raise HTTPException(status_code=400, detail="缺少视频名称")
    safe_name = os.path.basename(unquote(video_name))
    if safe_name != unquote(video_name):
        raise HTTPException(status_code=400, detail="非法视频名称")
    root = Path(unquote(uploads_dir)).resolve()
    video_path = (root / safe_name).resolve()
    if not video_path.exists() or not video_path.is_file():
        raise HTTPException(status_code=404, detail="视频文件不存在")
    if root not in video_path.parents and video_path.parent != root:
        raise HTTPException(status_code=400, detail="非法视频路径")
    return video_path


def open_capture(source_type: str | None, source_value: str | None, uploads_dir: str):
    """根据 sourceType 打开对应的视频捕获源，返回 (capture, capture_name)。"""
    normalized_type = (source_type or "FILE").strip().upper()

    if normalized_type == "IR_CAMERA":
        if not _ORBBEC_AVAILABLE:
            raise HTTPException(status_code=500, detail="pyorbbecsdk 未安装，无法打开红外摄像头")
        capture = OrbbecIRCapture()
        if not capture.isOpened():
            raise HTTPException(status_code=500, detail="Orbbec 红外摄像头无法打开")
        return capture, "orbbec-ir"

    # 文件流（VIRTUAL_STREAM / FILE）
    video_name = source_value or ""
    video_path = resolve_video_path(video_name, uploads_dir)
    capture = cv2.VideoCapture(str(video_path))
    if not capture.isOpened():
        raise HTTPException(status_code=500, detail="视频文件无法打开")
    return capture, video_path.name


def encode_frame(frame) -> str:
    ok, encoded = cv2.imencode(".jpg", frame, [int(cv2.IMWRITE_JPEG_QUALITY), 82])
    if not ok:
        raise RuntimeError("视频帧编码失败")
    return base64.b64encode(encoded.tobytes()).decode("utf-8")


def build_payload(result, frame, frame_no: int, capture_name: str, device_name: str) -> dict:
    detections = []
    names = result.names if hasattr(result, "names") else {}
    boxes = result.boxes
    if boxes is not None:
        for box in boxes:
            coords = box.xyxy[0].tolist()
            x1, y1, x2, y2 = coords
            cls_idx = int(box.cls[0].item()) if box.cls is not None else 0
            label = names.get(cls_idx, str(cls_idx)) if isinstance(names, dict) else str(cls_idx)
            confidence = float(box.conf[0].item()) if box.conf is not None else 0.0
            detections.append({
                "label": label,
                "confidence": confidence,
                "bbox": {
                    "x": round(x1, 2),
                    "y": round(y1, 2),
                    "w": round(max(0.0, x2 - x1), 2),
                    "h": round(max(0.0, y2 - y1), 2),
                },
            })

    return {
        "frameNo": frame_no,
        "timestamp": datetime.now().isoformat(timespec="seconds"),
        "videoName": capture_name,
        "deviceName": device_name,
        "imageWidth": int(frame.shape[1]),
        "imageHeight": int(frame.shape[0]),
        "frame": encode_frame(frame),
        "detections": detections,
    }


def pick_alarm_detection(payload: dict, confidence_threshold: float) -> dict | None:
    qualified = [detection for detection in payload["detections"] if detection["confidence"] >= confidence_threshold]
    if not qualified:
        return None
    return max(qualified, key=lambda detection: detection["confidence"])


def post_alarm(payload: dict, detection: dict, source_type: str) -> bool:
    bbox = detection["bbox"]
    leak_region = f"x:{bbox['x']},y:{bbox['y']},w:{bbox['w']},h:{bbox['h']}"
    # 红外摄像头用 camera/ 前缀，文件流用 uploads/ 前缀
    if source_type.upper() == "IR_CAMERA":
        clip_path = f"camera/{payload['videoName']}"
    else:
        clip_path = f"uploads/{payload['videoName']}"
    try:
        requests.post(
            ALARM_API_URL,
            json={
                "userId": 1,
                "deviceName": payload["deviceName"],
                "frameNo": payload["frameNo"],
                "clipPath": clip_path,
                "leakRegion": leak_region,
                "confidence": detection["confidence"],
            },
            timeout=1.5,
        )
        return True
    except requests.RequestException:
        return False


def format_ms(seconds: float) -> str:
    return f"{seconds * 1000:.1f}ms"


def log_perf(frame_no: int, stats: dict, detections_count: int, alarm_posted: bool, consecutive_hits: int) -> None:
    total = stats["frame_read"] + stats["infer"] + stats["payload"] + stats["alarm"] + stats["yield"] + stats["sleep"]
    fps = 1.0 / total if total > 0 else 0.0
    print(
        "[PERF] "
        f"frame={frame_no} "
        f"read={format_ms(stats['frame_read'])} "
        f"infer={format_ms(stats['infer'])} "
        f"payload={format_ms(stats['payload'])} "
        f"alarm={format_ms(stats['alarm'])} "
        f"yield={format_ms(stats['yield'])} "
        f"total={format_ms(total)} "
        f"fps={fps:.2f} "
        f"detections={detections_count} "
        f"consecutiveHits={consecutive_hits} "
        f"alarmPosted={alarm_posted}"
    )


def log_perf_summary(capture_name: str, totals: dict, frame_count: int) -> None:
    if frame_count == 0:
        return
    avg = {key: value / frame_count for key, value in totals.items()}
    total = avg["frame_read"] + avg["infer"] + avg["payload"] + avg["alarm"] + avg["yield"] + avg["sleep"]
    fps = 1.0 / total if total > 0 else 0.0
    print(
        "[PERF-SUMMARY] "
        f"source={capture_name} "
        f"frames={frame_count} "
        f"avgRead={format_ms(avg['frame_read'])} "
        f"avgInfer={format_ms(avg['infer'])} "
        f"avgPayload={format_ms(avg['payload'])} "
        f"avgAlarm={format_ms(avg['alarm'])} "
        f"avgYield={format_ms(avg['yield'])} "
        f"avgTotal={format_ms(total)} "
        f"avgFps={fps:.2f}"
    )


def stream_frames(
    capture,
    capture_name: str,
    confidence: float,
    device_name: str,
    source_type: str,
    consecutive_frames: int,
    confidence_threshold: float,
    alarm_interval_seconds: int,
) -> Generator[str, None, None]:
    totals = {
        "frame_read": 0.0,
        "infer": 0.0,
        "payload": 0.0,
        "alarm": 0.0,
        "yield": 0.0,
        "sleep": 0.0,
    }
    frame_no = 0
    consecutive_hits = 0
    last_alarm_at = 0.0

    try:
        while True:
            t_read_start = time.perf_counter()
            success, frame = capture.read()
            t_read_end = time.perf_counter()
            if not success:
                break

            frame_no += 1

            t_infer_start = time.perf_counter()
            result = model.predict(frame, imgsz=DEFAULT_IMG_SIZE, conf=confidence, verbose=False, device=0)[0]
            t_infer_end = time.perf_counter()

            t_payload_start = time.perf_counter()
            payload = build_payload(result, frame, frame_no, capture_name, device_name)
            _latest_payload = payload  # 缓存供 snapshot 端点使用
            t_payload_end = time.perf_counter()

            t_alarm_start = time.perf_counter()
            qualified_detection = pick_alarm_detection(payload, confidence_threshold)
            now = time.time()
            alarm_posted = False
            if qualified_detection is None:
                consecutive_hits = 0
            else:
                consecutive_hits += 1
                cooldown_ready = now - last_alarm_at >= alarm_interval_seconds
                if consecutive_hits >= consecutive_frames and cooldown_ready:
                    alarm_posted = post_alarm(payload, qualified_detection, source_type)
                    if alarm_posted:
                        last_alarm_at = now
                    consecutive_hits = 0
            t_alarm_end = time.perf_counter()

            t_yield_start = time.perf_counter()
            event_data = f"data: {json.dumps(payload, ensure_ascii=False)}\n\n"
            t_yield_end = time.perf_counter()

            stats = {
                "frame_read": t_read_end - t_read_start,
                "infer": t_infer_end - t_infer_start,
                "payload": t_payload_end - t_payload_start,
                "alarm": t_alarm_end - t_alarm_start,
                "yield": t_yield_end - t_yield_start,
                "sleep": 0.0,
            }

            for key, value in stats.items():
                totals[key] += value

            if frame_no <= 5 or frame_no % PERF_LOG_INTERVAL == 0:
                log_perf(frame_no, stats, len(payload["detections"]), alarm_posted, consecutive_hits)

            yield event_data
    finally:
        capture.release()
        log_perf_summary(capture_name, totals, frame_no)


@app.get("/health")
def health() -> JSONResponse:
    return JSONResponse({"success": True, "model": MODEL_PATH.name})


@app.get("/detect/snapshot")
def detect_snapshot(
    sourceType: str = Query("FILE"),
    sourceValue: str | None = Query(None),
    uploadsDir: str = Query(""),
    deviceName: str = Query("虚拟视频流"),
    conf: float = Query(DEFAULT_CONFIDENCE),
) -> JSONResponse:
    """返回最新检测帧。stream 运行时直接取缓存（与 web 端同步），否则独立抓帧。"""
    if _latest_payload is not None:
        return JSONResponse(_latest_payload)
    # stream 未运行时独立抓一帧
    capture, capture_name = open_capture(sourceType, sourceValue, uploadsDir)
    try:
        ok, frame = capture.read()
        if not ok or frame is None:
            raise HTTPException(status_code=503, detail="无法读取视频帧")
        result = model.predict(frame, imgsz=DEFAULT_IMG_SIZE, conf=conf, verbose=False, device=0)[0]
        payload = build_payload(result, frame, 1, capture_name, deviceName)
        return JSONResponse(payload)
    finally:
        capture.release()


@app.get("/detect/stream")
def detect_stream(
    sourceType: str = Query("FILE"),
    sourceValue: str | None = Query(None),
    videoName: str | None = Query(None),
    uploadsDir: str = Query(""),
    deviceName: str = Query("虚拟视频流"),
    conf: float = Query(DEFAULT_CONFIDENCE),
    consecutiveFrames: int = Query(DEFAULT_CONSECUTIVE_FRAMES),
    confidenceThreshold: float = Query(DEFAULT_CONFIDENCE_THRESHOLD),
    alarmIntervalSeconds: int = Query(DEFAULT_ALARM_INTERVAL_SECONDS),
) -> StreamingResponse:
    # sourceValue 优先，兼容旧版 videoName 参数
    effective_value = sourceValue if sourceValue is not None else videoName
    capture, capture_name = open_capture(sourceType, effective_value, uploadsDir)
    consecutive_frames = max(1, consecutiveFrames)
    threshold = min(max(confidenceThreshold, 0.0), 1.0)
    interval_seconds = max(0, alarmIntervalSeconds)
    return StreamingResponse(
        stream_frames(capture, capture_name, conf, deviceName, sourceType, consecutive_frames, threshold, interval_seconds),
        media_type="text/event-stream"
    )
