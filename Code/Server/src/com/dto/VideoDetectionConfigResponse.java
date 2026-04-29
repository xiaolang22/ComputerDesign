package com.dto;

public class VideoDetectionConfigResponse {
    private String selectedDeviceName;
    private String streamUrl;
    private boolean detectorOnline;

    public VideoDetectionConfigResponse() {
    }

    public VideoDetectionConfigResponse(String selectedDeviceName, String streamUrl, boolean detectorOnline) {
        this.selectedDeviceName = selectedDeviceName;
        this.streamUrl = streamUrl;
        this.detectorOnline = detectorOnline;
    }

    public String getSelectedDeviceName() {
        return selectedDeviceName;
    }

    public void setSelectedDeviceName(String selectedDeviceName) {
        this.selectedDeviceName = selectedDeviceName;
    }

    public String getStreamUrl() {
        return streamUrl;
    }

    public void setStreamUrl(String streamUrl) {
        this.streamUrl = streamUrl;
    }

    public boolean isDetectorOnline() {
        return detectorOnline;
    }

    public void setDetectorOnline(boolean detectorOnline) {
        this.detectorOnline = detectorOnline;
    }
}
