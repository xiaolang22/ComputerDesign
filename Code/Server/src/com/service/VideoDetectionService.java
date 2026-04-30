package com.service;

import com.dto.VideoDetectionConfigResponse;
import com.dto.SnapshotPayload;
import com.model.Device;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class VideoDetectionService {

    private static final String DETECTOR_BASE_URL = "http://127.0.0.1:5000";
    private static final Gson GSON = new Gson();
    private final String uploadsDir;
    private final DeviceService deviceService;
    private Long selectedDeviceId;

    public VideoDetectionService(String uploadsDir, DeviceService deviceService) {
        this.uploadsDir = uploadsDir;
        this.deviceService = deviceService;
    }

    public synchronized VideoDetectionConfigResponse getConfig() {
        Device device = resolveSelectedDevice();
        return new VideoDetectionConfigResponse(
                device != null ? device.getName() : null,
                buildStreamUrl(device),
                isDetectorOnline()
        );
    }

    public synchronized VideoDetectionConfigResponse selectDevice(Long deviceId) {
        Device device = deviceService.getDevice(deviceId);
        selectedDeviceId = device.getId();
        return new VideoDetectionConfigResponse(
                device.getName(),
                buildStreamUrl(device),
                isDetectorOnline()
        );
    }

    public synchronized String buildStreamUrlForSelectedDevice() {
        return buildStreamUrl(resolveSelectedDevice());
    }

    public synchronized SnapshotPayload fetchSnapshot() {
        Device device = resolveSelectedDevice();
        if (device == null) return null;
        String snapshotUrl = DETECTOR_BASE_URL
                + "/detect/snapshot?sourceType=" + URLEncoder.encode(device.getType(), StandardCharsets.UTF_8)
                + "&sourceValue=" + URLEncoder.encode(
                        "IR_CAMERA".equals(device.getType()) ? "" : (device.getVideoSource() == null ? "" : device.getVideoSource()),
                        StandardCharsets.UTF_8)
                + "&uploadsDir=" + URLEncoder.encode(uploadsDir, StandardCharsets.UTF_8)
                + "&deviceName=" + URLEncoder.encode(device.getName(), StandardCharsets.UTF_8)
                + "&conf=" + device.getConfidenceThreshold();
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(snapshotUrl).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(5000);
            if (conn.getResponseCode() != 200) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            return GSON.fromJson(sb.toString(), SnapshotPayload.class);
        } catch (IOException e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private Device resolveSelectedDevice() {
        List<Device> devices = deviceService.listDevices();
        if (selectedDeviceId != null) {
            for (Device device : devices) {
                if (device.getId().equals(selectedDeviceId)) {
                    return device;
                }
            }
        }
        if (!devices.isEmpty()) {
            selectedDeviceId = devices.get(0).getId();
            return devices.get(0);
        }
        return null;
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

    private String buildStreamUrl(Device device) {
        if (device == null) {
            return "";
        }
        // 红外摄像头不依赖 videoSource，其他类型需要 videoSource 非空
        boolean isIrCamera = "IR_CAMERA".equals(device.getType());
        if (!isIrCamera && (device.getVideoSource() == null || device.getVideoSource().isBlank())) {
            return "";
        }
        String sourceValue = isIrCamera ? "" : device.getVideoSource();
        return DETECTOR_BASE_URL
                + "/detect/stream?sourceType=" + URLEncoder.encode(device.getType(), StandardCharsets.UTF_8)
                + "&sourceValue=" + URLEncoder.encode(sourceValue, StandardCharsets.UTF_8)
                + "&uploadsDir=" + URLEncoder.encode(uploadsDir, StandardCharsets.UTF_8)
                + "&deviceName=" + URLEncoder.encode(device.getName(), StandardCharsets.UTF_8)
                + "&consecutiveFrames=" + device.getConsecutiveFrameThreshold()
                + "&confidenceThreshold=" + device.getConfidenceThreshold()
                + "&alarmIntervalSeconds=" + device.getAlarmIntervalSeconds();
    }
}
