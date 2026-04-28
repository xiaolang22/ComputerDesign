package com.dto;

import java.util.List;

public class VideoDetectionConfigResponse {
    private List<String> videos;
    private String selectedVideo;
    private String streamUrl;
    private boolean detectorOnline;

    public VideoDetectionConfigResponse() {
    }

    public VideoDetectionConfigResponse(List<String> videos, String selectedVideo,
                                        String streamUrl, boolean detectorOnline) {
        this.videos = videos;
        this.selectedVideo = selectedVideo;
        this.streamUrl = streamUrl;
        this.detectorOnline = detectorOnline;
    }

    public List<String> getVideos() {
        return videos;
    }

    public void setVideos(List<String> videos) {
        this.videos = videos;
    }

    public String getSelectedVideo() {
        return selectedVideo;
    }

    public void setSelectedVideo(String selectedVideo) {
        this.selectedVideo = selectedVideo;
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
