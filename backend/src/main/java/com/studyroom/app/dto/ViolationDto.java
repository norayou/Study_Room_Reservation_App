package com.studyroom.app.dto;

import lombok.Builder;
import lombok.Getter;

/** 用户违规记录 API 响应。 */
@Getter
@Builder
public class ViolationDto {
    private Long id;
    private String type;
    private String description;
    private String date;
    private String time;
    private String penalty;
    private String status;
    private String typeKey;
    private String payload;
}
