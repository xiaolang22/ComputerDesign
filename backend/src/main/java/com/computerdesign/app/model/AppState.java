package com.computerdesign.app.model;

import java.util.ArrayList;
import java.util.List;

public class AppState {
    private long userIdSeq = 1L;
    private long alarmIdSeq = 1L;
    private long reviewIdSeq = 1L;
    private List<User> users = new ArrayList<>();
    private List<Device> devices = new ArrayList<>();
    private List<AlarmRecord> alarms = new ArrayList<>();
    private List<AlarmReview> reviews = new ArrayList<>();

    public long getUserIdSeq() {
        return userIdSeq;
    }

    public void setUserIdSeq(long userIdSeq) {
        this.userIdSeq = userIdSeq;
    }

    public long getAlarmIdSeq() {
        return alarmIdSeq;
    }

    public void setAlarmIdSeq(long alarmIdSeq) {
        this.alarmIdSeq = alarmIdSeq;
    }

    public long getReviewIdSeq() {
        return reviewIdSeq;
    }

    public void setReviewIdSeq(long reviewIdSeq) {
        this.reviewIdSeq = reviewIdSeq;
    }

    public List<User> getUsers() {
        return users;
    }

    public void setUsers(List<User> users) {
        this.users = users;
    }

    public List<Device> getDevices() {
        return devices;
    }

    public void setDevices(List<Device> devices) {
        this.devices = devices;
    }

    public List<AlarmRecord> getAlarms() {
        return alarms;
    }

    public void setAlarms(List<AlarmRecord> alarms) {
        this.alarms = alarms;
    }

    public List<AlarmReview> getReviews() {
        return reviews;
    }

    public void setReviews(List<AlarmReview> reviews) {
        this.reviews = reviews;
    }
}
