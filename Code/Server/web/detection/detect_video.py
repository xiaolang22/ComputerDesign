#!/usr/bin/env python3
"""
视频目标检测脚本
使用 YOLO26 模型对视频逐帧检测，输出检测结果 JSON

用法:
    python detect_video.py <视频路径> <模型权重路径> <输出JSON路径> [模型配置文件路径]

示例:
    python detect_video.py test.mp4 best.pt result.json yolo26-p2.yaml
"""
import sys
import json
import os

try:
    import torch
    import cv2
    from ultralytics import YOLO
    import ultralytics.utils.loss as ultralytics_loss
except ImportError as e:
    print(json.dumps({"status": "error", "message": f"Python 依赖库缺失: {str(e)}。请运行: pip install -r requirements.txt"}))
    sys.exit(1)


# ── 兼容补丁：best.pt 训练时使用了自定义 E2ELoss，注册到 ultralytics ──
class E2ELoss:
    """Criterion class for computing training losses for end-to-end detection."""
    def __init__(self, model, loss_fn=None):
        from ultralytics.vit.v8.detection.loss import v8DetectionLoss
        self.one2many = v8DetectionLoss(model, tal_topk=10)
        self.one2one = v8DetectionLoss(model, tal_topk=7, tal_topk2=1)
        self.updates = 0
        self.total = 1.0
        self.o2m = 0.8
        self.o2o = self.total - self.o2m
        self.o2m_copy = self.o2m
        self.final_o2m = 0.1

    def __call__(self, preds, batch):
        preds = self.one2many.parse_output(preds)
        one2many, one2one = preds["one2many"], preds["one2one"]
        loss_one2many = self.one2many.loss(one2many, batch)
        loss_one2one = self.one2one.loss(one2one, batch)
        return loss_one2many[0] * self.o2m + loss_one2one[0] * self.o2o, loss_one2one[1]

    def update(self):
        self.updates += 1
        self.o2m = self.decay(self.updates)
        self.o2o = max(self.total - self.o2m, 0)

    def decay(self, x):
        return max(1 - x / max(self.one2one.hyp.epochs - 1, 1), 0) * (self.o2m_copy - self.final_o2m) + self.final_o2m


# 将 E2ELoss 注入到 ultralytics 模块，使模型反序列化能找到它
ultralytics_loss.E2ELoss = E2ELoss




def main():
    if len(sys.argv) < 4:
        print(json.dumps({
            "status": "error",
            "message": "参数不足: python detect_video.py <video_path> <model_path> <output_json_path> [yaml_path]"
        }))
        sys.exit(1)

    video_path = sys.argv[1]
    model_path = sys.argv[2]
    output_path = sys.argv[3]
    yaml_path = sys.argv[4] if len(sys.argv) > 4 else None

    # 校验文件存在
    for path, name in [(video_path, "视频文件"), (model_path, "模型权重文件")]:
        if not os.path.exists(path):
            print(json.dumps({"status": "error", "message": f"{name}不存在: {path}"}))
            sys.exit(1)

    try:
        # 加载模型
        model = YOLO(model_path)

        # 使用 GPU 推理
        device = 0 if torch.cuda.is_available() else "cpu"
        if device == 0:
            print(json.dumps({"status": "info", "message": f"使用 GPU: {torch.cuda.get_device_name(0)}"}), file=sys.stderr)
        else:
            print(json.dumps({"status": "info", "message": "CUDA 不可用，使用 CPU 推理"}), file=sys.stderr)

        # 打开视频
        cap = cv2.VideoCapture(video_path)
        if not cap.isOpened():
            print(json.dumps({"status": "error", "message": "无法打开视频文件，请检查文件格式"}))
            sys.exit(1)

        fps = cap.get(cv2.CAP_PROP_FPS)
        total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))
        width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))

        if fps <= 0:
            fps = 30.0  # 默认值

        frames_data = []
        frame_idx = 0

        while True:
            ret, frame = cap.read()
            if not ret:
                break

            timestamp = frame_idx / fps

            # 执行目标检测（device 指定 GPU/CPU）
            results = model(frame, conf=0.25, verbose=False, device=device)

            detections = []
            if results[0].boxes is not None and len(results[0].boxes) > 0:
                for box in results[0].boxes:
                    x1, y1, x2, y2 = box.xyxy[0].tolist()
                    detections.append({
                        "x": round(x1, 2),
                        "y": round(y1, 2),
                        "w": round(x2 - x1, 2),
                        "h": round(y2 - y1, 2),
                        "confidence": round(float(box.conf[0]), 4),
                        "class": int(box.cls[0]),
                        "label": model.names[int(box.cls[0])] if hasattr(model, 'names') and int(box.cls[0]) in model.names else str(int(box.cls[0]))
                    })

            frames_data.append({
                "frame": frame_idx,
                "timestamp": round(timestamp, 3),
                "detections": detections
            })

            frame_idx += 1

        cap.release()

        result = {
            "status": "success",
            "video_info": {
                "fps": round(fps, 2),
                "total_frames": total_frames,
                "duration": round(total_frames / fps, 2) if fps > 0 else 0,
                "width": width,
                "height": height
            },
            "frames": frames_data
        }

        # 确保输出目录存在
        os.makedirs(os.path.dirname(os.path.abspath(output_path)), exist_ok=True)

        with open(output_path, "w", encoding="utf-8") as f:
            json.dump(result, f, ensure_ascii=False)

        # 向 stdout 输出成功摘要（供 Java 调用方解析）
        print(json.dumps({
            "status": "success",
            "total_frames": frame_idx,
            "duration": round(frame_idx / fps, 2) if fps > 0 else 0,
            "output": os.path.abspath(output_path)
        }))

    except Exception as e:
        print(json.dumps({"status": "error", "message": f"检测过程出错: {str(e)}"}))
        sys.exit(1)


if __name__ == "__main__":
    main()
