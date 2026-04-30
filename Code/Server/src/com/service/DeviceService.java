package com.service;

import com.dao.DeviceDao;
import com.model.Device;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DeviceService {

    private static final int DEFAULT_CONSECUTIVE_FRAME_THRESHOLD = 7;
    private static final double DEFAULT_CONFIDENCE_THRESHOLD = 0.5;
    private static final int DEFAULT_ALARM_INTERVAL_SECONDS = 5;
    private static final String VIRTUAL_DEVICE_NAME = "虚拟视频流";
    private static final String VIRTUAL_DEVICE_TYPE = "VIRTUAL_STREAM";
    private static final String IR_CAMERA_NAME = "红外摄像头";
    private static final String IR_CAMERA_TYPE = "IR_CAMERA";
    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".mp4", ".avi", ".mov", ".mkv", ".webm");

    private final DeviceDao deviceDao;
    private final String uploadsDir;

    public DeviceService(DeviceDao deviceDao, String uploadsDir) {
        this.deviceDao = deviceDao;
        this.uploadsDir = uploadsDir;
    }

    public synchronized List<Device> listDevices() {
        ensureVirtualStreamDevice();
        ensureIrCameraDevice();
        return deviceDao.findAll();
    }

    public synchronized Device getDevice(Long deviceId) {
        ensureVirtualStreamDevice();
        ensureIrCameraDevice();
        Device device = deviceDao.findById(deviceId);
        if (device == null) {
            throw new IllegalArgumentException("设备不存在");
        }
        return device;
    }

    public synchronized Device updateDeviceConfig(Long deviceId, Integer consecutiveFrameThreshold,
                                                  Double confidenceThreshold, Integer alarmIntervalSeconds) {
        Device device = getDevice(deviceId);
        if (consecutiveFrameThreshold == null || consecutiveFrameThreshold < 1) {
            throw new IllegalArgumentException("连续帧阈值必须大于等于 1");
        }
        if (confidenceThreshold == null || confidenceThreshold <= 0 || confidenceThreshold > 1) {
            throw new IllegalArgumentException("置信度阈值必须在 0 到 1 之间");
        }
        if (alarmIntervalSeconds == null || alarmIntervalSeconds < 0) {
            throw new IllegalArgumentException("报警间隔时间不能小于 0");
        }
        device.setConsecutiveFrameThreshold(consecutiveFrameThreshold);
        device.setConfidenceThreshold(confidenceThreshold);
        device.setAlarmIntervalSeconds(alarmIntervalSeconds);
        deviceDao.update(device);
        return device;
    }

    private void ensureIrCameraDevice() {
        List<Device> devices = deviceDao.findAll();
        for (Device device : devices) {
            if (IR_CAMERA_TYPE.equals(device.getType())) {
                device.setName(IR_CAMERA_NAME);
                device.setStatus("online");
                device.setVideoSource("");
                deviceDao.update(device);
                return;
            }
        }
        Device irCamera = new Device(
                null,
                IR_CAMERA_NAME,
                "online",
                IR_CAMERA_TYPE,
                "",
                DEFAULT_CONSECUTIVE_FRAME_THRESHOLD,
                DEFAULT_CONFIDENCE_THRESHOLD,
                DEFAULT_ALARM_INTERVAL_SECONDS
        );
        deviceDao.save(irCamera);
    }

    private void ensureVirtualStreamDevice() {
        List<Device> devices = deviceDao.findAll();
        String firstVideo = resolveFirstVideoName();
        for (Device device : devices) {
            applyDefaults(device);
            if (VIRTUAL_DEVICE_TYPE.equals(device.getType())) {
                device.setName(VIRTUAL_DEVICE_NAME);
                device.setStatus(firstVideo == null ? "offline" : "online");
                device.setVideoSource(firstVideo == null ? "" : firstVideo);
                deviceDao.update(device);
                return;
            }
        }

        Device virtualDevice = new Device(
                null,
                VIRTUAL_DEVICE_NAME,
                firstVideo == null ? "offline" : "online",
                VIRTUAL_DEVICE_TYPE,
                firstVideo == null ? "" : firstVideo,
                DEFAULT_CONSECUTIVE_FRAME_THRESHOLD,
                DEFAULT_CONFIDENCE_THRESHOLD,
                DEFAULT_ALARM_INTERVAL_SECONDS
        );
        deviceDao.save(virtualDevice);
    }

    private void applyDefaults(Device device) {
        if (device.getType() == null || device.getType().isBlank()) {
            device.setType("PHYSICAL");
        }
        if (device.getVideoSource() == null) {
            device.setVideoSource("");
        }
        if (device.getConsecutiveFrameThreshold() < 1) {
            device.setConsecutiveFrameThreshold(DEFAULT_CONSECUTIVE_FRAME_THRESHOLD);
        }
        if (device.getConfidenceThreshold() <= 0 || device.getConfidenceThreshold() > 1) {
            device.setConfidenceThreshold(DEFAULT_CONFIDENCE_THRESHOLD);
        }
        if (device.getAlarmIntervalSeconds() < 0) {
            device.setAlarmIntervalSeconds(DEFAULT_ALARM_INTERVAL_SECONDS);
        }
    }

    private String resolveFirstVideoName() {
        File dir = new File(uploadsDir);
        File[] files = dir.listFiles(file -> file.isFile() && isSupportedVideo(file.getName()));
        if (files == null || files.length == 0) {
            return null;
        }
        Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        return files[0].getName();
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
