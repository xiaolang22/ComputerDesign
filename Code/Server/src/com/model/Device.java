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

    public Device() {}

    public Device(Long id, String name, String status, String type, String videoSource,
                  int consecutiveFrameThreshold, double confidenceThreshold, int alarmIntervalSeconds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.type = type;
        this.videoSource = videoSource;
        this.consecutiveFrameThreshold = consecutiveFrameThreshold;
        this.confidenceThreshold = confidenceThreshold;
        this.alarmIntervalSeconds = alarmIntervalSeconds;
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
}
