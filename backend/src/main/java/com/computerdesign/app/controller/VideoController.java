package com.computerdesign.app.controller;

import com.computerdesign.app.dto.ApiResponse;
import com.computerdesign.app.service.CoreService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/video")
public class VideoController {

    private final CoreService coreService;

    public VideoController(CoreService coreService) {
        this.coreService = coreService;
    }

    @GetMapping("/realtime")
    public ApiResponse<Map<String, Object>> realtimePayload() {
        return ApiResponse.ok("获取实时检测数据成功", coreService.getRealtimeMockPayload());
    }
}
