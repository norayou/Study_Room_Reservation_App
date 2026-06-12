package com.studyroom.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studyroom.app.R;

import java.util.List;

/** 规则页分区卡片绑定（标题 + 条目列表），非 RecyclerView 实现。 */
public final class RuleSectionAdapter {
    /** 单个规则分区（如「预约规则」「签到规则」）。 */
    public static class RuleSection {
        public final String title;
        public final int headerBg;
        public final int iconRes;
        public final String[] items;

        public RuleSection(String title, int headerBg, int iconRes, String[] items) {
            this.title = title;
            this.headerBg = headerBg;
            this.iconRes = iconRes;
            this.items = items;
        }
    }

    private RuleSectionAdapter() {
    }

    /** 将多个规则分区卡片依次加入父容器。 */
    public static void bindSections(LinearLayout parent, List<RuleSection> sections) {
        parent.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        for (RuleSection section : sections) {
            View card = inflater.inflate(R.layout.item_rule_section, parent, false);
            bindSection(card, section);
            parent.addView(card);
        }
    }

    /** 绑定单个规则分区卡片的标题与条目列表。 */
    public static void bindSection(View card, RuleSection section) {
        LinearLayout headerContainer = card.findViewById(R.id.headerContainer);
        LinearLayout llItems = card.findViewById(R.id.llItems);
        ImageView ivIcon = card.findViewById(R.id.ivIcon);
        TextView tvTitle = card.findViewById(R.id.tvTitle);

        headerContainer.setBackgroundResource(section.headerBg);
        ivIcon.setImageResource(section.iconRes);
        tvTitle.setText(section.title);

        llItems.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(card.getContext());
        for (int i = 0; i < section.items.length; i++) {
            View itemView = inflater.inflate(R.layout.item_rule_item, llItems, false);
            ((TextView) itemView.findViewById(R.id.tvNumber)).setText(String.valueOf(i + 1));
            ((TextView) itemView.findViewById(R.id.tvText)).setText(section.items[i]);
            if (i == section.items.length - 1) {
                itemView.setPadding(0, 0, 0, 0);
            }
            llItems.addView(itemView);
        }
    }
}
