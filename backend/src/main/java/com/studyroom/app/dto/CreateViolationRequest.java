package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 管理后台创建违规记录请求体。 */
@Getter
@Setter
public class CreateViolationRequest {
    @NotNull
    private Long userId;
    @NotBlank
    private String type;
    @NotBlank
    private String description;
    @NotBlank
    private String date;
    @NotBlank
    private String time;
    @NotBlank
    private String penalty;
    private String status = "pending";
}
