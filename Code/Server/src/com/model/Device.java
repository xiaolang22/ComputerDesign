package com.model;

public class Device {
    private Long id;
    private String name;
    private String status;
    private String type;
    private String videoSource;
    private int consecutiveFrameThreshold;
    private double confidenceThreshold;
    private int alarmIntervalSeconds;
    private double pixelSizeMeters;
    private double windSpeedMetersPerSecond;
    private double windSpeedStdMetersPerSecond;
    private double fetchUncertaintyFraction;
    private double ppmmScale;
    private double ppmmOffset;
    private double quantMinConfidence;

    public Device() {}

    public Device(Long id, String name, String status, String type, String videoSource,
                  int consecutiveFrameThreshold, double confidenceThreshold, int alarmIntervalSeconds,
                  double pixelSizeMeters, double windSpeedMetersPerSecond,
                  double windSpeedStdMetersPerSecond, double fetchUncertaintyFraction,
                  double ppmmScale, double ppmmOffset, double quantMinConfidence) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.type = type;
        this.videoSource = videoSource;
        this.consecutiveFrameThreshold = consecutiveFrameThreshold;
        this.confidenceThreshold = confidenceThreshold;
        this.alarmIntervalSeconds = alarmIntervalSeconds;
        this.pixelSizeMeters = pixelSizeMeters;
        this.windSpeedMetersPerSecond = windSpeedMetersPerSecond;
        this.windSpeedStdMetersPerSecond = windSpeedStdMetersPerSecond;
        this.fetchUncertaintyFraction = fetchUncertaintyFraction;
        this.ppmmScale = ppmmScale;
        this.ppmmOffset = ppmmOffset;
        this.quantMinConfidence = quantMinConfidence;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getVideoSource() { return videoSource; }
    public void setVideoSource(String videoSource) { this.videoSource = videoSource; }
    public int getConsecutiveFrameThreshold() { return consecutiveFrameThreshold; }
    public void setConsecutiveFrameThreshold(int consecutiveFrameThreshold) { this.consecutiveFrameThreshold = consecutiveFrameThreshold; }
    public double getConfidenceThreshold() { return confidenceThreshold; }
    public void setConfidenceThreshold(double confidenceThreshold) { this.confidenceThreshold = confidenceThreshold; }
    public int getAlarmIntervalSeconds() { return alarmIntervalSeconds; }
    public void setAlarmIntervalSeconds(int alarmIntervalSeconds) { this.alarmIntervalSeconds = alarmIntervalSeconds; }
    public double getPixelSizeMeters() { return pixelSizeMeters; }
    public void setPixelSizeMeters(double pixelSizeMeters) { this.pixelSizeMeters = pixelSizeMeters; }
    public double getWindSpeedMetersPerSecond() { return windSpeedMetersPerSecond; }
    public void setWindSpeedMetersPerSecond(double windSpeedMetersPerSecond) { this.windSpeedMetersPerSecond = windSpeedMetersPerSecond; }
    public double getWindSpeedStdMetersPerSecond() { return windSpeedStdMetersPerSecond; }
    public void setWindSpeedStdMetersPerSecond(double windSpeedStdMetersPerSecond) { this.windSpeedStdMetersPerSecond = windSpeedStdMetersPerSecond; }
    public double getFetchUncertaintyFraction() { return fetchUncertaintyFraction; }
    public void setFetchUncertaintyFraction(double fetchUncertaintyFraction) { this.fetchUncertaintyFraction = fetchUncertaintyFraction; }
    public double getPpmmScale() { return ppmmScale; }
    public void setPpmmScale(double ppmmScale) { this.ppmmScale = ppmmScale; }
    public double getPpmmOffset() { return ppmmOffset; }
    public void setPpmmOffset(double ppmmOffset) { this.ppmmOffset = ppmmOffset; }
    public double getQuantMinConfidence() { return quantMinConfidence; }
    public void setQuantMinConfidence(double quantMinConfidence) { this.quantMinConfidence = quantMinConfidence; }
}
