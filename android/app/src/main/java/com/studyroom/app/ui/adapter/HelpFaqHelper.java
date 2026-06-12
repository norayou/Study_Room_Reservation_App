package com.studyroom.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studyroom.app.R;

import java.util.ArrayList;
import java.util.List;

/** 帮助页 FAQ 手风琴列表：点击展开/收起单条问答。 */
public final class HelpFaqHelper {
    private final LinearLayout parent;
    private List<String[]> items = new ArrayList<>();
    private Integer expandedIndex = null;

    public HelpFaqHelper(LinearLayout parent) {
        this.parent = parent;
    }

    /** 设置 FAQ 数据并重置展开状态后渲染。 */
    public void bind(List<String[]> newItems) {
        items = newItems;
        expandedIndex = null;
        render();
    }

    /** 搜索过滤后更新列表（行为同 bind）。 */
    public void update(List<String[]> newItems) {
        items = newItems;
        expandedIndex = null;
        render();
    }

    /** 清空父容器并逐条 inflate FAQ 行。 */
    private void render() {
        parent.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        for (int i = 0; i < items.size(); i++) {
            View row = inflater.inflate(R.layout.item_faq, parent, false);
            bindRow(row, items.get(i), i);
            parent.addView(row);
        }
    }

    /** 绑定单条 FAQ 并处理展开/收起点击。 */
    private void bindRow(View row, String[] faq, int position) {
        TextView tvCategory = row.findViewById(R.id.tvCategory);
        TextView tvQuestion = row.findViewById(R.id.tvQuestion);
        TextView tvAnswer = row.findViewById(R.id.tvAnswer);
        LinearLayout btnToggle = row.findViewById(R.id.btnToggle);
        LinearLayout answerContainer = row.findViewById(R.id.answerContainer);
        ImageView ivChevron = row.findViewById(R.id.ivChevron);

        tvCategory.setText(faq[0]);
        tvQuestion.setText(faq[1]);
        tvAnswer.setText(faq[2]);

        boolean open = expandedIndex != null && expandedIndex == position;
        answerContainer.setVisibility(open ? View.VISIBLE : View.GONE);
        ivChevron.setImageResource(open ? R.drawable.ic_chevron_up : R.drawable.ic_chevron_down);
        btnToggle.setOnClickListener(v -> {
            if (expandedIndex != null && expandedIndex == position) {
                expandedIndex = null;
            } else {
                expandedIndex = position;
            }
            render();
        });
    }
}
