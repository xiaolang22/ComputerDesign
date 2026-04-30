package com.dto;

import java.util.List;
import java.util.Map;

public class SnapshotPayload {
    private int frameNo;
    private String timestamp;
    private String videoName;
    private String deviceName;
    private int imageWidth;
    private int imageHeight;
    private String frame;
    private List<Map<String, Object>> detections;

    public SnapshotPayload() {}

    public int getFrameNo() { return frameNo; }
    public void setFrameNo(int frameNo) { this.frameNo = frameNo; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public String getVideoName() { return videoName; }
    public void setVideoName(String videoName) { this.videoName = videoName; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public int getImageWidth() { return imageWidth; }
    public void setImageWidth(int imageWidth) { this.imageWidth = imageWidth; }
    public int getImageHeight() { return imageHeight; }
    public void setImageHeight(int imageHeight) { this.imageHeight = imageHeight; }
    public String getFrame() { return frame; }
    public void setFrame(String frame) { this.frame = frame; }
    public List<Map<String, Object>> getDetections() { return detections; }
    public void setDetections(List<Map<String, Object>> detections) { this.detections = detections; }
}
