package com.studyroom.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.data.Violation;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.ViolationMapper;

import java.util.List;

/** 违规记录列表 Adapter。 */
public class ViolationAdapter extends RecyclerView.Adapter<ViolationAdapter.ViewHolder> {
    private final List<Violation> items;

    /** @param items 违规记录列表（通常来自 API，只读展示）。 */
    public ViolationAdapter(List<Violation> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_violation, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        bindItem(h.itemView, items.get(position));
    }

    /** 绑定单条违规卡片（列表与 ScrollView 内 LinearLayout 复用）。 */
    public static void bindItem(@NonNull View itemView, @NonNull Violation v) {
        AppSettingsManager settings = AppSettingsManager.get();
        ViolationMapper.DisplayText text = ViolationMapper.localize(v);
        TextView tvType = itemView.findViewById(R.id.tvType);
        TextView tvDescription = itemView.findViewById(R.id.tvDescription);
        TextView tvDateTime = itemView.findViewById(R.id.tvDateTime);
        TextView tvPenalty = itemView.findViewById(R.id.tvPenalty);
        TextView tvStatus = itemView.findViewById(R.id.tvStatus);
        tvType.setText(text.type);
        tvDescription.setText(text.description);
        tvDateTime.setText(v.date + " " + v.time);
        tvPenalty.setText(text.penalty);
        boolean resolved = "resolved".equals(v.status);
        tvStatus.setText(resolved ? settings.t("violations.resolved") : settings.t("violations.pending"));
        if (resolved) {
            tvStatus.setBackgroundResource(R.drawable.bg_status_pill_gray);
            tvStatus.setTextColor(itemView.getContext().getColor(R.color.gray_600));
        } else {
            tvStatus.setBackgroundResource(R.drawable.bg_icon_box_red_light);
            tvStatus.setTextColor(itemView.getContext().getColor(R.color.red_500));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvType, tvDescription, tvDateTime, tvPenalty, tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tvType);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvDateTime = itemView.findViewById(R.id.tvDateTime);
            tvPenalty = itemView.findViewById(R.id.tvPenalty);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }
}
