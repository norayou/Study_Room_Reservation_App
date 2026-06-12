package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 注册请求体。 */
@Getter
@Setter
public class RegisterRequest {
    /** 登录账号，6–64 位。 */
    @NotBlank
    @Size(min = 6, max = 64)
    private String account;
    /** 用户昵称，展示在客户端「我的」页。 */
    @NotBlank
    @Size(min = 2, max = 32)
    private String displayName;
    @NotBlank
    @Size(min = 6, max = 64)
    private String password;
}
