package com.studyroom.app.dto;

import lombok.Builder;
import lombok.Getter;

/** 用户站内消息 API 响应。 */
@Getter
@Builder
public class MessageDto {
    private Long id;
    private String type;
    private String title;
    private String content;
    private String time;
    private Boolean isRead;
    private String eventKey;
    private String payload;
}
