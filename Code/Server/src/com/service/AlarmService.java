package com.service;

import com.dao.AlarmDao;
import com.dao.AlarmReviewDao;
import com.model.AlarmRecord;
import com.model.AlarmReview;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AlarmService {

    private final AlarmDao alarmDao;
    private final AlarmReviewDao reviewDao;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public AlarmService(AlarmDao alarmDao, AlarmReviewDao reviewDao) {
        this.alarmDao = alarmDao;
        this.reviewDao = reviewDao;
    }

    public List<AlarmRecord> listAlarms() {
        List<AlarmRecord> alarms = alarmDao.findAll();
        alarms.sort((a, b) -> Long.compare(b.getId(), a.getId()));
        return alarms;
    }

    public AlarmRecord createMockAlarm(Long userId) {
        String now = LocalDateTime.now().format(FMT);
        AlarmRecord alarm = new AlarmRecord(
                null, now, userId, "USB-CAM-01",
                10000L + System.currentTimeMillis() % 10000,
                "clips/mock.mp4", "x:120,y:95,w:70,h:55",
                0.87, "PENDING", null, null, null, null
        );
        return alarmDao.save(alarm);
    }

    public AlarmRecord createDetectedAlarm(Long userId, String deviceName, Long frameNo,
                                           String clipPath, String leakRegion, double confidence,
                                           Double estimatedEmissionKgPerHour,
                                           Double emissionUncertaintyKgPerHour,
                                           String quantDetail,
                                           List<AlarmRecord.AlarmFrameRecord> frames) {
        if (frameNo == null) {
            throw new IllegalArgumentException("帧号不能为空");
        }
        if (deviceName == null || deviceName.isBlank()) {
            throw new IllegalArgumentException("设备名称不能为空");
        }
        if (clipPath == null || clipPath.isBlank()) {
            throw new IllegalArgumentException("视频路径不能为空");
        }
        if (leakRegion == null || leakRegion.isBlank()) {
            throw new IllegalArgumentException("检测框不能为空");
        }
        String now = LocalDateTime.now().format(FMT);
        AlarmRecord alarm = new AlarmRecord(
                null,
                now,
                userId == null ? 1L : userId,
                deviceName,
                frameNo,
                clipPath,
                leakRegion,
                confidence,
                "PENDING",
                estimatedEmissionKgPerHour,
                emissionUncertaintyKgPerHour,
                quantDetail,
                frames
        );
        return alarmDao.save(alarm);
    }

    public AlarmReview reviewAlarm(Long alarmId, Long userId, boolean correct, String comment) {
        AlarmRecord alarm = alarmDao.findById(alarmId);
        if (alarm == null) {
            throw new IllegalArgumentException("报警记录不存在");
        }
        String newStatus = correct ? "CONFIRMED" : "REJECTED";
        alarm.setStatus(newStatus);
        alarmDao.update(alarm);

        String now = LocalDateTime.now().format(FMT);
        AlarmReview review = new AlarmReview(null, userId, alarmId, correct, comment, now);
        return reviewDao.save(review);
    }

    public Map<String, Object> getRealtimeMockPayload() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("timestamp", LocalDateTime.now().format(FMT));
        result.put("device", "USB-CAM-01");
        result.put("streamUrl", "/mock/video/live");

        Map<String, Object> bbox = new LinkedHashMap<>();
        bbox.put("x", 180);
        bbox.put("y", 130);
        bbox.put("w", 96);
        bbox.put("h", 72);

        Map<String, Object> detection = new LinkedHashMap<>();
        detection.put("label", "gas_leak");
        detection.put("confidence", 0.88);
        detection.put("bbox", bbox);

        result.put("detections", List.of(detection));
        return result;
    }
}
