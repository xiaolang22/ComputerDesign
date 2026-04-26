package com.computerdesign.app.dto;

import jakarta.validation.constraints.NotNull;

public record ReviewRequest(
        @NotNull(message = "用户ID不能为空") Long userId,
        @NotNull(message = "核验结果不能为空") Boolean correct,
        String comment
) {
}
