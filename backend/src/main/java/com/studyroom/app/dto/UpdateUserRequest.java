package com.studyroom.app.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 管理后台更新用户请求体（字段均可选）。 */
@Getter
@Setter
public class UpdateUserRequest {
    @Size(min = 2, max = 32)
    private String displayName;
    private String role;
    @Size(min = 6, max = 64)
    private String password;
}
