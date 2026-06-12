package com.studyroom.app.api;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 静态内容 REST 接口：帮助 FAQ、预约规则等（无需登录）。 */
public final class ContentApi {

    private ContentApi() {}

    /** 帮助中心 FAQ 列表，每项为 [category, question, answer]。 */
    public static List<String[]> listHelpFaqs() throws Exception {
        JSONObject res = ApiClient.get("/content/help", null);
        JSONArray items = res.optJSONArray("items");
        List<String[]> faqs = new ArrayList<>();
        if (items == null) {
            return faqs;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            faqs.add(new String[]{
                    item.optString("category"),
                    item.optString("question"),
                    item.optString("answer")
            });
        }
        return faqs;
    }

    /** 预约规则分区列表（标题、样式、条目）。 */
    public static List<RuleSectionData> listRuleSections() throws Exception {
        JSONObject res = ApiClient.get("/content/rules", null);
        JSONArray items = res.optJSONArray("items");
        List<RuleSectionData> sections = new ArrayList<>();
        if (items == null) {
            return sections;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            JSONArray lines = item.optJSONArray("items");
            List<String> ruleItems = new ArrayList<>();
            if (lines != null) {
                for (int j = 0; j < lines.length(); j++) {
                    ruleItems.add(lines.getString(j));
                }
            }
            sections.add(new RuleSectionData(
                    item.optString("title"),
                    item.optString("styleKey"),
                    ruleItems
            ));
        }
        return sections;
    }

    /** 服务端返回的规则分区 DTO（标题、样式 key、条目列表）。 */
    public static final class RuleSectionData {
        public final String title;
        public final String styleKey;
        public final List<String> items;

        public RuleSectionData(String title, String styleKey, List<String> items) {
            this.title = title;
            this.styleKey = styleKey;
            this.items = items;
        }
    }
}
