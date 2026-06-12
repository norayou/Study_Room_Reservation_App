package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 帮助中心 FAQ 条目。 */
@Getter
@AllArgsConstructor
public class HelpFaqDto {
    private String category;
    private String question;
    private String answer;
}
