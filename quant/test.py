#!/usr/bin/env python3
"""在测试集图像（如红外）上运行目标检测，并保存带预测框的可视化结果。

直接运行：python visualize_test_detect.py
修改下方「配置」中的路径与参数即可，无需命令行传参。
"""

from __future__ import annotations

import csv
from pathlib import Path
from typing import Any

import cv2
import numpy as np
from ultralytics import YOLO
from ultralytics.data.utils import check_det_dataset

# ---------------------------------------------------------------------------
# 配置：按需修改
# ---------------------------------------------------------------------------
WEIGHTS = "/root/autodl-tmp/.autodl/yolo26/runs/detect/train-9/weights/best.pt"

# 图像来源二选一：
# - 填写 SOURCE：指向测试图片文件夹（或单张图片路径）
# - 或 SOURCE 留空，填写 DATA_YAML，并按 SPLIT 使用 yaml 中的 test/val 路径
SOURCE ="/root/autodl-tmp/IDO-Video/IDO-Video/IDO-Video/images/test"
DATA_YAML = "/root/autodl-tmp/IDO-Video/IDO-Video/IDO-Video/IDO-Video.yaml"
SPLIT = "test"  # 配合 DATA_YAML："test" 或 "val"（无 test 时改成 val）

PROJECT = "runs/detect"
NAME = "test_vis1"
IMGSZ = 640
CONF = 0.25
IOU = 0.7
DEVICE = ""  # 留空为自动；可改为 "0" 或 "cpu"
LINE_WIDTH = 2
MAX_DET = 300
SHOW_WINDOW = False  # True 时弹窗（需本地图形界面）

# ---------------------------------------------------------------------------
# 泄露定量配置（基于检测框的简化 IME 流程）
# ---------------------------------------------------------------------------
ENABLE_QUANT = True
QUANT_CSV_NAME = "quant_results.csv"

# 当输入是无地理信息的普通图像时，需要提供像素尺寸与风速
PIXEL_SIZE_M = 1.0  # 像素对应地面尺寸（米/像素）
WIND_SPEED_MPS = 3.0  # 风速（m/s）
WIND_SPEED_STD_MPS = 0.5  # 风速标准差（m/s）
FETCH_UNC_FRAC = 0.10  # fetch 长度相对不确定度（例如 0.1 = 10%）

# 将像素值映射为浓度长度（ppmm）的线性系数：ppmm = pixel_value * scale + offset
PPMM_SCALE = 1.0
PPMM_OFFSET = 0.0

# 采用检测置信度阈值作为定量是否输出的下限（与推理阈值可不同）
QUANT_MIN_CONF = 0.25

PPMM2KGCH4 = (1.0 / 1e6) * (1000.0) * (1.0 / 22.4) * (0.016042)


def _compute_q_and_uncertainty(
    c_q: float,
    sum_c2: float,
    windspeed_m_s: float,
    windspeed_std_m_s: float,
    fetch_m: float,
    fetch_unc_fraction: float,
) -> tuple[float, float, float, float, float]:
    """复用 emit-sds 的误差传播公式，返回 Q 和各项不确定度。"""
    q_kg_hr = c_q * windspeed_m_s
    c2 = (c_q * fetch_m) ** 2
    fetch_std = fetch_unc_fraction * fetch_m

    sigma2_c = (windspeed_m_s**2) / (fetch_m**2) * sum_c2
    sigma2_f = (windspeed_m_s**2) / (fetch_m**4) * c2 * (fetch_std**2)
    sigma2_w = (1.0 / (fetch_m**2)) * c2 * (windspeed_std_m_s**2)
    sigma2_q = sigma2_c + sigma2_f + sigma2_w

    return (
        float(q_kg_hr),
        float(np.sqrt(max(sigma2_q, 0.0))),
        float(np.sqrt(max(sigma2_c, 0.0))),
        float(np.sqrt(max(sigma2_w, 0.0))),
        float(np.sqrt(max(sigma2_f, 0.0))),
    )


def _load_concentration_like_image(image_path: str) -> np.ndarray:
    """
    读取单张图像并转换为可用于定量的二维数组（近似 ppmm 输入）。
    - 若是单通道：直接使用
    - 若是三通道：转灰度
    """
    arr = cv2.imread(image_path, cv2.IMREAD_UNCHANGED)
    if arr is None:
        raise FileNotFoundError(f"无法读取图像: {image_path}")
    if arr.ndim == 2:
        img2d = arr.astype(np.float32)
    else:
        bgr = arr[:, :, :3]
        img2d = cv2.cvtColor(bgr, cv2.COLOR_BGR2GRAY).astype(np.float32)
    return img2d * PPMM_SCALE + PPMM_OFFSET


def _compute_bbox_quant(
    conc_2d: np.ndarray,
    xyxy: np.ndarray,
    conf: float,
    cls_id: int,
    cls_name: str,
    image_name: str,
    det_idx: int,
) -> dict[str, Any] | None:
    h, w = conc_2d.shape[:2]
    x1, y1, x2, y2 = [int(round(v)) for v in xyxy.tolist()]
    x1 = max(0, min(x1, w - 1))
    x2 = max(0, min(x2, w))
    y1 = max(0, min(y1, h - 1))
    y2 = max(0, min(y2, h))
    if x2 <= x1 or y2 <= y1:
        return None

    patch = conc_2d[y1:y2, x1:x2]
    valid = np.isfinite(patch)
    if not valid.any():
        return None
    plume_ppmm = patch[valid]

    bbox_w_px = max(1, x2 - x1)
    bbox_h_px = max(1, y2 - y1)
    fetch_m = max(bbox_w_px, bbox_h_px) * PIXEL_SIZE_M
    if fetch_m <= 0:
        return None

    # 简化版：检测框内所有像素作为 plume mask
    plume_kg_per_px = plume_ppmm * (PIXEL_SIZE_M**2) * PPMM2KGCH4
    c_q_mask = float(np.sum(plume_kg_per_px) * 3600.0 / fetch_m)

    # 沿用原算法中的 sum_C_sqrd 形式，这里用 10% 相对浓度不确定度近似
    plume_unc_ppmm = np.abs(plume_ppmm) * 0.1
    sum_c2 = float(
        np.sum((plume_unc_ppmm * (PIXEL_SIZE_M**2) * PPMM2KGCH4 * 3600.0) ** 2)
    )

    q, q_unc, sigma_c, sigma_w, sigma_f = _compute_q_and_uncertainty(
        c_q_mask,
        sum_c2,
        WIND_SPEED_MPS,
        WIND_SPEED_STD_MPS,
        fetch_m,
        FETCH_UNC_FRAC,
    )

    return {
        "image": image_name,
        "det_idx": det_idx,
        "class_id": cls_id,
        "class_name": cls_name,
        "conf": float(conf),
        "x1": x1,
        "y1": y1,
        "x2": x2,
        "y2": y2,
        "bbox_w_px": bbox_w_px,
        "bbox_h_px": bbox_h_px,
        "fetch_m": float(fetch_m),
        "C_Q_mask_kg_hr_mpers": c_q_mask,
        "sum_C_sqrd": sum_c2,
        "Q_kg_hr": q,
        "Q_unc_kg_hr": q_unc,
        "sigma_C": sigma_c,
        "sigma_w": sigma_w,
        "sigma_f": sigma_f,
    }


def _run_quantification(results: list[Any], out_dir: Path) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    rows: list[dict[str, Any]] = []
    for res in results:
        image_path = str(res.path)
        image_name = Path(image_path).name
        try:
            conc_2d = _load_concentration_like_image(image_path)
        except Exception as e:
            print(f"[quant] 跳过 {image_name}：{e}")
            continue

        names = res.names if hasattr(res, "names") else {}
        boxes = res.boxes
        if boxes is None or len(boxes) == 0:
            continue

        xyxy = boxes.xyxy.cpu().numpy()
        confs = boxes.conf.cpu().numpy()
        clss = boxes.cls.cpu().numpy().astype(int)

        for i, (box, conf, cls_id) in enumerate(zip(xyxy, confs, clss)):
            if float(conf) < QUANT_MIN_CONF:
                continue
            cls_name = names.get(int(cls_id), str(cls_id)) if isinstance(names, dict) else str(cls_id)
            rec = _compute_bbox_quant(
                conc_2d=conc_2d,
                xyxy=box,
                conf=float(conf),
                cls_id=int(cls_id),
                cls_name=cls_name,
                image_name=image_name,
                det_idx=i,
            )
            if rec is not None:
                rows.append(rec)

    if not rows:
        print("[quant] 未生成定量结果（无检测框或均低于阈值）。")
        return

    csv_path = out_dir / QUANT_CSV_NAME
    fieldnames = list(rows[0].keys())
    with csv_path.open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)

    q_vals = [r["Q_kg_hr"] for r in rows]
    print(
        f"[quant] 完成，共 {len(rows)} 个框，Q范围: "
        f"{min(q_vals):.2f} ~ {max(q_vals):.2f} kg/hr，结果: {csv_path.resolve()}"
    )


def _resolve_split_path(data: dict, split: str) -> str:
    key = split.strip().lower()
    if key not in data or not data[key]:
        raise ValueError(f"数据集 YAML 中未配置或为空: {key}")
    p = data[key]
    if isinstance(p, list):
        if len(p) != 1:
            raise ValueError(
                f"{key} 为多个路径 {p}，请改 SOURCE 指向单一图像目录，或合并为一条路径。"
            )
        p = p[0]
    return str(p)


def resolve_source() -> str:
    if SOURCE and str(SOURCE).strip():
        return str(Path(SOURCE).expanduser().resolve())
    if DATA_YAML and str(DATA_YAML).strip():
        data = check_det_dataset(str(Path(DATA_YAML).expanduser().resolve()), autodownload=False)
        return _resolve_split_path(data, SPLIT)
    raise ValueError("请在配置中设置 SOURCE（测试图目录）或 DATA_YAML（数据集 yaml）。")


def main() -> None:
    source = resolve_source()
    weights = str(Path(WEIGHTS).expanduser().resolve())

    model = YOLO(weights)
    results = model.predict(
        source=source,
        imgsz=IMGSZ,
        conf=CONF,
        iou=IOU,
        device=DEVICE or None,
        max_det=MAX_DET,
        save=True,
        show=SHOW_WINDOW,
        project=PROJECT,
        name=NAME,
        exist_ok=True,
        line_width=LINE_WIDTH,
        verbose=True,
    )

    out_dir = Path(PROJECT) / NAME
    if ENABLE_QUANT:
        _run_quantification(results, out_dir)
    print(f"完成。可视化结果目录: {out_dir.resolve()}")


if __name__ == "__main__":
    main()