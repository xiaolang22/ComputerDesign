import cv2

# 自动扫描摄像头索引 0~10
def find_camera_index(max_tries=10):
    available_indexes = []
    for i in range(max_tries):
        cap = cv2.VideoCapture(i)
        if cap.isOpened():
            print(f"✅ 找到摄像头：索引 {i}")
            available_indexes.append(i)
            cap.release()
        else:
            print(f"❌ 索引 {i} 无法打开")
    return available_indexes

if __name__ == "__main__":
    indexes = find_camera_index()
    print("\n最终可用摄像头索引：", indexes)