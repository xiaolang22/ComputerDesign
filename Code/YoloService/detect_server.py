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
import requests
from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse, StreamingResponse
from ultralytics import YOLO

BASE_DIR = Path(__file__).resolve().parent
MODEL_PATH = BASE_DIR / "best.pt"
DEFAULT_IMG_SIZE = 640
DEFAULT_CONFIDENCE = 0.25
FRAME_INTERVAL_MS = 120
ALARM_CONFIDENCE = 0.6
ALARM_API_URL = os.getenv("COMPUTER_DESIGN_ALARM_API", "http://127.0.0.1:8080/ComputerDesign/api/alarms/detected")

app = FastAPI(title="ComputerDesign YOLO Detector")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

model = YOLO(str(MODEL_PATH))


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


def encode_frame(frame) -> str:
    ok, encoded = cv2.imencode(".jpg", frame, [int(cv2.IMWRITE_JPEG_QUALITY), 82])
    if not ok:
        raise RuntimeError("视频帧编码失败")
    return base64.b64encode(encoded.tobytes()).decode("utf-8")


def build_payload(result, frame, frame_no: int, video_name: str) -> dict:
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
        "videoName": video_name,
        "imageWidth": int(frame.shape[1]),
        "imageHeight": int(frame.shape[0]),
        "frame": encode_frame(frame),
        "detections": detections,
    }


def post_alarm_if_needed(payload: dict) -> None:
    for detection in payload["detections"]:
        if detection["confidence"] < ALARM_CONFIDENCE:
            continue
        bbox = detection["bbox"]
        leak_region = f"x:{bbox['x']},y:{bbox['y']},w:{bbox['w']},h:{bbox['h']}"
        try:
            requests.post(
                ALARM_API_URL,
                json={
                    "userId": 1,
                    "deviceName": "USB-CAM-01",
                    "frameNo": payload["frameNo"],
                    "clipPath": f"uploads/{payload['videoName']}",
                    "leakRegion": leak_region,
                    "confidence": detection["confidence"],
                },
                timeout=1.5,
            )
        except requests.RequestException:
            return
        return


def stream_frames(video_path: Path, confidence: float) -> Generator[str, None, None]:
    capture = cv2.VideoCapture(str(video_path))
    if not capture.isOpened():
        raise HTTPException(status_code=500, detail="视频文件无法打开")

    try:
        frame_no = 0
        while True:
            success, frame = capture.read()
            if not success:
                break
            frame_no += 1
            result = model.predict(frame, imgsz=DEFAULT_IMG_SIZE, conf=confidence, verbose=False, device=0)[0]
            payload = build_payload(result, frame, frame_no, video_path.name)
            post_alarm_if_needed(payload)
            yield f"data: {json.dumps(payload, ensure_ascii=False)}\n\n"
            time.sleep(FRAME_INTERVAL_MS / 1000)
    finally:
        capture.release()


@app.get("/health")
def health() -> JSONResponse:
    return JSONResponse({"success": True, "model": MODEL_PATH.name})


@app.get("/detect/stream")
def detect_stream(
    videoName: str = Query(...),
    uploadsDir: str = Query(...),
    conf: float = Query(DEFAULT_CONFIDENCE),
) -> StreamingResponse:
    video_path = resolve_video_path(videoName, uploadsDir)
    return StreamingResponse(stream_frames(video_path, conf), media_type="text/event-stream")
