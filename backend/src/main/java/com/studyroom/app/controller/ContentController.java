package com.studyroom.app.controller;

import com.studyroom.app.dto.HelpFaqDto;
import com.studyroom.app.dto.RuleSectionDto;
import com.studyroom.app.service.AppContentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 帮助 FAQ 与预约规则等静态内容 API。 */
@RestController
@RequestMapping("/api/content")
public class ContentController {

    private final AppContentService appContentService;

    public ContentController(AppContentService appContentService) {
        this.appContentService = appContentService;
    }

    /** 帮助中心 FAQ 列表。 */
    @GetMapping("/help")
    public Map<String, List<HelpFaqDto>> help() {
        return Map.of("items", appContentService.listHelpFaqs());
    }

    /** 预约规则章节列表。 */
    @GetMapping("/rules")
    public Map<String, List<RuleSectionDto>> rules() {
        return Map.of("items", appContentService.listRuleSections());
    }
}
