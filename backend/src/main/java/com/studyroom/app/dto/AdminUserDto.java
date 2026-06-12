package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 管理后台用户列表项。 */
@Getter
@AllArgsConstructor
public class AdminUserDto {
    private Long id;
    private String account;
    private String displayName;
    private String role;
    private String createdAt;
}
