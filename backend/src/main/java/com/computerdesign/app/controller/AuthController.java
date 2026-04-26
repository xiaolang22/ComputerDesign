package com.computerdesign.app.controller;

import com.computerdesign.app.dto.ApiResponse;
import com.computerdesign.app.dto.LoginRequest;
import com.computerdesign.app.dto.RegisterRequest;
import com.computerdesign.app.model.User;
import com.computerdesign.app.service.CoreService;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CoreService coreService;

    public AuthController(CoreService coreService) {
        this.coreService = coreService;
    }

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request, BindingResult br) {
        if (br.hasErrors()) {
            return ApiResponse.fail(br.getAllErrors().get(0).getDefaultMessage());
        }
        User user = coreService.register(request.username(), request.password());
        return ApiResponse.ok("注册成功", Map.of("userId", user.id(), "username", user.username()));
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest request, BindingResult br) {
        if (br.hasErrors()) {
            return ApiResponse.fail(br.getAllErrors().get(0).getDefaultMessage());
        }
        String token = coreService.login(request.username(), request.password());
        return ApiResponse.ok("登录成功", Map.of("token", token));
    }
}
