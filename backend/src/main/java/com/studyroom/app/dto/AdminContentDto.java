package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 管理后台帮助/规则内容条目。 */
@Getter
@AllArgsConstructor
public class AdminContentDto {
    private Long id;
    private String category;
    private String sectionTitle;
    private String title;
    private String body;
    private Integer sortOrder;
    private String styleKey;
}
