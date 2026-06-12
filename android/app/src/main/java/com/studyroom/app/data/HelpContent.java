package com.studyroom.app.data;

import com.studyroom.app.util.AppSettingsManager;

import java.util.ArrayList;
import java.util.List;

/** 帮助 FAQ 本地兜底数据，网络不可用时由 {@link com.studyroom.app.ui.HelpActivity} 使用。 */
public final class HelpContent {
    private static final String[][] FAQ_KEYS = {
            {"help.cat.booking", "help.faq1.q", "help.faq1.a"},
            {"help.cat.booking", "help.faq2.q", "help.faq2.a"},
            {"help.cat.booking", "help.faq3.q", "help.faq3.a"},
            {"help.cat.checkIn", "help.faq4.q", "help.faq4.a"},
            {"help.cat.checkIn", "help.faq5.q", "help.faq5.a"},
            {"help.cat.checkIn", "help.faq6.q", "help.faq6.a"},
            {"help.cat.violations", "help.faq7.q", "help.faq7.a"},
            {"help.cat.violations", "help.faq8.q", "help.faq8.a"},
            {"help.cat.other", "help.faq9.q", "help.faq9.a"},
            {"help.cat.other", "help.faq10.q", "help.faq10.a"},
    };

    private HelpContent() {}

    /** 按当前语言从 i18n 键展开为 [分类, 问题, 答案] 三元组列表。 */
    public static List<String[]> getFaqs() {
        AppSettingsManager settings = AppSettingsManager.get();
        List<String[]> faqs = new ArrayList<>(FAQ_KEYS.length);
        for (String[] keys : FAQ_KEYS) {
            faqs.add(new String[]{
                    settings.t(keys[0]),
                    settings.t(keys[1]),
                    settings.t(keys[2]),
            });
        }
        return faqs;
    }
}
