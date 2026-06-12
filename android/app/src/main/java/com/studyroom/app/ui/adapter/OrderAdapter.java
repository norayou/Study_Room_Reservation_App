package com.studyroom.app.ui.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.data.Order;
import com.studyroom.app.util.AppClock;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.TimeSlotUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * 订单列表 Adapter：待签到订单显示倒计时与操作按钮，进行中/已完成展示不同时长信息。
 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {
    private static final String TAG = "OrderAdapter";

    /** 订单卡片上的用户操作回调。 */
    public interface OnOrderActionListener {
        void onCheckIn(Order order);

        void onCancel(Order order);

        void onExtend(Order order);

        void onRelease(Order order);

        void onBookAgain(Order order);
    }

    private final List<Order> orders = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable countdownTicker;
    private OnOrderActionListener actionListener;

    /** 设置签到/取消/延长/释放/再次预约等操作回调。 */
    public void setActionListener(OnOrderActionListener listener) {
        this.actionListener = listener;
    }

    /** 替换列表数据并重启待签到倒计时刷新。 */
    public void setOrders(List<Order> list) {
        orders.clear();
        orders.addAll(list);
        notifyDataSetChanged();
        restartCountdown();
    }

    /** 每秒刷新待签到倒计时与进行中订单的已使用时长。 */
    private void restartCountdown() {
        if (countdownTicker != null) {
            handler.removeCallbacks(countdownTicker);
        }
        countdownTicker = () -> {
            for (int i = 0; i < orders.size(); i++) {
                Order o = orders.get(i);
                if ("pending".equals(o.status) && o.checkInDeadline != null) {
                    notifyItemChanged(i);
                } else if ("ongoing".equals(o.status) && o.checkInTime != null) {
                    notifyItemChanged(i);
                }
            }
            handler.postDelayed(countdownTicker, 1000);
        };
        handler.post(countdownTicker);
    }

    /** Fragment 销毁时停止 Handler 轮询，避免泄漏。 */
    public void stopCountdown() {
        if (countdownTicker != null) {
            handler.removeCallbacks(countdownTicker);
            countdownTicker = null;
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Order o = orders.get(position);
        AppSettingsManager settings = AppSettingsManager.get();
        h.tvRoom.setText(o.roomName);
        h.tvLocation.setText(o.location);
        h.tvSeatLabel.setText(settings.t("orders.seatNumber"));
        h.tvSeatValue.setText(String.valueOf(o.seatNumber));
        h.tvDateLabel.setText(settings.t("orders.date"));
        h.tvDateValue.setText(o.date);
        h.tvTimeLabel.setText(settings.t("orders.timeSlot"));
        h.tvTimeValue.setText(o.timeSlot);
        if (o.extendNote != null && !o.extendNote.isEmpty()) {
            h.tvExtendNote.setVisibility(View.VISIBLE);
            h.tvExtendNote.setText(o.extendNote);
        } else {
            h.tvExtendNote.setVisibility(View.GONE);
        }
        h.tvStatus.setText(statusLabel(o.status));
        styleStatus(h.tvStatus, o.status);
        h.pendingExtraRow.setVisibility(View.GONE);
        h.extraInfoRow.setVisibility(View.GONE);
        h.actionContainer.removeAllViews();

        if ("pending".equals(o.status)) {
            h.pendingExtraRow.setVisibility(View.VISIBLE);
            h.pendingExtraRow.setBackgroundResource(R.drawable.bg_pending_reminder);
            int orange = ContextCompat.getColor(h.itemView.getContext(), R.color.orange_600);
            h.ivTimer.setColorFilter(orange);
            h.tvCheckInReminder.setText(checkInReminderText(o));
            h.tvCountdown.setText(formatCountdown(o));
            h.tvCountdown.setTextColor(orange);
            boolean canCheckIn = OrderRepository.get().getCheckInErrorKey(o) == null;
            addBtn(h, o, settings.t("orders.checkIn"), BtnStyle.PRIMARY_ORANGE, "checkIn", canCheckIn);
            addBtn(h, o, settings.t("orders.cancelBooking"), BtnStyle.SECONDARY, "cancel", true);
        } else if ("ongoing".equals(o.status)) {
            h.pendingExtraRow.setVisibility(View.VISIBLE);
            h.pendingExtraRow.setBackgroundResource(R.drawable.bg_ongoing_reminder);
            int blue = ContextCompat.getColor(h.itemView.getContext(), R.color.blue_600);
            h.ivTimer.setColorFilter(blue);
            h.tvCheckInReminder.setText(settings.t("orders.checkInTime") + settings.t("app.colon")
                    + TimeSlotUtils.formatCheckInTimeDisplay(o.checkInTime));
            String timer = TimeSlotUtils.formatUsageTimer(
                    o.date, o.checkInTime, settings.getLanguage(),
                    OrderRepository.get().getCheckInEpochMs(o.id));
            h.tvCountdown.setText(settings.t("orders.duration") + settings.t("app.colon") + timer);
            h.tvCountdown.setTextColor(blue);
            boolean canExtend = o.canExtend != null
                    ? o.canExtend
                    : TimeSlotUtils.canExtendTimeSlot(o.timeSlot);
            addBtn(h, o, settings.t("orders.extend"), BtnStyle.PRIMARY_BLUE, "extend", canExtend, true);
            addBtn(h, o, settings.t("orders.release"), BtnStyle.SECONDARY, "release", true);
        } else if ("completed".equals(o.status)) {
            h.extraInfoRow.setVisibility(View.VISIBLE);
            h.tvExtraLeft.setText(settings.t("orders.checkInTime") + settings.t("app.colon") + o.checkInTime);
            h.tvExtraRight.setText(settings.t("orders.totalDuration") + " "
                    + TimeSlotUtils.localizeOrderDuration(o.duration, settings.getLanguage()));
            h.tvExtraRight.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.green_600));
            addBtn(h, o, settings.t("orders.bookAgain"), BtnStyle.ORANGE_LIGHT, "bookAgain", true);
        }
    }

    /** 根据截止时刻与时段开始时刻区分「时段前 / 时段中」两套签到提示文案。 */
    private String checkInReminderText(Order o) {
        AppSettingsManager settings = AppSettingsManager.get();
        if (o.checkInDeadline == null || o.timeSlot == null) {
            return settings.t("orders.checkInReminderPreSlot");
        }
        String[] parts = o.timeSlot.split("-");
        if (parts.length != 2) {
            return settings.t("orders.checkInReminderPreSlot");
        }
        try {
            int slotStart = Integer.parseInt(parts[0].split(":")[0]) * 60
                    + Integer.parseInt(parts[0].split(":")[1]);
            int deadline = Integer.parseInt(o.checkInDeadline.split(":")[0]) * 60
                    + Integer.parseInt(o.checkInDeadline.split(":")[1]);
            if (deadline > slotStart) {
                return settings.t("orders.checkInReminderMidSlot");
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse check-in reminder time", e);
        }
        return settings.t("orders.checkInReminderPreSlot");
    }

    /**
     * 计算距离签到截止的剩余时间；需结合预约日期，避免把「明日 08:15」当成「今日 08:15」。
     */
    private String formatCountdown(Order o) {
        String deadline = o.checkInDeadline;
        if (deadline == null || o.date == null) return "";
        try {
            String[] timeParts = deadline.split(":");
            int hours = Integer.parseInt(timeParts[0]);
            int minutes = Integer.parseInt(timeParts[1]);
            String[] dateParts = o.date.split("-");
            Calendar target = AppClock.get().getNow();
            target.set(Calendar.YEAR, Integer.parseInt(dateParts[0]));
            target.set(Calendar.MONTH, Integer.parseInt(dateParts[1]) - 1);
            target.set(Calendar.DAY_OF_MONTH, Integer.parseInt(dateParts[2]));
            target.set(Calendar.HOUR_OF_DAY, hours);
            target.set(Calendar.MINUTE, minutes);
            target.set(Calendar.SECOND, 0);
            target.set(Calendar.MILLISECOND, 0);
            long diff = target.getTimeInMillis() - AppClock.get().nowMs();
            if (diff <= 0) {
                return AppSettingsManager.get().t("orders.countdownExpired");
            }
            int mins = (int) (diff / 60000);
            int secs = (int) ((diff % 60000) / 1000);
            AppSettingsManager settings = AppSettingsManager.get();
            return String.format(java.util.Locale.getDefault(), settings.t("orders.countdownFormat"), mins, secs);
        } catch (Exception e) {
            return "";
        }
    }

    /** 订单卡片底部操作按钮的视觉样式。 */
    private enum BtnStyle {
        PRIMARY_ORANGE, PRIMARY_BLUE, SECONDARY, ORANGE_LIGHT
    }

    /** 动态创建操作按钮并分发到 {@link OnOrderActionListener}。 */
    private void addBtn(ViewHolder h, Order order, String text, BtnStyle style, String action, boolean enabled) {
        addBtn(h, order, text, style, action, enabled, false);
    }

    /**
     * @param grayedButClickable 为 true 时：不可用时灰显但仍可点击（用于延长时段等需 Toast 说明的场景）
     */
    private void addBtn(ViewHolder h, Order order, String text, BtnStyle style, String action,
                        boolean enabled, boolean grayedButClickable) {
        float density = h.itemView.getResources().getDisplayMetrics().density;
        int py = (int) (8 * density);
        int pxSecondary = (int) (16 * density);

        TextView btn = new TextView(h.itemView.getContext());
        btn.setText(text);
        btn.setGravity(android.view.Gravity.CENTER);
        btn.setTextSize(14);
        btn.setTypeface(btn.getTypeface(), android.graphics.Typeface.BOLD);

        LinearLayout.LayoutParams lp;
        if (style == BtnStyle.SECONDARY) {
            lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins((int) (8 * density), 0, 0, 0);
            btn.setBackgroundResource(R.drawable.bg_btn_secondary);
            btn.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.gray_600));
            btn.setPadding(pxSecondary, py, pxSecondary, py);
        } else {
            lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            btn.setPadding(0, py, 0, py);
            if (style == BtnStyle.PRIMARY_ORANGE) {
                btn.setBackgroundResource(R.drawable.bg_btn_primary);
                btn.setTextColor(Color.WHITE);
            } else if (style == BtnStyle.PRIMARY_BLUE) {
                btn.setBackgroundResource(R.drawable.bg_btn_blue);
                btn.setTextColor(Color.WHITE);
            } else {
                btn.setBackgroundResource(R.drawable.bg_btn_orange_light);
                btn.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.orange_600));
            }
        }
        btn.setLayoutParams(lp);
        boolean clickable = enabled || grayedButClickable;
        btn.setEnabled(clickable);
        btn.setAlpha(enabled ? 1f : 0.5f);
        btn.setOnClickListener(v -> {
            if (!clickable || actionListener == null) return;
            switch (action) {
                case "checkIn":
                    actionListener.onCheckIn(order);
                    break;
                case "cancel":
                    actionListener.onCancel(order);
                    break;
                case "extend":
                    actionListener.onExtend(order);
                    break;
                case "release":
                    actionListener.onRelease(order);
                    break;
                case "bookAgain":
                    actionListener.onBookAgain(order);
                    break;
                default:
                    break;
            }
        });
        h.actionContainer.addView(btn);
    }

    /** 将订单状态码映射为本地化展示文案。 */
    private String statusLabel(String status) {
        return AppSettingsManager.get().t("orders." + status);
    }

    /** 按订单状态设置状态徽章背景色与文字色。 */
    private void styleStatus(TextView tv, String status) {
        int bg = R.color.orange_50;
        int color = R.color.orange_600;
        if ("ongoing".equals(status)) {
            bg = R.color.blue_50;
            color = R.color.blue_600;
        } else if ("completed".equals(status)) {
            bg = R.color.green_50;
            color = R.color.green_600;
        } else if ("cancelled".equals(status)) {
            bg = R.color.gray_100;
            color = R.color.gray_600;
        }
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(999f);
        badge.setColor(tv.getContext().getColor(bg));
        tv.setBackground(badge);
        tv.setTextColor(tv.getContext().getColor(color));
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        stopCountdown();
        super.onDetachedFromRecyclerView(recyclerView);
    }

    /** 订单卡片 ViewHolder，持有各状态区块的控件引用。 */
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRoom, tvLocation, tvSeatLabel, tvSeatValue, tvDateLabel, tvDateValue;
        TextView tvTimeLabel, tvTimeValue, tvStatus, tvExtendNote;
        TextView tvCheckInReminder, tvCountdown, tvExtraLeft, tvExtraRight;
        ImageView ivTimer;
        View pendingExtraRow, extraInfoRow;
        LinearLayout actionContainer;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRoom = itemView.findViewById(R.id.tvRoomName);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvSeatLabel = itemView.findViewById(R.id.tvSeatLabel);
            tvSeatValue = itemView.findViewById(R.id.tvSeatValue);
            tvDateLabel = itemView.findViewById(R.id.tvDateLabel);
            tvDateValue = itemView.findViewById(R.id.tvDateValue);
            tvTimeLabel = itemView.findViewById(R.id.tvTimeLabel);
            tvTimeValue = itemView.findViewById(R.id.tvTimeValue);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvExtendNote = itemView.findViewById(R.id.tvExtendNote);
            pendingExtraRow = itemView.findViewById(R.id.pendingExtraRow);
            extraInfoRow = itemView.findViewById(R.id.extraInfoRow);
            tvCheckInReminder = itemView.findViewById(R.id.tvCheckInReminder);
            ivTimer = itemView.findViewById(R.id.ivTimer);
            tvCountdown = itemView.findViewById(R.id.tvCountdown);
            tvExtraLeft = itemView.findViewById(R.id.tvExtraLeft);
            tvExtraRight = itemView.findViewById(R.id.tvExtraRight);
            actionContainer = itemView.findViewById(R.id.actionContainer);
        }
    }
}
