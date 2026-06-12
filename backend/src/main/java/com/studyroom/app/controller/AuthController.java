package com.studyroom.app.controller;

import com.studyroom.app.dto.AuthResponse;
import com.studyroom.app.dto.LoginRequest;
import com.studyroom.app.dto.RegisterRequest;
import com.studyroom.app.service.AuthService;
import com.studyroom.app.service.UserDataService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 用户注册与登录，成功后签发 JWT。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserDataService userDataService;

    public AuthController(AuthService authService, UserDataService userDataService) {
        this.authService = authService;
        this.userDataService = userDataService;
    }

    @PostMapping("/register")
    /** 注册新用户并签发 JWT；顺带清理该账号历史演示数据。 */
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        userDataService.cleanupLegacyDemoData(response.getUserId());
        return response;
    }

    @PostMapping("/login")
    /** 账号密码登录，返回 JWT。 */
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        userDataService.cleanupLegacyDemoData(response.getUserId());
        return response;
    }

    @PostMapping("/refresh")
    /** 使用当前有效 JWT 换取新 Access Token。 */
    public AuthResponse refresh() {
        return authService.refresh();
    }
}
