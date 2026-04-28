package com.dto;

public class DeviceConfigUpdateRequest {
    private Long deviceId;
    private Integer consecutiveFrameThreshold;
    private Double confidenceThreshold;
    private Integer alarmIntervalSeconds;

    public DeviceConfigUpdateRequest() {
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public Integer getConsecutiveFrameThreshold() {
        return consecutiveFrameThreshold;
    }

    public void setConsecutiveFrameThreshold(Integer consecutiveFrameThreshold) {
        this.consecutiveFrameThreshold = consecutiveFrameThreshold;
    }

    public Double getConfidenceThreshold() {
        return confidenceThreshold;
    }

    public void setConfidenceThreshold(Double confidenceThreshold) {
        this.confidenceThreshold = confidenceThreshold;
    }

    public Integer getAlarmIntervalSeconds() {
        return alarmIntervalSeconds;
    }

    public void setAlarmIntervalSeconds(Integer alarmIntervalSeconds) {
        this.alarmIntervalSeconds = alarmIntervalSeconds;
    }
}
