package com.computerdesign.app.model;

import java.time.LocalDateTime;

public record AlarmReview(
        Long id,
        Long userId,
        Long alarmId,
        boolean correct,
        String comment,
        LocalDateTime reviewedAt
) {
}
