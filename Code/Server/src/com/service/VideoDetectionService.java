package com.service;

import com.dto.VideoDetectionConfigResponse;
import com.model.Device;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class VideoDetectionService {

    private static final String DETECTOR_BASE_URL = "http://127.0.0.1:5000";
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

    private Device resolveSelectedDevice() {
        Device fallbackVirtual = null;
        Device fallbackWithVideo = null;
        for (Device device : deviceService.listDevices()) {
            if (device.getVideoSource() != null && !device.getVideoSource().isBlank() && fallbackWithVideo == null) {
                fallbackWithVideo = device;
            }
            if ("VIRTUAL_STREAM".equals(device.getType())) {
                if (fallbackVirtual == null) {
                    fallbackVirtual = device;
                }
                if (selectedDeviceId == null) {
                    selectedDeviceId = device.getId();
                }
                if (device.getId().equals(selectedDeviceId)) {
                    return device;
                }
            }
        }
        if (selectedDeviceId != null) {
            Device selected = deviceService.getDevice(selectedDeviceId);
            if (selected.getVideoSource() != null && !selected.getVideoSource().isBlank()) {
                return selected;
            }
        }
        if (fallbackVirtual != null) {
            selectedDeviceId = fallbackVirtual.getId();
            return fallbackVirtual;
        }
        if (fallbackWithVideo != null) {
            selectedDeviceId = fallbackWithVideo.getId();
            return fallbackWithVideo;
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
        if (device == null || device.getVideoSource() == null || device.getVideoSource().isBlank()) {
            return "";
        }
        return DETECTOR_BASE_URL
                + "/detect/stream?videoName=" + URLEncoder.encode(device.getVideoSource(), StandardCharsets.UTF_8)
                + "&uploadsDir=" + URLEncoder.encode(uploadsDir, StandardCharsets.UTF_8)
                + "&deviceName=" + URLEncoder.encode(device.getName(), StandardCharsets.UTF_8)
                + "&consecutiveFrames=" + device.getConsecutiveFrameThreshold()
                + "&confidenceThreshold=" + device.getConfidenceThreshold()
                + "&alarmIntervalSeconds=" + device.getAlarmIntervalSeconds()
                + "&pixelSizeMeters=" + device.getPixelSizeMeters()
                + "&windSpeedMetersPerSecond=" + device.getWindSpeedMetersPerSecond()
                + "&windSpeedStdMetersPerSecond=" + device.getWindSpeedStdMetersPerSecond()
                + "&fetchUncertaintyFraction=" + device.getFetchUncertaintyFraction()
                + "&ppmmScale=" + device.getPpmmScale()
                + "&ppmmOffset=" + device.getPpmmOffset()
                + "&quantMinConfidence=" + device.getQuantMinConfidence();
    }
}
