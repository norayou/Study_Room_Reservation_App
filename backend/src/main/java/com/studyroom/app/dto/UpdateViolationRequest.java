package com.studyroom.app.dto;

import lombok.Getter;
import lombok.Setter;

/** 管理后台更新违规记录请求体。 */
@Getter
@Setter
public class UpdateViolationRequest {
    private String type;
    private String description;
    private String date;
    private String time;
    private String penalty;
    private String status;
}
