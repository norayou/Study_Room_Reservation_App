package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 管理后台创建帮助/规则内容请求体。 */
@Getter
@Setter
public class CreateContentRequest {
    @NotBlank
    private String category;
    private String sectionTitle;
    private String title;
    @NotBlank
    private String body;
    private Integer sortOrder;
    private String styleKey;
}
