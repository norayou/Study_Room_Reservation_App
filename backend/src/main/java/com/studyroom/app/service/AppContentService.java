package com.studyroom.app.service;

import com.studyroom.app.dto.AdminContentDto;
import com.studyroom.app.dto.CreateContentRequest;
import com.studyroom.app.dto.HelpFaqDto;
import com.studyroom.app.dto.RuleSectionDto;
import com.studyroom.app.dto.UpdateContentRequest;
import com.studyroom.app.entity.AppContent;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.AppContentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 帮助 FAQ、预约规则等 App 静态内容的读写。 */
@Service
public class AppContentService {

    private final AppContentRepository appContentRepository;

    public AppContentService(AppContentRepository appContentRepository) {
        this.appContentRepository = appContentRepository;
    }

    /** 管理端：按 id 查询单条内容。 */
    public AdminContentDto getById(Long id) {
        return appContentRepository.findById(id)
                .map(this::toAdminDto)
                .orElseThrow(() -> new BusinessException("内容不存在"));
    }

    /** 管理端：全部静态内容（按分类与排序）。 */
    public List<AdminContentDto> listAll() {
        return appContentRepository.findAll().stream()
                .sorted((a, b) -> {
                    int c = a.getCategory().compareTo(b.getCategory());
                    if (c != 0) return c;
                    c = Integer.compare(a.getSortOrder(), b.getSortOrder());
                    if (c != 0) return c;
                    return Long.compare(a.getId(), b.getId());
                })
                .map(this::toAdminDto)
                .toList();
    }

    /** 管理端：按 category 筛选内容。 */
    public List<AdminContentDto> listByCategory(String category) {
        return appContentRepository.findByCategoryOrderBySortOrderAscIdAsc(category).stream()
                .map(this::toAdminDto)
                .toList();
    }

    /** 已有规则区块名称（rules_header 的 sectionTitle），供规则条目下拉选择。 */
    public List<String> listRuleSectionTitles() {
        return appContentRepository.findByCategoryOrderBySortOrderAscIdAsc("rules_header").stream()
                .map(AppContent::getSectionTitle)
                .filter(title -> title != null && !title.isBlank())
                .distinct()
                .toList();
    }

    /** 已有帮助分组名称（help_header 的 sectionTitle），供 FAQ 下拉选择。 */
    public List<String> listHelpSectionTitles() {
        return appContentRepository.findByCategoryOrderBySortOrderAscIdAsc("help_header").stream()
                .map(AppContent::getSectionTitle)
                .filter(title -> title != null && !title.isBlank())
                .distinct()
                .toList();
    }

    /** 客户端帮助页 FAQ 列表（category=help）。 */
    public List<HelpFaqDto> listHelpFaqs() {
        return appContentRepository.findByCategoryOrderBySortOrderAscIdAsc("help").stream()
                .map(c -> new HelpFaqDto(c.getSectionTitle(), c.getTitle(), c.getBody()))
                .toList();
    }

    /** 客户端规则页章节列表（按 sectionTitle 分组）。 */
    public List<RuleSectionDto> listRuleSections() {
        List<AppContent> headers = appContentRepository
                .findByCategoryOrderBySortOrderAscIdAsc("rules_header");
        List<AppContent> items = appContentRepository
                .findByCategoryOrderBySortOrderAscIdAsc("rules");
        List<RuleSectionDto> sections = new ArrayList<>();
        Map<String, Boolean> coveredSections = new LinkedHashMap<>();

        for (AppContent header : headers) {
            String sectionTitle = header.getSectionTitle();
            if (sectionTitle == null || sectionTitle.isBlank()) {
                continue;
            }
            coveredSections.put(sectionTitle, true);
            List<String> lines = items.stream()
                    .filter(i -> sectionTitle.equals(i.getSectionTitle()))
                    .map(AppContent::getBody)
                    .toList();
            sections.add(new RuleSectionDto(
                    sectionTitle,
                    header.getStyleKey(),
                    lines
            ));
        }

        // 仅有 rules 条目、缺少 rules_header 时仍展示（避免后台新增规则 App 看不到）
        Map<String, List<String>> orphanBySection = new LinkedHashMap<>();
        for (AppContent item : items) {
            String sectionTitle = item.getSectionTitle();
            if (sectionTitle == null || sectionTitle.isBlank()) {
                sectionTitle = "其他规则";
            }
            if (coveredSections.containsKey(sectionTitle)) {
                continue;
            }
            orphanBySection.computeIfAbsent(sectionTitle, k -> new ArrayList<>()).add(item.getBody());
        }
        for (Map.Entry<String, List<String>> entry : orphanBySection.entrySet()) {
            sections.add(new RuleSectionDto(entry.getKey(), "blue", entry.getValue()));
        }
        return sections;
    }

    /** 管理端：新增帮助/规则等内容条目。 */
    @Transactional
    public AdminContentDto create(CreateContentRequest request) {
        String category = request.getCategory().trim();
        if ("help".equals(category)) {
            validateHelpItemSection(request.getSectionTitle());
        }
        if ("help_header".equals(category)) {
            ensureHelpHeaderFields(request);
        }
        if ("rules".equals(category)) {
            validateRuleItemSection(request.getSectionTitle());
        }
        if ("rules_header".equals(category)) {
            ensureRuleHeaderFields(request);
        }
        AppContent content = new AppContent();
        applyCreate(content, request);
        appContentRepository.save(content);
        return toAdminDto(content);
    }

    /** 管理端：更新指定内容条目。 */
    @Transactional
    public AdminContentDto update(Long id, UpdateContentRequest request) {
        AppContent content = appContentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("内容不存在"));
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            content.setCategory(request.getCategory().trim());
        }
        if (request.getSectionTitle() != null) {
            content.setSectionTitle(blankToNull(request.getSectionTitle()));
        }
        if (request.getTitle() != null) {
            content.setTitle(blankToNull(request.getTitle()));
        }
        if (request.getBody() != null && !request.getBody().isBlank()) {
            content.setBody(request.getBody().trim());
        }
        if (request.getSortOrder() != null) {
            content.setSortOrder(request.getSortOrder());
        }
        if (request.getStyleKey() != null) {
            content.setStyleKey(blankToNull(request.getStyleKey()));
        }
        String category = content.getCategory();
        if ("help".equals(category) && request.getSectionTitle() != null) {
            validateHelpItemSection(request.getSectionTitle());
        }
        if ("help_header".equals(category) && request.getSectionTitle() != null) {
            String section = request.getSectionTitle().trim();
            if (section.isEmpty()) {
                throw new BusinessException("分组名称不能为空");
            }
            content.setSectionTitle(section);
            if (request.getBody() == null || request.getBody().isBlank()) {
                content.setBody(section);
            }
        }
        if ("rules".equals(category) && request.getSectionTitle() != null) {
            validateRuleItemSection(request.getSectionTitle());
        }
        if ("rules_header".equals(category) && request.getSectionTitle() != null) {
            String section = request.getSectionTitle().trim();
            if (section.isEmpty()) {
                throw new BusinessException("区块名称不能为空");
            }
            content.setSectionTitle(section);
            if (request.getBody() == null || request.getBody().isBlank()) {
                content.setBody(section);
            }
        }
        appContentRepository.save(content);
        return toAdminDto(content);
    }

    /** 管理端：删除指定内容条目。 */
    @Transactional
    public void delete(Long id) {
        if (!appContentRepository.existsById(id)) {
            throw new BusinessException("内容不存在");
        }
        appContentRepository.deleteById(id);
    }

    /** 将创建请求字段写入 AppContent 实体。 */
    private void applyCreate(AppContent content, CreateContentRequest request) {
        content.setCategory(request.getCategory().trim());
        content.setSectionTitle(blankToNull(request.getSectionTitle()));
        content.setTitle(blankToNull(request.getTitle()));
        String body = request.getBody();
        if (body == null || body.isBlank()) {
            if ("rules_header".equals(request.getCategory()) || "help_header".equals(request.getCategory())) {
                body = request.getSectionTitle();
            } else {
                throw new BusinessException("正文不能为空");
            }
        }
        content.setBody(body.trim());
        content.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        content.setStyleKey(blankToNull(request.getStyleKey()));
    }

    private void ensureHelpHeaderFields(CreateContentRequest request) {
        if (request.getSectionTitle() == null || request.getSectionTitle().isBlank()) {
            throw new BusinessException("分组名称不能为空");
        }
        String section = request.getSectionTitle().trim();
        boolean exists = appContentRepository.findByCategoryOrderBySortOrderAscIdAsc("help_header").stream()
                .anyMatch(h -> section.equals(h.getSectionTitle()));
        if (exists) {
            throw new BusinessException("该分组名称已存在");
        }
        if (request.getBody() == null || request.getBody().isBlank()) {
            request.setBody(section);
        }
    }

    private void validateHelpItemSection(String sectionTitle) {
        if (sectionTitle == null || sectionTitle.isBlank()) {
            throw new BusinessException("请选择所属分组");
        }
        String section = sectionTitle.trim();
        boolean exists = listHelpSectionTitles().contains(section);
        if (!exists) {
            throw new BusinessException("所选分组不存在，请先在上方新增帮助分组");
        }
    }

    private void ensureRuleHeaderFields(CreateContentRequest request) {
        if (request.getSectionTitle() == null || request.getSectionTitle().isBlank()) {
            throw new BusinessException("区块名称不能为空");
        }
        if (request.getStyleKey() == null || request.getStyleKey().isBlank()) {
            throw new BusinessException("请选择区块样式");
        }
        String section = request.getSectionTitle().trim();
        boolean exists = appContentRepository.findByCategoryOrderBySortOrderAscIdAsc("rules_header").stream()
                .anyMatch(h -> section.equals(h.getSectionTitle()));
        if (exists) {
            throw new BusinessException("该区块名称已存在");
        }
        if (request.getBody() == null || request.getBody().isBlank()) {
            request.setBody(section);
        }
    }

    private void validateRuleItemSection(String sectionTitle) {
        if (sectionTitle == null || sectionTitle.isBlank()) {
            throw new BusinessException("请选择所属区块");
        }
        String section = sectionTitle.trim();
        boolean exists = listRuleSectionTitles().contains(section);
        if (!exists) {
            throw new BusinessException("所选区块不存在，请先在上方新增规则区块");
        }
    }

    /** 空白字符串转为 null，便于可选字段入库。 */
    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** AppContent 实体转管理端 DTO。 */
    private AdminContentDto toAdminDto(AppContent content) {
        return new AdminContentDto(
                content.getId(),
                content.getCategory(),
                content.getSectionTitle(),
                content.getTitle(),
                content.getBody(),
                content.getSortOrder(),
                content.getStyleKey()
        );
    }
}
