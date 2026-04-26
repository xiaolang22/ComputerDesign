package com.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 视频检测结果数据传输对象
 */
public class DetectionResult {
    private String status;
    private VideoInfo video_info;
    private List<FrameData> frames;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public VideoInfo getVideo_info() { return video_info; }
    public void setVideo_info(VideoInfo video_info) { this.video_info = video_info; }
    public List<FrameData> getFrames() { return frames; }
    public void setFrames(List<FrameData> frames) { this.frames = frames; }

    public static class VideoInfo {
        private double fps;
        private int total_frames;
        private double duration;
        private int width;
        private int height;

        public double getFps() { return fps; }
        public void setFps(double fps) { this.fps = fps; }
        public int getTotal_frames() { return total_frames; }
        public void setTotal_frames(int total_frames) { this.total_frames = total_frames; }
        public double getDuration() { return duration; }
        public void setDuration(double duration) { this.duration = duration; }
        public int getWidth() { return width; }
        public void setWidth(int width) { this.width = width; }
        public int getHeight() { return height; }
        public void setHeight(int height) { this.height = height; }
    }

    public static class FrameData {
        private int frame;
        private double timestamp;
        private List<Detection> detections;

        public int getFrame() { return frame; }
        public void setFrame(int frame) { this.frame = frame; }
        public double getTimestamp() { return timestamp; }
        public void setTimestamp(double timestamp) { this.timestamp = timestamp; }
        public List<Detection> getDetections() { return detections; }
        public void setDetections(List<Detection> detections) { this.detections = detections; }
    }

    public static class Detection {
        private double x;
        private double y;
        private double w;
        private double h;
        private double confidence;
        @SerializedName("class")
        private int clazz; // JSON 中的 'class' 映射到此字段（避免 Java 关键字冲突）
        private String label;

        public double getX() { return x; }
        public void setX(double x) { this.x = x; }
        public double getY() { return y; }
        public void setY(double y) { this.y = y; }
        public double getW() { return w; }
        public void setW(double w) { this.w = w; }
        public double getH() { return h; }
        public void setH(double h) { this.h = h; }
        public double getConfidence() { return confidence; }
        public void setConfidence(double confidence) { this.confidence = confidence; }
        public int getClazz() { return clazz; }
        public void setClazz(int clazz) { this.clazz = clazz; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
    }
}
