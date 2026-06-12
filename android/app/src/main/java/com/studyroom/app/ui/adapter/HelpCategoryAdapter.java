package com.studyroom.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studyroom.app.R;

import java.util.List;

/** 帮助页顶部分类 Chip 列表（分类名 + 问题数量）。 */
public final class HelpCategoryAdapter {
    /** 帮助分类项：分类名与问题数量。 */
    public static class CategoryItem {
        public final String name;
        public final int count;

        public CategoryItem(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    private HelpCategoryAdapter() {
    }

    /** 以两列网格渲染顶部分类卡片。 */
    public static void bindCategories(LinearLayout container, List<CategoryItem> items, String countSuffix) {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(container.getContext());
        int margin = (int) (6 * container.getResources().getDisplayMetrics().density);

        for (int i = 0; i < items.size(); i += 2) {
            LinearLayout row = new LinearLayout(container.getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            for (int j = 0; j < 2 && i + j < items.size(); j++) {
                CategoryItem item = items.get(i + j);
                View card = inflater.inflate(R.layout.item_help_category, row, false);
                ((TextView) card.findViewById(R.id.tvCategory)).setText(item.name);
                ((TextView) card.findViewById(R.id.tvCount)).setText(item.count + " " + countSuffix);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f);
                params.setMargins(margin, margin, margin, margin);
                card.setLayoutParams(params);
                row.addView(card);
            }
            container.addView(row);
        }
    }
}
