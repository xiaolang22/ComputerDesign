package com.computerdesign.app.controller;

import com.computerdesign.app.dto.ApiResponse;
import com.computerdesign.app.dto.ReviewRequest;
import com.computerdesign.app.model.AlarmRecord;
import com.computerdesign.app.model.AlarmReview;
import com.computerdesign.app.service.CoreService;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alarms")
public class AlarmController {

    private final CoreService coreService;

    public AlarmController(CoreService coreService) {
        this.coreService = coreService;
    }

    @GetMapping
    public ApiResponse<List<AlarmRecord>> listAlarms() {
        return ApiResponse.ok("获取报警记录成功", coreService.listAlarms());
    }

    @PostMapping("/mock")
    public ApiResponse<AlarmRecord> createMockAlarm(@RequestParam(defaultValue = "1") Long userId) {
        return ApiResponse.ok("模拟报警生成成功", coreService.createMockAlarm(userId));
    }

    @PostMapping("/{alarmId}/review")
    public ApiResponse<AlarmReview> reviewAlarm(
            @PathVariable Long alarmId,
            @Valid @RequestBody ReviewRequest request,
            BindingResult br
    ) {
        if (br.hasErrors()) {
            return ApiResponse.fail(br.getAllErrors().get(0).getDefaultMessage());
        }
        AlarmReview review = coreService.reviewAlarm(alarmId, request.userId(), request.correct(), request.comment());
        return ApiResponse.ok("人工核验已提交", review);
    }
}
