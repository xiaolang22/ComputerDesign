package com.dto;

import java.util.List;
import java.util.Map;

public class RealtimePayload {
    private String timestamp;
    private String device;
    private String streamUrl;
    private List<Map<String, Object>> detections;

    public RealtimePayload() {
    }

    public RealtimePayload(String timestamp, String device, String streamUrl, List<Map<String, Object>> detections) {
        this.timestamp = timestamp;
        this.device = device;
        this.streamUrl = streamUrl;
        this.detections = detections;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getDevice() {
        return device;
    }

    public void setDevice(String device) {
        this.device = device;
    }

    public String getStreamUrl() {
        return streamUrl;
    }

    public void setStreamUrl(String streamUrl) {
        this.streamUrl = streamUrl;
    }

    public List<Map<String, Object>> getDetections() {
        return detections;
    }

    public void setDetections(List<Map<String, Object>> detections) {
        this.detections = detections;
    }
}
