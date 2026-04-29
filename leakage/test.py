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
SOURCE ="/root/autodl-tmp/IDO-Video/IDO-Video/IDO-Video/images/test"   # 例: r"D:\datasets\ir\test\images"
DATA_YAML = "/root/autodl-tmp/IDO-Video/IDO-Video/IDO-Video/IDO-Video.yaml"  # 例: r"D:\datasets\IDO-Video.yaml"
SPLIT = "test"  # 配合 DATA_YAML："test" 或 "val"（无 test 时改成 val）

PROJECT = "runs/detect"
NAME = "test_vis3"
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
ENABLE_GPM_GA = True
SKIP_QUANT_CLASS_NAMES = {"no detection", "no_detection", "background"}
GPM_GA_POP_SIZE = 200
GPM_GA_GENERATIONS = 20
GPM_GA_MUTATION_RATE = 0.15
GPM_GA_CROSSOVER_RATE = 0.7
GPM_STACK_HEIGHT_M = 0.0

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


def _gaussian_plume_2d(
    x: np.ndarray,
    y: np.ndarray,
    x0: float,
    y0: float,
    sigma_y: float,
    sigma_z: float,
    q: float,
    wind_speed: float,
) -> np.ndarray:
    """2D化简版高斯羽流，输入局部平面坐标，返回浓度估计。"""
    eps = 1e-6
    sigma_y = max(float(sigma_y), eps)
    sigma_z = max(float(sigma_z), eps)
    wind_speed = max(float(wind_speed), eps)
    q = max(float(q), eps)
    dz = GPM_STACK_HEIGHT_M
    y_term = np.exp(-0.5 * ((y - y0) ** 2) / (sigma_y**2))
    z_term = np.exp(-0.5 * (dz**2) / (sigma_z**2))
    c = q / (2.0 * np.pi * wind_speed * sigma_y * sigma_z) * y_term * z_term
    return np.maximum(c, 0.0)


def _gpm_cost(params: np.ndarray, x: np.ndarray, y: np.ndarray, co2: np.ndarray, wind_speed: float) -> float:
    x0, y0, sigma_y, sigma_z, q = params
    pred = _gaussian_plume_2d(x, y, x0, y0, sigma_y, sigma_z, q, wind_speed)
    return float(np.mean((co2 - pred) ** 2))


def _mutate(ind: np.ndarray, bounds: list[tuple[float, float]], mutation_rate: float) -> np.ndarray:
    out = ind.copy()
    for i, (lo, hi) in enumerate(bounds):
        if np.random.rand() < mutation_rate:
            span = hi - lo
            out[i] += np.random.uniform(-0.15 * span, 0.15 * span)
            out[i] = np.clip(out[i], lo, hi)
    return out


def _crossover(a: np.ndarray, b: np.ndarray, crossover_rate: float) -> np.ndarray:
    if np.random.rand() >= crossover_rate:
        return a.copy()
    mask = np.random.rand(a.shape[0]) < 0.5
    child = a.copy()
    child[mask] = b[mask]
    return child


def _estimate_source_gpm_ga(
    x: np.ndarray,
    y: np.ndarray,
    co2: np.ndarray,
    wind_speed: float,
) -> dict[str, float]:
    """用 GA + L-BFGS-B 估计 GPM 源点参数。"""
    if x.size < 10:
        return {}
    x_min, x_max = float(np.min(x)), float(np.max(x))
    y_min, y_max = float(np.min(y)), float(np.max(y))
    co2_max = float(np.max(co2))
    bounds = [
        (x_min, x_max),
        (y_min, y_max),
        (0.1, max(0.2, (y_max - y_min) * 0.8)),
        (0.1, max(0.2, (y_max - y_min) * 0.8)),
        (1e-6, max(1e-3, co2_max * 1000.0)),
    ]

    pop = np.array(
        [[np.random.uniform(lo, hi) for lo, hi in bounds] for _ in range(GPM_GA_POP_SIZE)],
        dtype=np.float64,
    )
    best = pop[0]
    best_fit = float("inf")
    for _ in range(GPM_GA_GENERATIONS):
        fitness = np.array([_gpm_cost(ind, x, y, co2, wind_speed) for ind in pop], dtype=np.float64)
        order = np.argsort(fitness)
        pop = pop[order]
        fitness = fitness[order]
        if fitness[0] < best_fit:
            best_fit = float(fitness[0])
            best = pop[0].copy()
        elite_n = max(2, GPM_GA_POP_SIZE // 10)
        elites = pop[:elite_n]
        new_pop = [elites[i % elite_n].copy() for i in range(elite_n)]
        while len(new_pop) < GPM_GA_POP_SIZE:
            p1 = elites[np.random.randint(0, elite_n)]
            p2 = elites[np.random.randint(0, elite_n)]
            child = _crossover(p1, p2, GPM_GA_CROSSOVER_RATE)
            child = _mutate(child, bounds, GPM_GA_MUTATION_RATE)
            new_pop.append(child)
        pop = np.array(new_pop, dtype=np.float64)

    x0, y0, sigma_y, sigma_z, q = [float(v) for v in best]
    return {
        "gpm_source_x_m": x0,
        "gpm_source_y_m": y0,
        "gpm_sigma_y_m": sigma_y,
        "gpm_sigma_z_m": sigma_z,
        "gpm_q_param": q,
        "gpm_fit_mse": best_fit,
    }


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
    yy, xx = np.where(valid)
    sample_x_m = (x1 + xx.astype(np.float32)) * PIXEL_SIZE_M
    sample_y_m = (y1 + yy.astype(np.float32)) * PIXEL_SIZE_M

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
    gpm_res: dict[str, float] = {}
    if ENABLE_GPM_GA:
        gpm_res = _estimate_source_gpm_ga(
            x=sample_x_m.astype(np.float64),
            y=sample_y_m.astype(np.float64),
            co2=plume_ppmm.astype(np.float64),
            wind_speed=float(WIND_SPEED_MPS),
        )
        if "gpm_source_x_m" in gpm_res and "gpm_source_y_m" in gpm_res:
            # 归一化到整图坐标系 [0, 1]
            gpm_res["gpm_source_x_norm"] = float(np.clip(gpm_res["gpm_source_x_m"] / max(w * PIXEL_SIZE_M, 1e-6), 0.0, 1.0))
            gpm_res["gpm_source_y_norm"] = float(np.clip(gpm_res["gpm_source_y_m"] / max(h * PIXEL_SIZE_M, 1e-6), 0.0, 1.0))

    record = {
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
    record.update(gpm_res)
    return record


def _save_result_with_source_points(res: Any, out_dir: Path, points_norm: list[tuple[float, float]]) -> None:
    """保存带检测框与 GPM 源点的可视化图。"""
    out_dir.mkdir(parents=True, exist_ok=True)
    image_name = Path(str(res.path)).name
    img = res.plot(line_width=LINE_WIDTH)
    if img is None:
        return
    h, w = img.shape[:2]
    for i, (xn, yn) in enumerate(points_norm):
        x = int(round(float(np.clip(xn, 0.0, 1.0)) * (w - 1)))
        y = int(round(float(np.clip(yn, 0.0, 1.0)) * (h - 1)))
        cv2.circle(img, (x, y), 4, (0, 0, 255), -1)
        cv2.putText(
            img,
            f"S{i}({x},{y})",
            (min(x + 6, w - 1), max(y - 6, 10)),
            cv2.FONT_HERSHEY_SIMPLEX,
            0.45,
            (0, 0, 255),
            1,
            cv2.LINE_AA,
        )
    cv2.imwrite(str(out_dir / image_name), img)


def _run_quantification(results: Any, out_dir: Path) -> None:
    rows: list[dict[str, Any]] = []
    for idx, res in enumerate(results, start=1):
        image_path = str(res.path)
        image_name = Path(image_path).name
        h, w = res.orig_shape if hasattr(res, "orig_shape") else (0, 0)
        try:
            conc_2d = _load_concentration_like_image(image_path)
        except Exception as e:
            print(f"[quant] 跳过 {image_name}：{e}")
            continue

        names = res.names if hasattr(res, "names") else {}
        boxes = res.boxes
        if boxes is None or len(boxes) == 0:
            print(f"image {idx} {image_path}: {h}x{w} (no detections)")
            _save_result_with_source_points(res, out_dir, [])
            continue

        xyxy = boxes.xyxy.cpu().numpy()
        confs = boxes.conf.cpu().numpy()
        clss = boxes.cls.cpu().numpy().astype(int)
        cls_counter: dict[str, int] = {}
        coords_for_log: list[str] = []
        points_norm_for_draw: list[tuple[float, float]] = []

        for i, (box, conf, cls_id) in enumerate(zip(xyxy, confs, clss)):
            if float(conf) < QUANT_MIN_CONF:
                continue
            cls_name = names.get(int(cls_id), str(cls_id)) if isinstance(names, dict) else str(cls_id)
            if cls_name.strip().lower() in SKIP_QUANT_CLASS_NAMES:
                continue
            cls_counter[cls_name] = cls_counter.get(cls_name, 0) + 1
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
                if ENABLE_GPM_GA and ("gpm_source_x_m" in rec) and ("gpm_source_y_m" in rec):
                    x_norm = rec.get("gpm_source_x_norm", float("nan"))
                    y_norm = rec.get("gpm_source_y_norm", float("nan"))
                    x_px = int(round(float(np.clip(x_norm, 0.0, 1.0)) * max(w - 1, 1)))
                    y_px = int(round(float(np.clip(y_norm, 0.0, 1.0)) * max(h - 1, 1)))
                    coords_for_log.append(
                        f"{rec['class_name']}#{rec['det_idx']}=norm({x_norm:.4f},{y_norm:.4f}) px({x_px},{y_px})"
                    )
                    if np.isfinite(x_norm) and np.isfinite(y_norm):
                        points_norm_for_draw.append((float(x_norm), float(y_norm)))
        if cls_counter:
            cls_part = ", ".join(f"{v} {k}" for k, v in cls_counter.items())
        else:
            cls_part = "(no detections)"
        speed_ms = float(getattr(res, "speed", {}).get("inference", float("nan")))
        coord_part = f" | source_xy_norm: {'; '.join(coords_for_log)}" if coords_for_log else ""
        print(f"image {idx} {image_path}: {h}x{w} {cls_part}, {speed_ms:.1f}ms{coord_part}")
        _save_result_with_source_points(res, out_dir, points_norm_for_draw)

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
    if ENABLE_GPM_GA:
        gpm_rows = [r for r in rows if ("gpm_source_x_m" in r and "gpm_source_y_m" in r)]
        if gpm_rows:
            print(f"[gpm-ga] 共输出 {len(gpm_rows)} 个源点归一化坐标（范围: [0,1]，基准: 图像左上角）。")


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
        save=False,
        show=SHOW_WINDOW,
        project=PROJECT,
        name=NAME,
        exist_ok=True,
        line_width=LINE_WIDTH,
        verbose=False,
        stream=True,
    )

    out_dir = Path(PROJECT) / NAME
    if ENABLE_QUANT:
        _run_quantification(results, out_dir)
    print(f"完成。可视化结果目录: {out_dir.resolve()}")


if __name__ == "__main__":
    main()
