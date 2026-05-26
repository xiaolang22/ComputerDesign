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
    private static final double DEFAULT_PIXEL_SIZE_METERS = 1.0;
    private static final double DEFAULT_WIND_SPEED_METERS_PER_SECOND = 3.0;
    private static final double DEFAULT_WIND_SPEED_STD_METERS_PER_SECOND = 0.5;
    private static final double DEFAULT_FETCH_UNCERTAINTY_FRACTION = 0.10;
    private static final double DEFAULT_PPMM_SCALE = 1.0;
    private static final double DEFAULT_PPMM_OFFSET = 0.0;
    private static final double DEFAULT_QUANT_MIN_CONFIDENCE = 0.25;
    private static final String VIRTUAL_DEVICE_NAME = "虚拟视频流";
    private static final String VIRTUAL_DEVICE_TYPE = "VIRTUAL_STREAM";
    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".mp4", ".avi", ".mov", ".mkv", ".webm");

    private final DeviceDao deviceDao;
    private final String uploadsDir;

    public DeviceService(DeviceDao deviceDao, String uploadsDir) {
        this.deviceDao = deviceDao;
        this.uploadsDir = uploadsDir;
    }

    public synchronized List<Device> listDevices() {
        ensureVirtualStreamDevice();
        return deviceDao.findAll();
    }

    public synchronized Device getDevice(Long deviceId) {
        ensureVirtualStreamDevice();
        Device device = deviceDao.findById(deviceId);
        if (device == null) {
            throw new IllegalArgumentException("设备不存在");
        }
        return device;
    }

    public synchronized Device updateDeviceConfig(Long deviceId, Integer consecutiveFrameThreshold,
                                                  Double confidenceThreshold, Integer alarmIntervalSeconds,
                                                  Double pixelSizeMeters, Double windSpeedMetersPerSecond,
                                                  Double windSpeedStdMetersPerSecond, Double fetchUncertaintyFraction,
                                                  Double ppmmScale, Double ppmmOffset, Double quantMinConfidence) {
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
        if (pixelSizeMeters == null || pixelSizeMeters <= 0) {
            throw new IllegalArgumentException("像素尺寸必须大于 0");
        }
        if (windSpeedMetersPerSecond == null || windSpeedMetersPerSecond <= 0) {
            throw new IllegalArgumentException("风速必须大于 0");
        }
        if (windSpeedStdMetersPerSecond == null || windSpeedStdMetersPerSecond < 0) {
            throw new IllegalArgumentException("风速标准差不能小于 0");
        }
        if (fetchUncertaintyFraction == null || fetchUncertaintyFraction < 0) {
            throw new IllegalArgumentException("长度不确定度不能小于 0");
        }
        if (ppmmScale == null || ppmmScale < 0) {
            throw new IllegalArgumentException("浓度比例系数不能小于 0");
        }
        if (ppmmOffset == null) {
            throw new IllegalArgumentException("浓度偏移量不能为空");
        }
        if (quantMinConfidence == null || quantMinConfidence <= 0 || quantMinConfidence > 1) {
            throw new IllegalArgumentException("定量最低置信度必须在 0 到 1 之间");
        }
        device.setConsecutiveFrameThreshold(consecutiveFrameThreshold);
        device.setConfidenceThreshold(confidenceThreshold);
        device.setAlarmIntervalSeconds(alarmIntervalSeconds);
        device.setPixelSizeMeters(pixelSizeMeters);
        device.setWindSpeedMetersPerSecond(windSpeedMetersPerSecond);
        device.setWindSpeedStdMetersPerSecond(windSpeedStdMetersPerSecond);
        device.setFetchUncertaintyFraction(fetchUncertaintyFraction);
        device.setPpmmScale(ppmmScale);
        device.setPpmmOffset(ppmmOffset);
        device.setQuantMinConfidence(quantMinConfidence);
        deviceDao.update(device);
        return device;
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
                DEFAULT_ALARM_INTERVAL_SECONDS,
                DEFAULT_PIXEL_SIZE_METERS,
                DEFAULT_WIND_SPEED_METERS_PER_SECOND,
                DEFAULT_WIND_SPEED_STD_METERS_PER_SECOND,
                DEFAULT_FETCH_UNCERTAINTY_FRACTION,
                DEFAULT_PPMM_SCALE,
                DEFAULT_PPMM_OFFSET,
                DEFAULT_QUANT_MIN_CONFIDENCE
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
        if (device.getPixelSizeMeters() <= 0) {
            device.setPixelSizeMeters(DEFAULT_PIXEL_SIZE_METERS);
        }
        if (device.getWindSpeedMetersPerSecond() <= 0) {
            device.setWindSpeedMetersPerSecond(DEFAULT_WIND_SPEED_METERS_PER_SECOND);
        }
        if (device.getWindSpeedStdMetersPerSecond() < 0) {
            device.setWindSpeedStdMetersPerSecond(DEFAULT_WIND_SPEED_STD_METERS_PER_SECOND);
        }
        if (device.getFetchUncertaintyFraction() < 0) {
            device.setFetchUncertaintyFraction(DEFAULT_FETCH_UNCERTAINTY_FRACTION);
        }
        if (device.getPpmmScale() < 0) {
            device.setPpmmScale(DEFAULT_PPMM_SCALE);
        }
        if (Double.isNaN(device.getPpmmOffset()) || Double.isInfinite(device.getPpmmOffset())) {
            device.setPpmmOffset(DEFAULT_PPMM_OFFSET);
        }
        if (device.getQuantMinConfidence() <= 0 || device.getQuantMinConfidence() > 1) {
            device.setQuantMinConfidence(DEFAULT_QUANT_MIN_CONFIDENCE);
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
