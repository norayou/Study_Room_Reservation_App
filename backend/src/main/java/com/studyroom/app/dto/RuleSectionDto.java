package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** 预约规则页面中的一个分区（标题 + 条目列表）。 */
@Getter
@AllArgsConstructor
public class RuleSectionDto {
    private String title;
    private String styleKey;
    private List<String> items;
}
