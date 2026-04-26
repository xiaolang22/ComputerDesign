package com.computerdesign.app.controller;

import com.computerdesign.app.dto.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/open/miniprogram")
public class MiniProgramController {

    @GetMapping("/latest-alert")
    public ApiResponse<Map<String, Object>> latestAlert() {
        return ApiResponse.ok("获取最新预警成功", Map.of(
                "id", 1,
                "deviceName", "USB-CAM-01",
                "confidence", 0.91,
                "level", "HIGH",
                "message", "检测到疑似气体泄漏，请立即核查",
                "alarmTime", LocalDateTime.now().toString()
        ));
    }

    @PostMapping("/pair")
    public ApiResponse<Map<String, Object>> pair(@RequestBody Map<String, String> request) {
        String code = request.getOrDefault("code", "UNKNOWN");
        return ApiResponse.ok("配对请求已接收", Map.of(
                "code", code,
                "pairingStatus", "PENDING_CONFIRM",
                "hint", "请在Web端确认该小程序账号的设备访问权限"
        ));
    }
}
