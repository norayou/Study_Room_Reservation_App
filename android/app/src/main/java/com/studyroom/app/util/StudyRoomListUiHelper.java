package com.studyroom.app.util;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.studyroom.app.R;
import com.studyroom.app.data.StudyRoom;

import java.util.ArrayList;
import java.util.List;

/** 自习室列表页的筛选、分组 Tab 与高亮文案等 UI 辅助逻辑。 */
public final class StudyRoomListUiHelper {
    /** 筛选条件：null 表示不过滤该维度。 */
    /** 筛选条件：null 表示不过滤该维度。 */
    public static class Filters {
        /** true=有插座，false=无插座，null=不限。 */
        public Boolean socket;
        /** true=静音区，false=非静音，null=不限。 */
        public Boolean silent;
        /** true=开放中，false=未开放，null=不限。 */
        public Boolean open;
    }

    private StudyRoomListUiHelper() {
    }

    /** 当前已启用的筛选维度数量（用于角标）。 */
    public static int activeFilterCount(Filters filters) {
        int count = 0;
        if (filters.socket != null) count++;
        if (filters.silent != null) count++;
        if (filters.open != null) count++;
        return count;
    }

    /** 按插座/静音/开放状态过滤自习室列表。 */
    public static List<StudyRoom> applyFilters(List<StudyRoom> allRooms, Filters filters) {
        List<StudyRoom> filtered = new ArrayList<>();
        for (StudyRoom room : allRooms) {
            if (filters.socket != null && room.hasSocket != filters.socket) continue;
            if (filters.silent != null && room.isSilent != filters.silent) continue;
            if (filters.open != null && room.isOpen != filters.open) continue;
            filtered.add(room);
        }
        return filtered;
    }

    /** 「找到 N 个自习室」文案，数字部分橙色加粗。 */
    public static void bindFoundText(TextView tvFound, int count, Context context) {
        AppSettingsManager settings = AppSettingsManager.get();
        String prefix = settings.t("rooms.found") + " ";
        String number = String.valueOf(count);
        String suffix = " " + settings.t("rooms.count");
        SpannableString text = new SpannableString(prefix + number + suffix);
        int orange = ContextCompat.getColor(context, R.color.orange_500);
        int start = prefix.length();
        int end = start + number.length();
        text.setSpan(new ForegroundColorSpan(orange), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvFound.setText(text);
    }

    /** 高亮「按楼栋/按楼层」分组切换按钮。 */
    public static void highlightGroupButtons(TextView btnBuilding, TextView btnFloor,
                                             boolean groupByBuilding, Context context) {
        int activeBg = ContextCompat.getColor(context, R.color.orange_500);
        int inactiveBg = ContextCompat.getColor(context, R.color.gray_100);
        int activeText = ContextCompat.getColor(context, R.color.white);
        int inactiveText = ContextCompat.getColor(context, R.color.gray_600);
        btnBuilding.setBackgroundResource(groupByBuilding
                ? R.drawable.bg_group_btn_active : R.drawable.bg_group_btn_inactive);
        btnBuilding.setTextColor(groupByBuilding ? activeText : inactiveText);
        btnFloor.setBackgroundResource(groupByBuilding
                ? R.drawable.bg_group_btn_inactive : R.drawable.bg_group_btn_active);
        btnFloor.setTextColor(groupByBuilding ? inactiveText : activeText);
    }

    /** 筛选按钮角标：有筛选时显示数量，否则隐藏。 */
    public static void updateFilterBadge(TextView badge, Filters filters) {
        int active = activeFilterCount(filters);
        if (active > 0) {
            badge.setVisibility(View.VISIBLE);
            badge.setText(String.valueOf(active));
        } else {
            badge.setVisibility(View.GONE);
        }
    }

    /** 初始化筛选 Chip 的图标与文案布局。 */
    public static void setupFilterChip(View chip, int iconRes, String label) {
        TextView tvLabel = resolveFilterLabel(chip);
        ImageView ivIcon = chip.findViewById(R.id.ivFilterIcon);
        tvLabel.setText(label);
        float density = chip.getResources().getDisplayMetrics().density;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) tvLabel.getLayoutParams();
        if (iconRes != 0 && ivIcon != null) {
            ivIcon.setVisibility(View.VISIBLE);
            ivIcon.setImageResource(iconRes);
            lp.setMarginStart((int) (2 * density));
        } else if (ivIcon != null) {
            ivIcon.setVisibility(View.GONE);
            lp.setMarginStart(0);
        }
        tvLabel.setLayoutParams(lp);
    }

    /** 按选中状态切换筛选 Chip 的背景与文字/图标颜色。 */
    public static void styleFilterChip(View chip, boolean active, Context context) {
        chip.setBackgroundResource(active
                ? R.drawable.bg_filter_btn_active : R.drawable.bg_filter_btn_inactive);
        int color = ContextCompat.getColor(context,
                active ? R.color.orange_500 : R.color.gray_600);
        TextView label = resolveFilterLabel(chip);
        label.setTextColor(color);
        ImageView icon = chip.findViewById(R.id.ivFilterIcon);
        if (icon != null && icon.getVisibility() == View.VISIBLE) {
            icon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        }
    }

    /** 兼容纯 TextView 与带 tvFilterLabel 子视图的 Chip 布局。 */
    private static TextView resolveFilterLabel(View chip) {
        TextView tvLabel = chip.findViewById(R.id.tvFilterLabel);
        if (tvLabel == null && chip instanceof TextView) {
            tvLabel = (TextView) chip;
        }
        return tvLabel;
    }

    /** 三态筛选切换：null → true → false → null。 */
    public static Boolean toggle(Boolean current, boolean value) {
        return current != null && current == value ? null : value;
    }
}
