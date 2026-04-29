package com.model;

import java.util.List;

public class AlarmRecord {
    public static class AlarmFrameRecord {
        private Long frameNo;
        private String leakRegion;
        private double confidence;
        private Double estimatedEmissionKgPerHour;
        private String frameImageBase64;

        public AlarmFrameRecord() {}

        public AlarmFrameRecord(Long frameNo, String leakRegion, double confidence,
                                Double estimatedEmissionKgPerHour, String frameImageBase64) {
            this.frameNo = frameNo;
            this.leakRegion = leakRegion;
            this.confidence = confidence;
            this.estimatedEmissionKgPerHour = estimatedEmissionKgPerHour;
            this.frameImageBase64 = frameImageBase64;
        }

        public Long getFrameNo() { return frameNo; }
        public void setFrameNo(Long frameNo) { this.frameNo = frameNo; }
        public String getLeakRegion() { return leakRegion; }
        public void setLeakRegion(String leakRegion) { this.leakRegion = leakRegion; }
        public double getConfidence() { return confidence; }
        public void setConfidence(double confidence) { this.confidence = confidence; }
        public Double getEstimatedEmissionKgPerHour() { return estimatedEmissionKgPerHour; }
        public void setEstimatedEmissionKgPerHour(Double estimatedEmissionKgPerHour) { this.estimatedEmissionKgPerHour = estimatedEmissionKgPerHour; }
        public String getFrameImageBase64() { return frameImageBase64; }
        public void setFrameImageBase64(String frameImageBase64) { this.frameImageBase64 = frameImageBase64; }
    }

    private Long id;
    private String alarmTime;
    private Long userId;
    private String deviceName;
    private Long frameNo;
    private String clipPath;
    private String leakRegion;
    private double confidence;
    private String status;
    private Double estimatedEmissionKgPerHour;
    private Double emissionUncertaintyKgPerHour;
    private String quantDetail;
    private List<AlarmFrameRecord> frames;

    public AlarmRecord() {}

    public AlarmRecord(Long id, String alarmTime, Long userId, String deviceName,
                       Long frameNo, String clipPath, String leakRegion,
                       double confidence, String status, Double estimatedEmissionKgPerHour,
                       Double emissionUncertaintyKgPerHour, String quantDetail,
                       List<AlarmFrameRecord> frames) {
        this.id = id;
        this.alarmTime = alarmTime;
        this.userId = userId;
        this.deviceName = deviceName;
        this.frameNo = frameNo;
        this.clipPath = clipPath;
        this.leakRegion = leakRegion;
        this.confidence = confidence;
        this.status = status;
        this.estimatedEmissionKgPerHour = estimatedEmissionKgPerHour;
        this.emissionUncertaintyKgPerHour = emissionUncertaintyKgPerHour;
        this.quantDetail = quantDetail;
        this.frames = frames;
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
    public Double getEstimatedEmissionKgPerHour() { return estimatedEmissionKgPerHour; }
    public void setEstimatedEmissionKgPerHour(Double estimatedEmissionKgPerHour) { this.estimatedEmissionKgPerHour = estimatedEmissionKgPerHour; }
    public Double getEmissionUncertaintyKgPerHour() { return emissionUncertaintyKgPerHour; }
    public void setEmissionUncertaintyKgPerHour(Double emissionUncertaintyKgPerHour) { this.emissionUncertaintyKgPerHour = emissionUncertaintyKgPerHour; }
    public String getQuantDetail() { return quantDetail; }
    public void setQuantDetail(String quantDetail) { this.quantDetail = quantDetail; }
    public List<AlarmFrameRecord> getFrames() { return frames; }
    public void setFrames(List<AlarmFrameRecord> frames) { this.frames = frames; }
}
