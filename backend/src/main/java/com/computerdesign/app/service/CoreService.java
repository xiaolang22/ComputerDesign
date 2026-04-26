package com.computerdesign.app.service;

import com.computerdesign.app.model.AlarmRecord;
import com.computerdesign.app.model.AlarmReview;
import com.computerdesign.app.model.Device;
import com.computerdesign.app.model.User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class CoreService {

    private final AtomicLong userIdGen = new AtomicLong(1);
    private final AtomicLong alarmIdGen = new AtomicLong(1);
    private final AtomicLong reviewIdGen = new AtomicLong(1);

    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, Long> sessions = new ConcurrentHashMap<>();
    private final List<Device> devices = new ArrayList<>();
    private final List<AlarmRecord> alarms = new ArrayList<>();
    private final List<AlarmReview> reviews = new ArrayList<>();

    public CoreService() {
        devices.add(new Device(1L, "USB-CAM-01", "online"));
        devices.add(new Device(2L, "USB-CAM-02", "offline"));

        alarms.add(new AlarmRecord(
                alarmIdGen.getAndIncrement(),
                LocalDateTime.now().minusMinutes(2),
                1L,
                "USB-CAM-01",
                9321L,
                "clips/alarm-9321.mp4",
                "x:220,y:180,w:80,h:60",
                0.91,
                "PENDING"
        ));
    }

    public User register(String username, String password) {
        if (users.containsKey(username)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User(userIdGen.getAndIncrement(), username, password);
        users.put(username, user);
        return user;
    }

    public String login(String username, String password) {
        User user = users.get(username);
        if (user == null || !user.password().equals(password)) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.id());
        return token;
    }

    public List<Device> listDevices() {
        return List.copyOf(devices);
    }

    public List<AlarmRecord> listAlarms() {
        return List.copyOf(alarms);
    }

    public AlarmRecord createMockAlarm(Long userId) {
        AlarmRecord alarm = new AlarmRecord(
                alarmIdGen.getAndIncrement(),
                LocalDateTime.now(),
                userId,
                "USB-CAM-01",
                10000L + alarmIdGen.get(),
                "clips/mock.mp4",
                "x:120,y:95,w:70,h:55",
                0.87,
                "PENDING"
        );
        alarms.add(alarm);
        return alarm;
    }

    public AlarmReview reviewAlarm(Long alarmId, Long userId, boolean correct, String comment) {
        boolean exists = alarms.stream().anyMatch(a -> a.id().equals(alarmId));
        if (!exists) {
            throw new IllegalArgumentException("报警记录不存在");
        }

        AlarmReview review = new AlarmReview(
                reviewIdGen.getAndIncrement(),
                userId,
                alarmId,
                correct,
                comment,
                LocalDateTime.now()
        );
        reviews.add(review);
        return review;
    }

    public Map<String, Object> getRealtimeMockPayload() {
        return Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "device", "USB-CAM-01",
                "streamUrl", "/mock/video/live",
                "detections", List.of(
                        Map.of(
                                "label", "gas_leak",
                                "confidence", 0.88,
                                "bbox", Map.of("x", 180, "y", 130, "w", 96, "h", 72)
                        )
                )
        );
    }
}
