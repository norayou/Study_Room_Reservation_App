package com.studyroom.app.config;

import com.studyroom.app.entity.AppContent;
import com.studyroom.app.entity.StudyRoom;
import com.studyroom.app.repository.AppContentRepository;
import com.studyroom.app.repository.StudyRoomRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 首次启动时写入帮助 FAQ 与预约规则内容。 */
@Configuration
public class AppContentInitializer {

    /** 库空时写入帮助 FAQ 与预约规则种子数据。 */
    @Bean
    CommandLineRunner seedAppContent(AppContentRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            seedHelp(repository);
            seedRules(repository);
        };
    }

    /** 旧库仅有 help 条目、无 help_header 时，按 FAQ 分组名补充分组记录。 */
    @Bean
    CommandLineRunner backfillHelpHeaders(AppContentRepository repository) {
        return args -> {
            if (!repository.findByCategoryOrderBySortOrderAscIdAsc("help_header").isEmpty()) {
                return;
            }
            Set<String> sections = new LinkedHashSet<>();
            for (AppContent item : repository.findByCategoryOrderBySortOrderAscIdAsc("help")) {
                String section = item.getSectionTitle();
                if (section != null && !section.isBlank()) {
                    sections.add(section.trim());
                }
            }
            int order = 0;
            for (String section : sections) {
                saveHelpHeader(repository, order++, section);
            }
        };
    }

    /** 将排序靠前的三间自习室标记为热门。 */
    @Bean
    CommandLineRunner backfillHotRooms(StudyRoomRepository repository) {
        return args -> {
            List<StudyRoom> rooms = repository.findAll().stream()
                    .sorted(Comparator.comparing(StudyRoom::getId))
                    .toList();
            for (int i = 0; i < rooms.size(); i++) {
                StudyRoom room = rooms.get(i);
                boolean shouldHot = i < 3;
                if (!Boolean.TRUE.equals(room.getIsHot()) && shouldHot) {
                    room.setIsHot(true);
                    repository.save(room);
                }
            }
        };
    }

    /** 写入帮助中心分组与 FAQ 条目（help_header / help）。 */
    private static void seedHelp(AppContentRepository repository) {
        saveHelpHeader(repository, 0, "预约相关");
        saveHelpHeader(repository, 1, "签到相关");
        saveHelpHeader(repository, 2, "违规相关");
        saveHelpHeader(repository, 3, "其他问题");

        String[][] faqs = {
                {"预约相关", "如何预约自习室座位？", "进入自习室列表，选择自习室，点击「立即预约」，选择日期、时段和座位后提交。"},
                {"预约相关", "每天可以预约几次？", "每位用户每天最多可以预约3个时段。"},
                {"预约相关", "可以预约明天的座位吗？", "可以，系统支持未来7天内的预约。"},
                {"签到相关", "必须在什么时间签到？", "需在预约开始时间后15分钟内完成签到。"},
                {"签到相关", "忘记签到会怎样？", "超时未签到将自动取消预约并记录违规。"},
                {"签到相关", "可以延长使用时间吗？", "若后续时段无人预约，可申请延长。"},
                {"违规相关", "什么情况会被记录违规？", "未按时签到、恶意占座、未及时释放座位等。"},
                {"违规相关", "违规后会有什么影响？", "累计违规3次将被禁止预约1天。"},
                {"其他问题", "如何取消预约？", "在「我的订单」中取消待签到订单。"},
                {"其他问题", "网络不好时可以使用吗？", "预约、签到需联网，请确保后端服务可用。"},
        };
        int order = 0;
        for (String[] faq : faqs) {
            AppContent content = new AppContent();
            content.setCategory("help");
            content.setSectionTitle(faq[0]);
            content.setTitle(faq[1]);
            content.setBody(faq[2]);
            content.setSortOrder(order++);
            repository.save(content);
        }
    }

    /** 写入预约规则页标题与条目（rules_header / rules）。 */
    private static void seedRules(AppContentRepository repository) {
        saveRuleHeader(repository, 0, "预约规则", "blue");
        saveRuleItem(repository, 1, "预约规则", "每位用户每天最多可预约3个时段");
        saveRuleItem(repository, 2, "预约规则", "预约需提前选择日期和时段");
        saveRuleItem(repository, 3, "预约规则", "同一时间段不可重复预约");
        saveRuleItem(repository, 4, "预约规则", "不可预约已过期的时段");
        saveRuleItem(repository, 5, "预约规则", "时段未结束且有空位时，可随时预约（含时段进行中）");
        saveRuleItem(repository, 6, "预约规则", "预约成功后将收到通知提醒");

        saveRuleHeader(repository, 10, "签到规则", "orange");
        saveRuleItem(repository, 11, "签到规则", "时段开始前预约：请在时段正式开始前15分钟内签到");
        saveRuleItem(repository, 12, "签到规则", "时段进行中预约：请在预约成功后15分钟内签到");
        saveRuleItem(repository, 13, "签到规则", "超时未签到将自动取消预约并释放座位");
        saveRuleItem(repository, 14, "签到规则", "签到后座位状态变为使用中");
        saveRuleItem(repository, 15, "签到规则", "使用过程中可申请延长时段");
        saveRuleItem(repository, 16, "签到规则", "使用结束后需主动释放座位");

        saveRuleHeader(repository, 20, "违规处罚", "red");
        saveRuleItem(repository, 21, "违规处罚", "未按时签到记录1次违规");
        saveRuleItem(repository, 22, "违规处罚", "恶意占座记录1次违规");
        saveRuleItem(repository, 23, "违规处罚", "未及时释放座位记录1次违规");
        saveRuleItem(repository, 24, "违规处罚", "累计违规3次禁止预约1天");
        saveRuleItem(repository, 25, "违规处罚", "违规记录将影响信用分");

        saveRuleHeader(repository, 30, "温馨提示", "green");
        saveRuleItem(repository, 31, "温馨提示", "合理规划学习时间，按需预约");
        saveRuleItem(repository, 32, "温馨提示", "提前5-10分钟到达自习室");
        saveRuleItem(repository, 33, "温馨提示", "保持自习室安静整洁");
        saveRuleItem(repository, 34, "温馨提示", "使用结束后及时释放座位");
        saveRuleItem(repository, 35, "温馨提示", "遵守规则，维护良好信用");
    }

    /** 保存帮助中心分组名称。 */
    private static void saveHelpHeader(AppContentRepository repository, int order, String name) {
        AppContent content = new AppContent();
        content.setCategory("help_header");
        content.setSectionTitle(name);
        content.setBody(name);
        content.setSortOrder(order);
        repository.save(content);
    }

    /** 保存规则分区标题（带 styleKey 配色）。 */
    private static void saveRuleHeader(AppContentRepository repository, int order, String title, String style) {
        AppContent content = new AppContent();
        content.setCategory("rules_header");
        content.setSectionTitle(title);
        content.setBody(title);
        content.setSortOrder(order);
        content.setStyleKey(style);
        repository.save(content);
    }

    /** 保存规则分区下的一条正文。 */
    private static void saveRuleItem(AppContentRepository repository, int order, String section, String body) {
        AppContent content = new AppContent();
        content.setCategory("rules");
        content.setSectionTitle(section);
        content.setBody(body);
        content.setSortOrder(order);
        repository.save(content);
    }
}
