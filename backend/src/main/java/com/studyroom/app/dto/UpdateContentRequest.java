package com.studyroom.app.dto;

import lombok.Getter;
import lombok.Setter;

/** 管理后台更新帮助/规则内容请求体。 */
@Getter
@Setter
public class UpdateContentRequest {
    private String category;
    private String sectionTitle;
    private String title;
    private String body;
    private Integer sortOrder;
    private String styleKey;
}
