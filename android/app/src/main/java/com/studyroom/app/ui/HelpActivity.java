package com.studyroom.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.studyroom.app.R;
import com.studyroom.app.api.ContentApi;
import com.studyroom.app.data.HelpContent;
import com.studyroom.app.ui.adapter.HelpCategoryAdapter;
import com.studyroom.app.ui.adapter.HelpFaqHelper;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.AutoRefreshHelper;
import com.studyroom.app.util.InteractionEffects;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 帮助中心：FAQ 分类、搜索过滤，优先从后端拉取，失败时使用本地兜底。 */
public class HelpActivity extends BaseActivity {
    private final List<String[]> allFaqs = new ArrayList<>();
    private HelpFaqHelper faqHelper;
    private View emptyState;
    private LinearLayout llFaqList;
    private EditText etSearch;
    private SwipeRefreshLayout swipeRefresh;
    private AutoRefreshHelper autoRefresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);

        View btnBack = findViewById(R.id.btnBack);
        InteractionEffects.apply(btnBack);
        btnBack.setOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.tvHelpTitle)).setText(t("help.title"));
        ((TextView) findViewById(R.id.tvHelpSubtitle)).setText(t("help.subtitle"));
        ((TextView) findViewById(R.id.tvMoreQuestions)).setText(t("help.moreQuestions"));
        ((TextView) findViewById(R.id.tvOnlineService)).setText(t("help.onlineService"));
        ((TextView) findViewById(R.id.tvOnlineServiceTime)).setText(t("help.onlineServiceTime"));
        ((TextView) findViewById(R.id.tvEmailFeedback)).setText(t("help.emailFeedback"));
        ((TextView) findViewById(R.id.tvEmailAddress)).setText(t("help.emailAddress"));
        ((TextView) findViewById(R.id.tvPhoneConsult)).setText(t("help.phoneConsult"));
        ((TextView) findViewById(R.id.tvPhoneNumber)).setText(t("help.phoneNumber"));
        ((TextView) findViewById(R.id.tvEmptyTitle)).setText(t("help.noResults"));
        ((TextView) findViewById(R.id.tvEmptyMessage)).setText(t("help.tryOther"));

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint(t("help.search"));

        emptyState = findViewById(R.id.emptyState);
        llFaqList = findViewById(R.id.llFaqList);
        faqHelper = new HelpFaqHelper(llFaqList);

        swipeRefresh = findViewById(R.id.swipeRefresh);
        swipeRefresh.setColorSchemeResources(R.color.orange_500);
        swipeRefresh.setOnRefreshListener(() -> loadFaqs(true));

        autoRefresh = new AutoRefreshHelper(() -> loadFaqs(false));

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString().toLowerCase());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    /** 优先从 API 拉取 FAQ，失败或关闭远程内容时使用本地兜底。 */
    private void loadFaqs(boolean manualRefresh) {
        if (manualRefresh && swipeRefresh != null) {
            swipeRefresh.setRefreshing(true);
        }
        ApiTasks.run(this, () -> {
            if (!AppSettingsManager.get().preferApiTextContent()) {
                return HelpContent.getFaqs();
            }
            try {
                List<String[]> remote = ContentApi.listHelpFaqs();
                if (remote.isEmpty()) {
                    return HelpContent.getFaqs();
                }
                return remote;
            } catch (Exception ex) {
                return HelpContent.getFaqs();
            }
        }, new ApiTasks.Callback<List<String[]>>() {
            @Override
            public void onSuccess(List<String[]> faqs) {
                allFaqs.clear();
                allFaqs.addAll(faqs);
                faqHelper.bind(new ArrayList<>(allFaqs));
                LinearLayout llCategoryGrid = findViewById(R.id.llCategoryGrid);
                HelpCategoryAdapter.bindCategories(llCategoryGrid, buildCategories(), t("help.questionsSuffix"));
                filter(etSearch.getText().toString().toLowerCase());
                finishRefreshing();
            }

            @Override
            public void onError(String message) {
                allFaqs.clear();
                allFaqs.addAll(HelpContent.getFaqs());
                faqHelper.bind(new ArrayList<>(allFaqs));
                filter(etSearch.getText().toString().toLowerCase());
                finishRefreshing();
            }
        });
    }

    private void finishRefreshing() {
        if (swipeRefresh != null) {
            swipeRefresh.setRefreshing(false);
        }
    }

    /** 按 FAQ 分类统计条数，供顶部分类网格展示。 */
    private List<HelpCategoryAdapter.CategoryItem> buildCategories() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String[] faq : allFaqs) {
            counts.put(faq[0], counts.getOrDefault(faq[0], 0) + 1);
        }
        List<HelpCategoryAdapter.CategoryItem> items = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            items.add(new HelpCategoryAdapter.CategoryItem(entry.getKey(), entry.getValue()));
        }
        return items;
    }

    /** 按关键词过滤问答标题与正文，并切换空状态。 */
    private void filter(String query) {
        List<String[]> filtered = new ArrayList<>();
        for (String[] faq : allFaqs) {
            if (faq[1].toLowerCase().contains(query) || faq[2].toLowerCase().contains(query)) {
                filtered.add(faq);
            }
        }
        faqHelper.update(filtered);
        boolean empty = filtered.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        llFaqList.setVisibility(empty ? View.GONE : View.VISIBLE);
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
