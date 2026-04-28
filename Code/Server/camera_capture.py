#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
实时摄像头采集脚本
持续采集摄像头画面，保存最新帧到 web/uploads/ 目录
"""

import cv2
import json
import os
import sys
import threading
import time
from datetime import datetime

# 摄像头采集类
class CameraCapture:
    def __init__(self, camera_id=0, output_dir="web/uploads", fps=30):
        """
        初始化摄像头采集
        :param camera_id: 摄像头 ID（0 为默认摄像头）
        :param output_dir: 输出目录
        :param fps: 目标帧率
        """
        self.camera_id = camera_id
        self.output_dir = output_dir
        self.fps = fps
        self.frame_interval = 1.0 / fps
        
        # 确保输出目录存在
        os.makedirs(output_dir, exist_ok=True)
        
        self.cap = None
        self.is_running = False
        self.latest_frame = None
        self.frame_count = 0
        self.start_time = None
        
    def open_camera(self):
        """打开摄像头"""
        print(f"[INFO] 正在打开摄像头 {self.camera_id}...")
        self.cap = cv2.VideoCapture(self.camera_id)
        
        if not self.cap.isOpened():
            print(f"[ERROR] 无法打开摄像头 {self.camera_id}")
            return False
        
        # 设置摄像头分辨率（可选，提高性能）
        self.cap.set(cv2.CAP_PROP_FRAME_WIDTH, 1280)
        self.cap.set(cv2.CAP_PROP_FRAME_HEIGHT, 720)
        self.cap.set(cv2.CAP_PROP_FPS, self.fps)
        
        # 获取实际分辨率
        width = int(self.cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        height = int(self.cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        actual_fps = self.cap.get(cv2.CAP_PROP_FPS)
        
        print(f"[INFO] 摄像头已打开 - 分辨率: {width}x{height}, FPS: {actual_fps}")
        return True
    
    def save_latest_frame(self, frame):
        """保存最新帧"""
        frame_path = os.path.join(self.output_dir, "latest.jpg")
        meta_path = os.path.join(self.output_dir, "latest_meta.json")
        
        try:
            # 保存 JPEG 图像
            cv2.imwrite(frame_path, frame, [cv2.IMWRITE_JPEG_QUALITY, 85])
            
            # 保存元数据
            metadata = {
                "timestamp": datetime.now().isoformat(),
                "frame_count": self.frame_count,
                "width": frame.shape[1],
                "height": frame.shape[0],
                "channels": frame.shape[2] if len(frame.shape) > 2 else 1
            }
            
            with open(meta_path, "w", encoding="utf-8") as f:
                json.dump(metadata, f, indent=2, ensure_ascii=False)
            
            self.latest_frame = frame
            return True
        except Exception as e:
            print(f"[ERROR] 保存帧失败: {e}")
            return False
    
    def capture_loop(self):
        """摄像头采集主循环"""
        print("[INFO] 摄像头采集开始...")
        self.is_running = True
        self.start_time = time.time()
        
        while self.is_running:
            try:
                ret, frame = self.cap.read()
                
                if not ret:
                    print("[WARNING] 读取帧失败，尝试重新连接...")
                    time.sleep(1)
                    continue
                
                # 水平翻转（根据需要）
                frame = cv2.flip(frame, 1)
                
                # 保存最新帧
                self.save_latest_frame(frame)
                self.frame_count += 1
                
                # 输出进度信息（每 30 帧）
                if self.frame_count % 30 == 0:
                    elapsed = time.time() - self.start_time
                    actual_fps = self.frame_count / elapsed
                    print(f"[INFO] 帧数: {self.frame_count}, 实际 FPS: {actual_fps:.1f}")
                
                # 控制帧率
                time.sleep(self.frame_interval)
                
            except KeyboardInterrupt:
                print("[INFO] 收到中断信号，正在关闭...")
                self.stop()
            except Exception as e:
                print(f"[ERROR] 采集循环错误: {e}")
                time.sleep(1)
    
    def start(self):
        """启动摄像头采集"""
        if not self.open_camera():
            return False
        
        # 在单独线程中运行采集循环
        self.thread = threading.Thread(target=self.capture_loop, daemon=True)
        self.thread.start()
        return True
    
    def stop(self):
        """停止摄像头采集"""
        self.is_running = False
        if self.cap:
            self.cap.release()
        print("[INFO] 摄像头已关闭")
    
    def get_latest_frame_path(self):
        """获取最新帧的路径"""
        return os.path.join(self.output_dir, "latest.jpg")
    
    def is_healthy(self):
        """检查摄像头是否正常运行"""
        return self.is_running and self.latest_frame is not None


def main():
    """主函数"""
    print("="*60)
    print("OpenNI2 替代方案：Python + OpenCV 实时摄像头采集")
    print("="*60)
    
    # 创建摄像头采集对象
    camera = CameraCapture(camera_id=0, output_dir="web/uploads", fps=30)
    
    # 启动采集
    if camera.start():
        print("[INFO] 摄像头采集已启动，按 Ctrl+C 停止")
        try:
            # 保持主线程运行
            while True:
                time.sleep(1)
        except KeyboardInterrupt:
            print("\n[INFO] 正在关闭...")
            camera.stop()
    else:
        print("[ERROR] 无法启动摄像头采集")
        sys.exit(1)


if __name__ == "__main__":
    main()
