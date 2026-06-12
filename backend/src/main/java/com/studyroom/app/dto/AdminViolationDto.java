package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 管理后台违规记录列表项。 */
@Getter
@AllArgsConstructor
public class AdminViolationDto {
    private Long id;
    private Long userId;
    private String userAccount;
    private String type;
    private String description;
    private String date;
    private String time;
    private String penalty;
    private String status;
}
