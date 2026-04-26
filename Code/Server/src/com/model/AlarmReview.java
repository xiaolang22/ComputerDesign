package com.model;

public class AlarmReview {
    private Long id;
    private Long userId;
    private Long alarmId;
    private boolean correct;
    private String comment;
    private String reviewedAt;

    public AlarmReview() {}

    public AlarmReview(Long id, Long userId, Long alarmId, boolean correct,
                       String comment, String reviewedAt) {
        this.id = id;
        this.userId = userId;
        this.alarmId = alarmId;
        this.correct = correct;
        this.comment = comment;
        this.reviewedAt = reviewedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getAlarmId() { return alarmId; }
    public void setAlarmId(Long alarmId) { this.alarmId = alarmId; }
    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(String reviewedAt) { this.reviewedAt = reviewedAt; }
}
