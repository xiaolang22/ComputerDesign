package com.computerdesign.app.model;

import java.time.LocalDateTime;

public record AlarmRecord(
        Long id,
        LocalDateTime alarmTime,
        Long userId,
        String deviceName,
        Long frameNo,
        String clipPath,
        String leakRegion,
        double confidence,
        String status
) {
}
