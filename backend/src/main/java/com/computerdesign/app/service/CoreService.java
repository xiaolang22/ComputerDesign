package com.computerdesign.app.service;

import com.computerdesign.app.model.AppState;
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

@Service
public class CoreService {

    private final StateStore stateStore;

    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, Long> sessions = new ConcurrentHashMap<>();
    private final List<Device> devices = new ArrayList<>();
    private final List<AlarmRecord> alarms = new ArrayList<>();
    private final List<AlarmReview> reviews = new ArrayList<>();
    private long userIdSeq = 1L;
    private long alarmIdSeq = 1L;
    private long frameIdSeq = 9000L;
    private long reviewIdSeq = 1L;

    public CoreService(StateStore stateStore) {
        this.stateStore = stateStore;
        AppState state = stateStore.load();
        if (state == null) {
            seedDefaults();
            persist();
        } else {
            userIdSeq = state.getUserIdSeq();
            alarmIdSeq = state.getAlarmIdSeq();
            reviewIdSeq = state.getReviewIdSeq();
            devices.addAll(state.getDevices());
            alarms.addAll(state.getAlarms());
            reviews.addAll(state.getReviews());
            frameIdSeq = 9000L + alarms.size();
            state.getUsers().forEach(user -> users.put(user.username(), user));
        }
    }

    private void seedDefaults() {
        devices.add(new Device(1L, "USB-CAM-01", "online"));
        devices.add(new Device(2L, "USB-CAM-02", "offline"));

        alarms.add(new AlarmRecord(
                alarmIdSeq++,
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

    private synchronized void persist() {
        AppState state = new AppState();
        state.setUserIdSeq(userIdSeq);
        state.setAlarmIdSeq(alarmIdSeq);
        state.setReviewIdSeq(reviewIdSeq);
        state.setUsers(new ArrayList<>(users.values()));
        state.setDevices(new ArrayList<>(devices));
        state.setAlarms(new ArrayList<>(alarms));
        state.setReviews(new ArrayList<>(reviews));
        stateStore.save(state);
    }

    public synchronized User register(String username, String password) {
        if (users.containsKey(username)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User(userIdSeq++, username, password);
        users.put(username, user);
        persist();
        return user;
    }

    public synchronized String login(String username, String password) {
        User user = users.get(username);
        if (user == null || !user.password().equals(password)) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.id());
        return token;
    }

    public synchronized List<Device> listDevices() {
        return List.copyOf(devices);
    }

    public synchronized List<AlarmRecord> listAlarms() {
        return List.copyOf(alarms);
    }

    public synchronized AlarmRecord createMockAlarm(Long userId) {
        AlarmRecord alarm = new AlarmRecord(
                alarmIdSeq++,
                LocalDateTime.now(),
                userId,
                "USB-CAM-01",
            frameIdSeq++,
                "clips/mock.mp4",
                "x:120,y:95,w:70,h:55",
                0.87,
                "PENDING"
        );
        alarms.add(alarm);
        persist();
        return alarm;
    }

    public synchronized AlarmReview reviewAlarm(Long alarmId, Long userId, boolean correct, String comment) {
        boolean exists = alarms.stream().anyMatch(a -> a.id().equals(alarmId));
        if (!exists) {
            throw new IllegalArgumentException("报警记录不存在");
        }

        AlarmReview review = new AlarmReview(
                reviewIdSeq++,
                userId,
                alarmId,
                correct,
                comment,
                LocalDateTime.now()
        );
        reviews.add(review);
        persist();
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
