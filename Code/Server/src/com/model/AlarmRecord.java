package com.model;

public class AlarmRecord {
    private Long id;
    private String alarmTime;
    private Long userId;
    private String deviceName;
    private Long frameNo;
    private String clipPath;
    private String leakRegion;
    private double confidence;
    private String status;

    public AlarmRecord() {}

    public AlarmRecord(Long id, String alarmTime, Long userId, String deviceName,
                       Long frameNo, String clipPath, String leakRegion,
                       double confidence, String status) {
        this.id = id;
        this.alarmTime = alarmTime;
        this.userId = userId;
        this.deviceName = deviceName;
        this.frameNo = frameNo;
        this.clipPath = clipPath;
        this.leakRegion = leakRegion;
        this.confidence = confidence;
        this.status = status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAlarmTime() { return alarmTime; }
    public void setAlarmTime(String alarmTime) { this.alarmTime = alarmTime; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public Long getFrameNo() { return frameNo; }
    public void setFrameNo(Long frameNo) { this.frameNo = frameNo; }
    public String getClipPath() { return clipPath; }
    public void setClipPath(String clipPath) { this.clipPath = clipPath; }
    public String getLeakRegion() { return leakRegion; }
    public void setLeakRegion(String leakRegion) { this.leakRegion = leakRegion; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
