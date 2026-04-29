from __future__ import annotations

from dataclasses import dataclass

import cv2
import numpy as np

PPMM2KGCH4 = (1.0 / 1e6) * 1000.0 * (1.0 / 22.4) * 0.016042


@dataclass
class QuantResult:
    q_kg_hr: float
    q_unc_kg_hr: float
    sigma_c: float
    sigma_w: float
    sigma_f: float
    fetch_m: float
    c_q_mask_kg_hr_mpers: float
    sum_c_sqrd: float


@dataclass
class QuantFailure:
    reason: str
    detail: str


def frame_to_concentration(frame: np.ndarray, ppmm_scale: float, ppmm_offset: float) -> np.ndarray:
    if frame.ndim == 2:
        img2d = frame.astype(np.float32)
    else:
        bgr = frame[:, :, :3]
        img2d = cv2.cvtColor(bgr, cv2.COLOR_BGR2GRAY).astype(np.float32)
    return img2d * ppmm_scale + ppmm_offset


def compute_q_and_uncertainty(
    c_q: float,
    sum_c2: float,
    windspeed_m_s: float,
    windspeed_std_m_s: float,
    fetch_m: float,
    fetch_unc_fraction: float,
) -> tuple[float, float, float, float, float]:
    q_kg_hr = c_q * windspeed_m_s
    c2 = (c_q * fetch_m) ** 2
    fetch_std = fetch_unc_fraction * fetch_m

    sigma2_c = (windspeed_m_s ** 2) / (fetch_m ** 2) * sum_c2
    sigma2_f = (windspeed_m_s ** 2) / (fetch_m ** 4) * c2 * (fetch_std ** 2)
    sigma2_w = (1.0 / (fetch_m ** 2)) * c2 * (windspeed_std_m_s ** 2)
    sigma2_q = sigma2_c + sigma2_f + sigma2_w

    return (
        float(q_kg_hr),
        float(np.sqrt(max(sigma2_q, 0.0))),
        float(np.sqrt(max(sigma2_c, 0.0))),
        float(np.sqrt(max(sigma2_w, 0.0))),
        float(np.sqrt(max(sigma2_f, 0.0))),
    )


def compute_bbox_quant(
    conc_2d: np.ndarray,
    bbox_xywh: dict,
    confidence: float,
    pixel_size_meters: float,
    wind_speed_meters_per_second: float,
    wind_speed_std_meters_per_second: float,
    fetch_uncertainty_fraction: float,
    quant_min_confidence: float,
) -> tuple[QuantResult | None, QuantFailure | None]:
    if confidence < quant_min_confidence:
        return None, QuantFailure(
            reason="confidence_below_threshold",
            detail=f"confidence={confidence:.4f} < quantMinConfidence={quant_min_confidence:.4f}",
        )

    h, w = conc_2d.shape[:2]
    x1 = int(round(bbox_xywh.get("x", 0)))
    y1 = int(round(bbox_xywh.get("y", 0)))
    box_w = int(round(bbox_xywh.get("w", 0)))
    box_h = int(round(bbox_xywh.get("h", 0)))
    x2 = x1 + box_w
    y2 = y1 + box_h

    x1 = max(0, min(x1, w - 1))
    x2 = max(0, min(x2, w))
    y1 = max(0, min(y1, h - 1))
    y2 = max(0, min(y2, h))
    if x2 <= x1 or y2 <= y1:
        return None, QuantFailure(
            reason="invalid_bbox_after_clip",
            detail=f"bbox=({bbox_xywh.get('x')},{bbox_xywh.get('y')},{bbox_xywh.get('w')},{bbox_xywh.get('h')}) clipped=({x1},{y1},{x2},{y2})",
        )

    patch = conc_2d[y1:y2, x1:x2]
    valid = np.isfinite(patch)
    if not valid.any():
        return None, QuantFailure(
            reason="no_finite_pixels",
            detail=f"patch_shape={patch.shape}",
        )
    plume_ppmm = patch[valid]

    bbox_w_px = max(1, x2 - x1)
    bbox_h_px = max(1, y2 - y1)
    fetch_m = max(bbox_w_px, bbox_h_px) * pixel_size_meters
    if fetch_m <= 0:
        return None, QuantFailure(
            reason="non_positive_fetch",
            detail=f"bbox_w_px={bbox_w_px}, bbox_h_px={bbox_h_px}, pixelSizeMeters={pixel_size_meters}",
        )

    plume_kg_per_px = plume_ppmm * (pixel_size_meters ** 2) * PPMM2KGCH4
    c_q_mask = float(np.sum(plume_kg_per_px) * 3600.0 / fetch_m)

    plume_unc_ppmm = np.abs(plume_ppmm) * 0.1
    sum_c2 = float(np.sum((plume_unc_ppmm * (pixel_size_meters ** 2) * PPMM2KGCH4 * 3600.0) ** 2))

    q, q_unc, sigma_c, sigma_w, sigma_f = compute_q_and_uncertainty(
        c_q_mask,
        sum_c2,
        wind_speed_meters_per_second,
        wind_speed_std_meters_per_second,
        fetch_m,
        fetch_uncertainty_fraction,
    )

    return QuantResult(
        q_kg_hr=q,
        q_unc_kg_hr=q_unc,
        sigma_c=sigma_c,
        sigma_w=sigma_w,
        sigma_f=sigma_f,
        fetch_m=float(fetch_m),
        c_q_mask_kg_hr_mpers=c_q_mask,
        sum_c_sqrd=sum_c2,
    ), None
