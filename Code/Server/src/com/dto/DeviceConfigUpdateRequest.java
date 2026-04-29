package com.dto;

public class DeviceConfigUpdateRequest {
    private Long deviceId;
    private Integer consecutiveFrameThreshold;
    private Double confidenceThreshold;
    private Integer alarmIntervalSeconds;
    private Double pixelSizeMeters;
    private Double windSpeedMetersPerSecond;
    private Double windSpeedStdMetersPerSecond;
    private Double fetchUncertaintyFraction;
    private Double ppmmScale;
    private Double ppmmOffset;
    private Double quantMinConfidence;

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

    public Double getPixelSizeMeters() {
        return pixelSizeMeters;
    }

    public void setPixelSizeMeters(Double pixelSizeMeters) {
        this.pixelSizeMeters = pixelSizeMeters;
    }

    public Double getWindSpeedMetersPerSecond() {
        return windSpeedMetersPerSecond;
    }

    public void setWindSpeedMetersPerSecond(Double windSpeedMetersPerSecond) {
        this.windSpeedMetersPerSecond = windSpeedMetersPerSecond;
    }

    public Double getWindSpeedStdMetersPerSecond() {
        return windSpeedStdMetersPerSecond;
    }

    public void setWindSpeedStdMetersPerSecond(Double windSpeedStdMetersPerSecond) {
        this.windSpeedStdMetersPerSecond = windSpeedStdMetersPerSecond;
    }

    public Double getFetchUncertaintyFraction() {
        return fetchUncertaintyFraction;
    }

    public void setFetchUncertaintyFraction(Double fetchUncertaintyFraction) {
        this.fetchUncertaintyFraction = fetchUncertaintyFraction;
    }

    public Double getPpmmScale() {
        return ppmmScale;
    }

    public void setPpmmScale(Double ppmmScale) {
        this.ppmmScale = ppmmScale;
    }

    public Double getPpmmOffset() {
        return ppmmOffset;
    }

    public void setPpmmOffset(Double ppmmOffset) {
        this.ppmmOffset = ppmmOffset;
    }

    public Double getQuantMinConfidence() {
        return quantMinConfidence;
    }

    public void setQuantMinConfidence(Double quantMinConfidence) {
        this.quantMinConfidence = quantMinConfidence;
    }
}
