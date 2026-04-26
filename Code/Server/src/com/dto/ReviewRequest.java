package com.dto;

public class ReviewRequest {
    private Long userId;
    private boolean correct;
    private String comment;

    public ReviewRequest() {}

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
