from __future__ import annotations

import base64
import json
import os
import time
from collections import deque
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
from PIL import Image, ImageDraw, ImageFont
from quant_engine import QuantFailure, QuantResult, compute_bbox_quant, frame_to_concentration
from ultralytics import YOLO

BASE_DIR = Path(__file__).resolve().parent
MODEL_PATH = BASE_DIR / "best.pt"
FONT_CANDIDATES = [
    BASE_DIR / "msyh.ttc",
    Path("C:/Windows/Fonts/msyh.ttc"),
    Path("C:/Windows/Fonts/msyhbd.ttc"),
    Path("C:/Windows/Fonts/simhei.ttf"),
]
DEFAULT_IMG_SIZE = 640
DEFAULT_CONFIDENCE = 0.25
DEFAULT_CONSECUTIVE_FRAMES = 7
DEFAULT_CONFIDENCE_THRESHOLD = 0.5
DEFAULT_ALARM_INTERVAL_SECONDS = 5
DEFAULT_PIXEL_SIZE_METERS = 1.0
DEFAULT_WIND_SPEED_METERS_PER_SECOND = 3.0
DEFAULT_WIND_SPEED_STD_METERS_PER_SECOND = 0.5
DEFAULT_FETCH_UNCERTAINTY_FRACTION = 0.10
DEFAULT_PPMM_SCALE = 1.0
DEFAULT_PPMM_OFFSET = 0.0
DEFAULT_QUANT_MIN_CONFIDENCE = 0.25
ALARM_API_URL = os.getenv("COMPUTER_DESIGN_ALARM_API", "http://127.0.0.1:8081/ComputerDesign/api/alarms/detected")
PERF_LOG_INTERVAL = 30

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


def load_alarm_overlay_font(size: int) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    for font_path in FONT_CANDIDATES:
        if font_path.exists():
            try:
                return ImageFont.truetype(str(font_path), size)
            except OSError:
                continue
    return ImageFont.load_default()


def draw_alarm_overlay(frame, detection: dict, estimated_emission: float | None):
    rendered = frame.copy()
    bbox = detection["bbox"]
    x = int(round(bbox["x"]))
    y = int(round(bbox["y"]))
    w = int(round(bbox["w"]))
    h = int(round(bbox["h"]))
    x = max(0, min(x, rendered.shape[1] - 1))
    y = max(0, min(y, rendered.shape[0] - 1))
    x2 = max(0, min(x + w, rendered.shape[1] - 1))
    y2 = max(0, min(y + h, rendered.shape[0] - 1))
    cv2.rectangle(rendered, (x, y), (x2, y2), (0, 0, 255), 2)

    rgb_image = cv2.cvtColor(rendered, cv2.COLOR_BGR2RGB)
    pil_image = Image.fromarray(rgb_image)
    draw = ImageDraw.Draw(pil_image)
    font = load_alarm_overlay_font(18)

    label_text = f"目标: {detection['label']}"
    confidence_text = f"置信度: {(detection['confidence'] * 100):.1f}%"
    emission_text = "排放速率: --" if estimated_emission is None else f"排放速率: {estimated_emission:.2f} kg/h"
    lines = [
        (label_text, (255, 255, 255)),
        (confidence_text, (255, 255, 0)),
        (emission_text, (0, 255, 0)),
    ]

    line_gap = 4
    line_heights = []
    line_widths = []
    for text, _ in lines:
        left, top, right, bottom = draw.textbbox((0, 0), text, font=font)
        line_widths.append(right - left)
        line_heights.append(bottom - top)

    total_text_height = sum(line_heights) + line_gap * (len(lines) - 1)
    max_text_width = max(line_widths) if line_widths else 0
    text_x = max(8, min(x, rendered.shape[1] - max_text_width - 8))
    start_y = max(8, y - total_text_height - 8)

    current_y = start_y
    for index, (text, color) in enumerate(lines):
        draw.text((text_x, current_y), text, font=font, fill=color)
        current_y += line_heights[index] + line_gap

    return cv2.cvtColor(np.array(pil_image), cv2.COLOR_RGB2BGR)


def build_alarm_frames(frame_buffer: deque, quant_config: dict) -> list[dict]:
    alarm_frames = []
    for item in frame_buffer:
        detection = item.get("detection")
        if detection is None:
            continue
        conc_2d = frame_to_concentration(item["frame"], quant_config["ppmm_scale"], quant_config["ppmm_offset"])
        quant_result, _ = compute_bbox_quant(
            conc_2d=conc_2d,
            bbox_xywh=detection["bbox"],
            confidence=detection["confidence"],
            pixel_size_meters=quant_config["pixel_size_meters"],
            wind_speed_meters_per_second=quant_config["wind_speed_meters_per_second"],
            wind_speed_std_meters_per_second=quant_config["wind_speed_std_meters_per_second"],
            fetch_uncertainty_fraction=quant_config["fetch_uncertainty_fraction"],
            quant_min_confidence=quant_config["quant_min_confidence"],
        )
        estimated_emission = None if quant_result is None else quant_result.q_kg_hr
        rendered = draw_alarm_overlay(item["frame"], detection, estimated_emission)
        bbox = detection["bbox"]
        alarm_frames.append({
            "frameNo": item.get("frameNo"),
            "leakRegion": f"x:{bbox['x']},y:{bbox['y']},w:{bbox['w']},h:{bbox['h']}",
            "confidence": detection["confidence"],
            "estimatedEmissionKgPerHour": estimated_emission,
            "frameImageBase64": encode_frame(rendered),
        })
    return alarm_frames


def build_payload(result, frame, frame_no: int, video_name: str, device_name: str) -> dict:
    detections = []
    names = result.names if hasattr(result, "names") else {}
    boxes = result.boxes
    best_detection = None
    if boxes is not None:
        for box in boxes:
            coords = box.xyxy[0].tolist()
            x1, y1, x2, y2 = coords
            cls_idx = int(box.cls[0].item()) if box.cls is not None else 0
            label = names.get(cls_idx, str(cls_idx)) if isinstance(names, dict) else str(cls_idx)
            confidence = float(box.conf[0].item()) if box.conf is not None else 0.0
            detection = {
                "label": label,
                "confidence": confidence,
                "bbox": {
                    "x": round(x1, 2),
                    "y": round(y1, 2),
                    "w": round(max(0.0, x2 - x1), 2),
                    "h": round(max(0.0, y2 - y1), 2),
                },
            }
            if best_detection is None or detection["confidence"] > best_detection["confidence"]:
                best_detection = detection

    if best_detection is not None:
        detections.append(best_detection)

    return {
        "frameNo": frame_no,
        "timestamp": datetime.now().isoformat(timespec="seconds"),
        "videoName": video_name,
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


def aggregate_quant_results(quant_results: list[QuantResult]) -> tuple[float | None, float | None, str | None]:
    if not quant_results:
        return None, None, None
    count = len(quant_results)
    avg_q = sum(item.q_kg_hr for item in quant_results) / count
    avg_q_unc = sum(item.q_unc_kg_hr for item in quant_results) / count
    detail = {
        "frames": count,
        "fetchMetersAvg": sum(item.fetch_m for item in quant_results) / count,
        "sigmaCAvg": sum(item.sigma_c for item in quant_results) / count,
        "sigmaWAvg": sum(item.sigma_w for item in quant_results) / count,
        "sigmaFAvg": sum(item.sigma_f for item in quant_results) / count,
        "cQMaskAvg": sum(item.c_q_mask_kg_hr_mpers for item in quant_results) / count,
        "sumCSqrdAvg": sum(item.sum_c_sqrd for item in quant_results) / count,
    }
    return avg_q, avg_q_unc, json.dumps(detail, ensure_ascii=False)


def log_quant_failures(video_name: str, frame_nos: list[int], failures: list[QuantFailure], quant_config: dict) -> None:
    reason_counts = {}
    for failure in failures:
        reason_counts[failure.reason] = reason_counts.get(failure.reason, 0) + 1
    print(
        "[QUANT-EMPTY] "
        f"video={video_name} "
        f"frames={frame_nos} "
        f"reasons={json.dumps(reason_counts, ensure_ascii=False)} "
        f"quantMinConfidence={quant_config['quant_min_confidence']:.4f} "
        f"pixelSizeMeters={quant_config['pixel_size_meters']:.6f} "
        f"windSpeed={quant_config['wind_speed_meters_per_second']:.4f}"
    )
    for index, failure in enumerate(failures, start=1):
        print(f"[QUANT-EMPTY-DETAIL] item={index} reason={failure.reason} detail={failure.detail}")


def compute_alarm_quantification(frame_buffer: deque, quant_config: dict, video_name: str) -> tuple[float | None, float | None, str | None]:
    quant_results = []
    failures = []
    frame_nos = []
    for item in frame_buffer:
        detection = item.get("detection")
        if detection is None:
            failures.append(QuantFailure(reason="missing_detection", detail=f"frameNo={item.get('frameNo')}"))
            continue
        frame_nos.append(item.get("frameNo"))
        conc_2d = frame_to_concentration(item["frame"], quant_config["ppmm_scale"], quant_config["ppmm_offset"])
        quant_result, failure = compute_bbox_quant(
            conc_2d=conc_2d,
            bbox_xywh=detection["bbox"],
            confidence=detection["confidence"],
            pixel_size_meters=quant_config["pixel_size_meters"],
            wind_speed_meters_per_second=quant_config["wind_speed_meters_per_second"],
            wind_speed_std_meters_per_second=quant_config["wind_speed_std_meters_per_second"],
            fetch_uncertainty_fraction=quant_config["fetch_uncertainty_fraction"],
            quant_min_confidence=quant_config["quant_min_confidence"],
        )
        if quant_result is not None:
            quant_results.append(quant_result)
        elif failure is not None:
            failures.append(failure)
    if not quant_results and failures:
        log_quant_failures(video_name, frame_nos, failures, quant_config)
    return aggregate_quant_results(quant_results)


def post_alarm(payload: dict, detection: dict, estimated_emission: float | None,
               emission_uncertainty: float | None, quant_detail: str | None,
               alarm_frames: list[dict]) -> bool:
    bbox = detection["bbox"]
    leak_region = f"x:{bbox['x']},y:{bbox['y']},w:{bbox['w']},h:{bbox['h']}"
    try:
        response = requests.post(
            ALARM_API_URL,
            json={
                "userId": 1,
                "deviceName": payload["deviceName"],
                "frameNo": payload["frameNo"],
                "clipPath": f"uploads/{payload['videoName']}",
                "leakRegion": leak_region,
                "confidence": detection["confidence"],
                "estimatedEmissionKgPerHour": estimated_emission,
                "emissionUncertaintyKgPerHour": emission_uncertainty,
                "quantDetail": quant_detail,
                "frames": alarm_frames,
            },
            timeout=1.5,
        )
        if not response.ok:
            print(f"[ALARM-POST-FAIL] status={response.status_code} body={response.text}")
            return False
        return True
    except requests.RequestException as exc:
        print(f"[ALARM-POST-ERROR] error={exc}")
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


def log_perf_summary(video_name: str, totals: dict, frame_count: int) -> None:
    if frame_count == 0:
        return
    avg = {key: value / frame_count for key, value in totals.items()}
    total = avg["frame_read"] + avg["infer"] + avg["payload"] + avg["alarm"] + avg["yield"] + avg["sleep"]
    fps = 1.0 / total if total > 0 else 0.0
    print(
        "[PERF-SUMMARY] "
        f"video={video_name} "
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
    video_path: Path,
    confidence: float,
    device_name: str,
    consecutive_frames: int,
    confidence_threshold: float,
    alarm_interval_seconds: int,
    quant_config: dict,
) -> Generator[str, None, None]:
    capture = cv2.VideoCapture(str(video_path))
    if not capture.isOpened():
        raise HTTPException(status_code=500, detail="视频文件无法打开")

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
    frame_buffer = deque(maxlen=consecutive_frames)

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
            payload = build_payload(result, frame, frame_no, video_path.name, device_name)
            t_payload_end = time.perf_counter()

            t_alarm_start = time.perf_counter()
            qualified_detection = pick_alarm_detection(payload, confidence_threshold)
            now = time.time()
            alarm_posted = False
            if qualified_detection is None:
                consecutive_hits = 0
                frame_buffer.clear()
            else:
                consecutive_hits += 1
                frame_buffer.append({
                    "frame": frame.copy(),
                    "detection": qualified_detection,
                    "frameNo": frame_no,
                })
                cooldown_ready = now - last_alarm_at >= alarm_interval_seconds
                if consecutive_hits >= consecutive_frames and cooldown_ready:
                    estimated_emission, emission_uncertainty, quant_detail = compute_alarm_quantification(
                        frame_buffer,
                        quant_config,
                        video_path.name,
                    )
                    alarm_frames = build_alarm_frames(frame_buffer, quant_config)
                    alarm_posted = post_alarm(
                        payload,
                        qualified_detection,
                        estimated_emission,
                        emission_uncertainty,
                        quant_detail,
                        alarm_frames,
                    )
                    if alarm_posted:
                        last_alarm_at = now
                    consecutive_hits = 0
                    frame_buffer.clear()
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
        log_perf_summary(video_path.name, totals, frame_no)


@app.get("/health")
def health() -> JSONResponse:
    return JSONResponse({"success": True, "model": MODEL_PATH.name})


@app.get("/detect/snapshot")
def detect_snapshot(
    videoName: str = Query(...),
    uploadsDir: str = Query(...),
    deviceName: str = Query("虚拟视频流"),
    conf: float = Query(DEFAULT_CONFIDENCE),
) -> JSONResponse:
    video_path = resolve_video_path(videoName, uploadsDir)
    capture = cv2.VideoCapture(str(video_path))
    if not capture.isOpened():
        raise HTTPException(status_code=500, detail="视频文件无法打开")
    try:
        success, frame = capture.read()
        if not success:
            raise HTTPException(status_code=500, detail="无法读取视频帧")
        result = model.predict(frame, imgsz=DEFAULT_IMG_SIZE, conf=conf, verbose=False)[0]
        payload = build_payload(result, frame, 1, video_path.name, deviceName)
        return JSONResponse(payload)
    finally:
        capture.release()


@app.get("/detect/stream")
def detect_stream(
    videoName: str = Query(...),
    uploadsDir: str = Query(...),
    deviceName: str = Query("虚拟视频流"),
    conf: float = Query(DEFAULT_CONFIDENCE),
    consecutiveFrames: int = Query(DEFAULT_CONSECUTIVE_FRAMES),
    confidenceThreshold: float = Query(DEFAULT_CONFIDENCE_THRESHOLD),
    alarmIntervalSeconds: int = Query(DEFAULT_ALARM_INTERVAL_SECONDS),
    pixelSizeMeters: float = Query(DEFAULT_PIXEL_SIZE_METERS),
    windSpeedMetersPerSecond: float = Query(DEFAULT_WIND_SPEED_METERS_PER_SECOND),
    windSpeedStdMetersPerSecond: float = Query(DEFAULT_WIND_SPEED_STD_METERS_PER_SECOND),
    fetchUncertaintyFraction: float = Query(DEFAULT_FETCH_UNCERTAINTY_FRACTION),
    ppmmScale: float = Query(DEFAULT_PPMM_SCALE),
    ppmmOffset: float = Query(DEFAULT_PPMM_OFFSET),
    quantMinConfidence: float = Query(DEFAULT_QUANT_MIN_CONFIDENCE),
) -> StreamingResponse:
    video_path = resolve_video_path(videoName, uploadsDir)
    consecutive_frames = max(1, consecutiveFrames)
    threshold = min(max(confidenceThreshold, 0.0), 1.0)
    interval_seconds = max(0, alarmIntervalSeconds)
    quant_config = {
        "pixel_size_meters": max(pixelSizeMeters, 0.0001),
        "wind_speed_meters_per_second": max(windSpeedMetersPerSecond, 0.0001),
        "wind_speed_std_meters_per_second": max(windSpeedStdMetersPerSecond, 0.0),
        "fetch_uncertainty_fraction": max(fetchUncertaintyFraction, 0.0),
        "ppmm_scale": max(ppmmScale, 0.0),
        "ppmm_offset": ppmmOffset,
        "quant_min_confidence": min(max(quantMinConfidence, 0.0), 1.0),
    }
    return StreamingResponse(
        stream_frames(video_path, conf, deviceName, consecutive_frames, threshold, interval_seconds, quant_config),
        media_type="text/event-stream"
    )
