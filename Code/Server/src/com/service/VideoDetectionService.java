package com.service;

import com.dto.VideoDetectionConfigResponse;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class VideoDetectionService {

    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".mp4", ".avi", ".mov", ".mkv", ".webm");
    private static final String DETECTOR_BASE_URL = "http://127.0.0.1:5000";
    private final String uploadsDir;
    private String selectedVideo;

    public VideoDetectionService(String uploadsDir) {
        this.uploadsDir = uploadsDir;
    }

    public synchronized VideoDetectionConfigResponse getConfig() {
        List<String> videos = listVideos();
        String current = ensureSelectedVideo(videos);
        return new VideoDetectionConfigResponse(videos, current, buildStreamUrl(current), isDetectorOnline());
    }

    public synchronized VideoDetectionConfigResponse selectVideo(String videoName) {
        List<String> videos = listVideos();
        if (videoName == null || videoName.isBlank()) {
            throw new IllegalArgumentException("视频名称不能为空");
        }
        if (!videos.contains(videoName)) {
            throw new IllegalArgumentException("所选视频不存在");
        }
        selectedVideo = videoName;
        return new VideoDetectionConfigResponse(videos, selectedVideo, buildStreamUrl(selectedVideo), isDetectorOnline());
    }

    public synchronized String buildStreamUrlForCurrentVideo() {
        List<String> videos = listVideos();
        String current = ensureSelectedVideo(videos);
        return buildStreamUrl(current);
    }

    public synchronized List<String> listVideos() {
        File dir = new File(uploadsDir);
        File[] files = dir.listFiles(file -> file.isFile() && isSupportedVideo(file.getName()));
        if (files == null || files.length == 0) {
            return new ArrayList<>();
        }
        Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        List<String> result = new ArrayList<>();
        for (File file : files) {
            result.add(file.getName());
        }
        return result;
    }

    public synchronized String getSelectedVideo() {
        List<String> videos = listVideos();
        return ensureSelectedVideo(videos);
    }

    public boolean isDetectorOnline() {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(DETECTOR_BASE_URL + "/health");
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(1500);
            connection.setReadTimeout(1500);
            return connection.getResponseCode() == 200;
        } catch (IOException e) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String ensureSelectedVideo(List<String> videos) {
        if (videos.isEmpty()) {
            selectedVideo = null;
            return null;
        }
        if (selectedVideo == null || !videos.contains(selectedVideo)) {
            selectedVideo = videos.get(0);
        }
        return selectedVideo;
    }

    private String buildStreamUrl(String videoName) {
        if (videoName == null || videoName.isBlank()) {
            return "";
        }
        return DETECTOR_BASE_URL + "/detect/stream?videoName="
                + URLEncoder.encode(videoName, StandardCharsets.UTF_8)
                + "&uploadsDir=" + URLEncoder.encode(uploadsDir, StandardCharsets.UTF_8);
    }

    private boolean isSupportedVideo(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String ext : SUPPORTED_EXTENSIONS) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }
}
