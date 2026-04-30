import cv2
import sys

print("=" * 40)
print("Orbbec Dabai Pro 接入验证")
print("=" * 40)

# 1. 检查 CAP_OBSENSOR 支持
print(f"\n[1] CAP_OBSENSOR 支持: {hasattr(cv2, 'CAP_OBSENSOR')}")
print(f"    OpenCV 版本: {cv2.__version__}")

# 2. 尝试 pyorbbecsdk
print("\n[2] 尝试 pyorbbecsdk 读取红外流...")
try:
    from pyorbbecsdk import Context, Pipeline, Config, OBSensorType
    import numpy as np

    # 先查询设备列表，不打开流
    ctx = Context()
    devices = ctx.query_devices()
    count = devices.get_count()
    print(f"    发现 Orbbec 设备数量: {count}")
    for i in range(count):
        dev = devices.get_device_by_index(i)
        info = dev.get_device_info()
        print(f"    设备 {i}: {info.get_name()} / PID={hex(info.get_pid())}")

    if count == 0:
        print("    未发现任何 Orbbec 设备，请检查 USB 连接和驱动")
    else:
        pipeline = Pipeline()
        config = Config()
        profiles = pipeline.get_stream_profile_list(OBSensorType.IR_SENSOR)
        profile = profiles.get_default_video_stream_profile()
        config.enable_stream(profile)
        pipeline.start(config)

        frames = pipeline.wait_for_frames(3000)
        ir = frames.get_ir_frame() if frames else None
        if ir:
            data = np.frombuffer(ir.get_data(), dtype=np.uint16).reshape(ir.get_height(), ir.get_width())
            data8 = cv2.normalize(data, None, 0, 255, cv2.NORM_MINMAX, dtype=cv2.CV_8U)
            frame_bgr = cv2.cvtColor(data8, cv2.COLOR_GRAY2BGR)
            cv2.imwrite("ir_test_frame.jpg", frame_bgr)
            print(f"    成功！帧尺寸: {data8.shape}，已保存 ir_test_frame.jpg")
        else:
            print("    pipeline 启动成功但未获取到红外帧")
        pipeline.stop()

except ImportError:
    print("    pyorbbecsdk 未安装")
except Exception as e:
    print(f"    失败: {e}")

# 3. 尝试 CAP_OBSENSOR
print("\n[3] 尝试 CAP_OBSENSOR 读取红外流...")
if hasattr(cv2, 'CAP_OBSENSOR'):
    cap = cv2.VideoCapture(0, cv2.CAP_OBSENSOR)
    if cap.isOpened():
        cap.set(cv2.CAP_PROP_OBSENSOR_INTRINSIC_PARAMS, cv2.CAP_OBSENSOR_IR_GENERATOR)
        ret, frame = cap.read()
        if ret and frame is not None:
            cv2.imwrite("ir_test_obsensor.jpg", frame)
            print(f"    成功！帧尺寸: {frame.shape}，已保存 ir_test_obsensor.jpg")
        else:
            print("    打开成功但读帧失败")
        cap.release()
    else:
        print("    CAP_OBSENSOR 无法打开设备")
else:
    print("    当前 OpenCV 不支持 CAP_OBSENSOR")

# 4. 扫描普通摄像头
print("\n[4] 扫描普通摄像头 (index 0-4)...")
for i in range(5):
    cap = cv2.VideoCapture(i)
    if cap.isOpened():
        ret, frame = cap.read()
        shape = frame.shape if (ret and frame is not None) else "无法读帧"
        print(f"    index {i}: 可用, shape={shape}")
        cap.release()
    else:
        print(f"    index {i}: 不可用")

print("\n" + "=" * 40)
print("验证完成")
print("=" * 40)
