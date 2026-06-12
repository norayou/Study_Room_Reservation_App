package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 管理后台创建用户请求体。 */
@Getter
@Setter
public class CreateUserRequest {
    @NotBlank
    @Size(min = 6, max = 64)
    private String account;
    @NotBlank
    @Size(min = 2, max = 32)
    private String displayName;
    @NotBlank
    @Size(min = 6, max = 64)
    private String password;
    private String role = "USER";
}
