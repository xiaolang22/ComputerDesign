package com.computerdesign.app.controller;

import com.computerdesign.app.dto.ApiResponse;
import com.computerdesign.app.model.Device;
import com.computerdesign.app.service.CoreService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final CoreService coreService;

    public DeviceController(CoreService coreService) {
        this.coreService = coreService;
    }

    @GetMapping
    public ApiResponse<List<Device>> listDevices() {
        return ApiResponse.ok("获取设备列表成功", coreService.listDevices());
    }
}
