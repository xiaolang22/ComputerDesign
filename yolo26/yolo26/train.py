import sys
sys.path.insert(0, "ultralytics")
from ultralytics import YOLO

if __name__ == "__main__":
    model = YOLO("/root/autodl-tmp/.autodl/yolo26/ultralytics/cfg/models/26/yolo26-p2.yaml")
    model.train(
        data="/root/autodl-tmp/IDO-Video/IDO-Video/IDO-Video/IDO-Video.yaml",
        epochs=100,
        batch=64,
        imgsz=640,
        device=0,
        workers=12,
        resume=True,
    )
