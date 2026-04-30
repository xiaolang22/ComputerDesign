package com.dto;

public class DetectionAlarmRequest {
    private Long userId;
    private String deviceName;
    private Long frameNo;
    private String clipPath;
    private String leakRegion;
    private double confidence;

    public DetectionAlarmRequest() {
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public Long getFrameNo() {
        return frameNo;
    }

    public void setFrameNo(Long frameNo) {
        this.frameNo = frameNo;
    }

    public String getClipPath() {
        return clipPath;
    }

    public void setClipPath(String clipPath) {
        this.clipPath = clipPath;
    }

    public String getLeakRegion() {
        return leakRegion;
    }

    public void setLeakRegion(String leakRegion) {
        this.leakRegion = leakRegion;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }
}
