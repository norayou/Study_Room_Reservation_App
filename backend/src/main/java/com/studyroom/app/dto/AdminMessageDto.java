package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 管理后台消息列表项。 */
@Getter
@AllArgsConstructor
public class AdminMessageDto {
    private Long id;
    private Long userId;
    private String account;
    private String type;
    private String title;
    private String content;
    private String timeLabel;
    private Boolean isRead;
}
