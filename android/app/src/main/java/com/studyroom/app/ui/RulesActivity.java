package com.studyroom.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.studyroom.app.R;
import com.studyroom.app.api.ContentApi;
import com.studyroom.app.ui.adapter.RuleSectionAdapter;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.AutoRefreshHelper;
import com.studyroom.app.util.InteractionEffects;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 预约规则说明页：展示预约/签到/违规等条款，支持后端动态内容与本地兜底。 */
public class RulesActivity extends BaseActivity {
    private LinearLayout llRuleSections;
    private SwipeRefreshLayout swipeRefresh;
    private AutoRefreshHelper autoRefresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rules);

        View btnBack = findViewById(R.id.btnBack);
        InteractionEffects.apply(btnBack);
        btnBack.setOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.tvRulesTitle)).setText(t("rules.title"));
        ((TextView) findViewById(R.id.tvRulesSubtitle)).setText(t("rules.subtitle"));
        ((TextView) findViewById(R.id.tvImportantTitle)).setText(t("rules.importantTitle"));
        ((TextView) findViewById(R.id.tvImportant1)).setText(t("rules.important1"));
        ((TextView) findViewById(R.id.tvImportant2)).setText(t("rules.important2"));
        ((TextView) findViewById(R.id.tvImportant3)).setText(t("rules.important3"));
        ((TextView) findViewById(R.id.tvImportant4)).setText(t("rules.important4"));

        llRuleSections = findViewById(R.id.llRuleSections);
        bindRuleSections(llRuleSections, buildLocalSections());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        swipeRefresh.setColorSchemeResources(R.color.orange_500);
        swipeRefresh.setOnRefreshListener(() -> loadRulesFromApi(true));

        autoRefresh = new AutoRefreshHelper(() -> loadRulesFromApi(false));
    }

    /** 从 strings 资源组装本地规则章节（网络不可用时的默认内容）。 */
    private List<RuleSectionAdapter.RuleSection> buildLocalSections() {
        return Arrays.asList(
                buildSection("rules.booking", R.drawable.bg_rule_header_blue,
                        R.drawable.ic_book_white, 6),
                buildSection("rules.checkIn", R.drawable.bg_rule_header_orange,
                        R.drawable.ic_clock_white, 6),
                buildSection("rules.penalty", R.drawable.bg_rule_header_red,
                        R.drawable.ic_alert_white, 5),
                buildSection("rules.tips", R.drawable.bg_rule_header_green,
                        R.drawable.ic_check_circle_white, 5)
        );
    }

    /** 根据 sectionKey 前缀读取若干条规则条目文案。 */
    private RuleSectionAdapter.RuleSection buildSection(String sectionKey, int bgDrawable,
                                                        int iconDrawable, int itemCount) {
        String[] items = new String[itemCount];
        for (int i = 0; i < itemCount; i++) {
            items[i] = t(sectionKey + ".item" + (i + 1));
        }
        return new RuleSectionAdapter.RuleSection(
                t(sectionKey), bgDrawable, iconDrawable, items);
    }

    /** 若开启远程内容，则从 API 覆盖本地规则章节。 */
    private void loadRulesFromApi(boolean manualRefresh) {
        if (!AppSettingsManager.get().preferApiTextContent()) {
            finishRefreshing();
            return;
        }
        if (manualRefresh && swipeRefresh != null) {
            swipeRefresh.setRefreshing(true);
        }
        ApiTasks.run(this, () -> ContentApi.listRuleSections(), new ApiTasks.Callback<List<ContentApi.RuleSectionData>>() {
            @Override
            public void onSuccess(List<ContentApi.RuleSectionData> remote) {
                if (remote != null && !remote.isEmpty()) {
                    List<RuleSectionAdapter.RuleSection> sections = new ArrayList<>();
                    for (ContentApi.RuleSectionData section : remote) {
                        sections.add(new RuleSectionAdapter.RuleSection(
                                section.title,
                                styleBg(section.styleKey),
                                styleIcon(section.styleKey),
                                section.items.toArray(new String[0])
                        ));
                    }
                    bindRuleSections(llRuleSections, sections);
                }
                finishRefreshing();
            }

            @Override
            public void onError(String message) {
                finishRefreshing();
            }
        });
    }

    private void finishRefreshing() {
        if (swipeRefresh != null) {
            swipeRefresh.setRefreshing(false);
        }
    }

    /** 将规则章节列表渲染到页面容器。 */
    private void bindRuleSections(LinearLayout container, List<RuleSectionAdapter.RuleSection> sections) {
        RuleSectionAdapter.bindSections(container, sections);
    }

    /** 将后端 styleKey 映射为章节标题背景 drawable。 */
    private static int styleBg(String styleKey) {
        if ("orange".equals(styleKey)) return R.drawable.bg_rule_header_orange;
        if ("red".equals(styleKey)) return R.drawable.bg_rule_header_red;
        if ("green".equals(styleKey)) return R.drawable.bg_rule_header_green;
        return R.drawable.bg_rule_header_blue;
    }

    /** 将后端 styleKey 映射为章节标题图标 drawable。 */
    private static int styleIcon(String styleKey) {
        if ("orange".equals(styleKey)) return R.drawable.ic_clock_white;
        if ("red".equals(styleKey)) return R.drawable.ic_alert_white;
        if ("green".equals(styleKey)) return R.drawable.ic_check_circle_white;
        return R.drawable.ic_book_white;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (autoRefresh != null) {
            autoRefresh.start();
        }
    }

    @Override
    protected void onPause() {
        if (autoRefresh != null) {
            autoRefresh.stop();
        }
        super.onPause();
    }
}
