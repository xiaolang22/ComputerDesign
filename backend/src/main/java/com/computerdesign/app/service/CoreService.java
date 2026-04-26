package com.computerdesign.app.service;

import com.computerdesign.app.model.AlarmRecord;
import com.computerdesign.app.model.AlarmReview;
import com.computerdesign.app.model.Device;
import com.computerdesign.app.model.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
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
    // key=alarmId, 用 Map 方便按 id 更新状态
    private final Map<Long, AlarmRecord> alarmMap = new ConcurrentHashMap<>();
    private final List<AlarmReview> reviews = new ArrayList<>();

    private final ObjectMapper jackson = new ObjectMapper();
    // 用户数据持久化到用户主目录下，避免每次重启数据丢失
    private final File usersFile = new File(System.getProperty("user.home"), ".gas-sentinel-users.json");

    public CoreService() {
        loadUsers();

        devices.add(new Device(1L, "USB-CAM-01", "online"));
        devices.add(new Device(2L, "USB-CAM-02", "offline"));

        AlarmRecord initAlarm = new AlarmRecord(
                alarmIdGen.getAndIncrement(),
                LocalDateTime.now().minusMinutes(2),
                1L,
                "USB-CAM-01",
                9321L,
                "clips/alarm-9321.mp4",
                "x:220,y:180,w:80,h:60",
                0.91,
                "PENDING"
        );
        alarmMap.put(initAlarm.id(), initAlarm);
    }

    // 从 JSON 文件恢复用户数据
    private void loadUsers() {
        if (!usersFile.exists()) return;
        try {
            List<UserRecord> records = jackson.readValue(usersFile, new TypeReference<>() {});
            long maxId = 0;
            for (UserRecord r : records) {
                users.put(r.username(), new User(r.id(), r.username(), r.password()));
                if (r.id() > maxId) maxId = r.id();
            }
            userIdGen.set(maxId + 1);
        } catch (IOException e) {
            System.err.println("[CoreService] 加载用户数据失败，将从空列表开始: " + e.getMessage());
        }
    }

    // 将用户数据持久化到 JSON 文件
    private synchronized void saveUsers() {
        List<UserRecord> records = users.values().stream()
                .map(u -> new UserRecord(u.id(), u.username(), u.password()))
                .toList();
        try {
            jackson.writeValue(usersFile, records);
        } catch (IOException e) {
            System.err.println("[CoreService] 保存用户数据失败: " + e.getMessage());
        }
    }

    // 仅用于序列化的内部 DTO
    private record UserRecord(Long id, String username, String password) {}

    public User register(String username, String password) {
        if (users.containsKey(username)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User(userIdGen.getAndIncrement(), username, password);
        users.put(username, user);
        saveUsers();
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
        return alarmMap.values().stream()
                .sorted((a, b) -> Long.compare(a.id(), b.id()))
                .toList();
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
        alarmMap.put(alarm.id(), alarm);
        return alarm;
    }

    public AlarmReview reviewAlarm(Long alarmId, Long userId, boolean correct, String comment) {
        AlarmRecord old = alarmMap.get(alarmId);
        if (old == null) {
            throw new IllegalArgumentException("报警记录不存在");
        }
        // 用新状态替换旧记录
        String newStatus = correct ? "CONFIRMED" : "REJECTED";
        AlarmRecord updated = new AlarmRecord(
                old.id(), old.alarmTime(), old.userId(), old.deviceName(),
                old.frameNo(), old.clipPath(), old.leakRegion(), old.confidence(), newStatus
        );
        alarmMap.put(alarmId, updated);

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
