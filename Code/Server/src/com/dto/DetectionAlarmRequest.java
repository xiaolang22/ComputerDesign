package com.dto;

import com.model.AlarmRecord;
import java.util.List;

public class DetectionAlarmRequest {
    private Long userId;
    private String deviceName;
    private Long frameNo;
    private String clipPath;
    private String leakRegion;
    private double confidence;
    private Double estimatedEmissionKgPerHour;
    private Double emissionUncertaintyKgPerHour;
    private String quantDetail;
    private List<AlarmRecord.AlarmFrameRecord> frames;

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

    public Double getEstimatedEmissionKgPerHour() {
        return estimatedEmissionKgPerHour;
    }

    public void setEstimatedEmissionKgPerHour(Double estimatedEmissionKgPerHour) {
        this.estimatedEmissionKgPerHour = estimatedEmissionKgPerHour;
    }

    public Double getEmissionUncertaintyKgPerHour() {
        return emissionUncertaintyKgPerHour;
    }

    public void setEmissionUncertaintyKgPerHour(Double emissionUncertaintyKgPerHour) {
        this.emissionUncertaintyKgPerHour = emissionUncertaintyKgPerHour;
    }

    public String getQuantDetail() {
        return quantDetail;
    }

    public void setQuantDetail(String quantDetail) {
        this.quantDetail = quantDetail;
    }

    public List<AlarmRecord.AlarmFrameRecord> getFrames() {
        return frames;
    }

    public void setFrames(List<AlarmRecord.AlarmFrameRecord> frames) {
        this.frames = frames;
    }
}
