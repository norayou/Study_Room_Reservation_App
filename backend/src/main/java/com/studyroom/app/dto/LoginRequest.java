package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 登录请求体。 */
@Getter
@Setter
public class LoginRequest {
    /** 手机号或学号。 */
    @NotBlank
    private String account;
    @NotBlank
    private String password;
}
