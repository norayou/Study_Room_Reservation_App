package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 登录/注册成功响应，包含 JWT 与用户基本信息。 */
@Getter
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private Long userId;
    private String account;
    private String displayName;
    private String role;
}
