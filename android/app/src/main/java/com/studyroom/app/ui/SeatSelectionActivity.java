package com.studyroom.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.util.DisplayMetrics;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.studyroom.app.R;
import com.studyroom.app.api.RoomApi;
import com.studyroom.app.data.Seat;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.AppClock;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.InteractionEffects;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.RoomMapper;
import com.studyroom.app.util.TimeSlotUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 选座预约页：选择日期、时段与座位，提交后创建 pending 订单并跳转订单 Tab。
 */
public class SeatSelectionActivity extends BaseActivity {
    /** 日期 Chip 的数据模型（ISO 日期 + 展示标签）。 */
    private static final class DateOption {
        final String value;
        final String day;
        final String label;

        DateOption(String value, String day, String label) {
            this.value = value;
            this.day = day;
            this.label = label;
        }
    }

    /** 时段 Chip：value 为 HH:mm-HH:mm，label 为展示用。 */
    private static final class TimeOption {
        final String value;
        final String label;

        TimeOption(String value, String label) {
            this.value = value;
            this.label = label;
        }
    }

    /** 座位网格单元：背景、勾选图标与对应 {@link Seat} 数据。 */
    private static class SeatHolder {
        final View background;
        final ImageView check;
        final FrameLayout root;
        Seat seat;

        SeatHolder(View background, ImageView check, FrameLayout root, Seat seat) {
            this.background = background;
            this.check = check;
            this.root = root;
            this.seat = seat;
        }
    }

    /** 从详情页 Intent 传入的自习室 id。 */
    private int roomId;
    private int roomCapacity;
    /** 用户选中的座位号，未选时为 null。 */
    private Integer selectedSeat;
    private String selectedDate;
    private String selectedTime = "08:00-12:00";

    private final List<DateOption> dateOptions = new ArrayList<>();
    private final List<TimeOption> timeOptions = new ArrayList<>();
    private final List<View> dateChipViews = new ArrayList<>();
    private final List<View> timeSlotViews = new ArrayList<>();
    private final Map<Integer, SeatHolder> seatHolders = new HashMap<>();

    private View bookingInfoCard;
    private TextView tvBookingDate;
    private TextView tvBookingTime;
    private TextView tvBookingSeat;
    private TextView btnConfirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seat_selection);

        roomId = getIntent().getIntExtra("roomId", 1);
        String roomName = RoomMapper.roomName(roomId);
        roomCapacity = 60;

        ((TextView) findViewById(R.id.tvTitle)).setText(t("seats.title"));
        ((TextView) findViewById(R.id.tvSubtitle)).setText(roomName);
        ((TextView) findViewById(R.id.tvSelectDate)).setText(t("seats.selectDate"));
        ((TextView) findViewById(R.id.tvSelectTime)).setText(t("seats.selectTime"));
        ((TextView) findViewById(R.id.tvSeatMap)).setText(t("seats.seatMap"));
        ((TextView) findViewById(R.id.tvStage)).setText(t("seats.stage"));
        ((TextView) findViewById(R.id.tvLegendAvailable)).setText(t("seats.availableSeat"));
        ((TextView) findViewById(R.id.tvLegendBooked)).setText(t("seats.bookedSeat"));
        ((TextView) findViewById(R.id.tvLegendUnavailable)).setText(t("seats.unavailableSeat"));
        ((TextView) findViewById(R.id.tvBookingInfoTitle)).setText(t("seats.bookingInfo"));

        View btnBack = findViewById(R.id.btnBack);
        InteractionEffects.apply(btnBack);
        btnBack.setOnClickListener(v -> finish());

        bookingInfoCard = findViewById(R.id.bookingInfoCard);
        tvBookingDate = findViewById(R.id.tvBookingDate);
        tvBookingTime = findViewById(R.id.tvBookingTime);
        tvBookingSeat = findViewById(R.id.tvBookingSeat);
        btnConfirm = findViewById(R.id.btnConfirm);
        InteractionEffects.apply(btnConfirm, true);
        btnConfirm.setOnClickListener(v -> {
            if (selectedSeat == null) {
                Toast.makeText(this, t("seats.selectFirst"), Toast.LENGTH_SHORT).show();
            } else if (TimeSlotUtils.isSlotEnded(selectedDate, selectedTime)) {
                Toast.makeText(this, t("toast.slotEnded"), Toast.LENGTH_SHORT).show();
            } else {
                btnConfirm.setEnabled(false);
                ApiTasks.run(this, () -> OrderRepository.get().addOrder(
                                ApiTasks.token(), roomId, selectedSeat, selectedDate, selectedTime),
                        new ApiTasks.Callback<com.studyroom.app.data.Order>() {
                            @Override
                            public void onSuccess(com.studyroom.app.data.Order order) {
                                Toast.makeText(SeatSelectionActivity.this,
                                        t("toast.bookingSuccess"), Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(SeatSelectionActivity.this, MainActivity.class)
                                        .putExtra("selectTab", R.id.nav_orders)
                                        .putExtra("ordersTab", "pending"));
                                finish();
                            }

                            @Override
                            public void onError(String message) {
                                btnConfirm.setEnabled(true);
                                String text;
                                if (message != null && message.contains("VIOLATION_BAN_ACTIVE")) {
                                    String banUntil = message.contains(":")
                                            ? message.substring(message.indexOf(':') + 1).trim()
                                            : "";
                                    text = String.format(java.util.Locale.US,
                                            t("toast.violationBanActive"), banUntil);
                                } else if (message != null && message.contains("CREDIT_SCORE_TOO_LOW")) {
                                    String score = message.contains(":")
                                            ? message.substring(message.indexOf(':') + 1).trim()
                                            : "";
                                    text = score.isEmpty()
                                            ? t("toast.creditScoreTooLow")
                                            : String.format(java.util.Locale.US,
                                            t("toast.creditScoreTooLowWithScore"), score);
                                } else if (message != null && message.contains("SEAT_ALREADY_BOOKED")) {
                                    text = t("toast.seatAlreadyBooked");
                                } else if (message != null && message.contains("USER_SLOT_ALREADY_BOOKED")) {
                                    text = t("toast.userSlotAlreadyBooked");
                                } else if (message != null && message.contains("SLOT_ENDED")) {
                                    text = t("toast.slotEnded");
                                } else {
                                    text = message;
                                }
                                Toast.makeText(SeatSelectionActivity.this, text, Toast.LENGTH_SHORT).show();
                                syncSeatAvailability();
                            }
                        });
            }
        });

        initDateOptions();
        initTimeOptions();
        setupDates();
        setupTimes();
        loadRoomAndSeats();
    }

    /** 生成未来 5 天的日期 Chip 数据（今天/明天/具体日期）。 */
    private void initDateOptions() {
        dateOptions.clear();
        Calendar base = AppClock.get().getNow();
        String language = AppSettingsManager.get().getLanguage();
        for (int i = 0; i < 5; i++) {
            Calendar date = (Calendar) base.clone();
            date.add(Calendar.DAY_OF_MONTH, i);
            String value = String.format(Locale.US, "%04d-%02d-%02d",
                    date.get(Calendar.YEAR),
                    date.get(Calendar.MONTH) + 1,
                    date.get(Calendar.DAY_OF_MONTH));
            String label;
            if (i == 0) {
                label = t("seats.today");
            } else if (i == 1) {
                label = t("seats.tomorrow");
            } else {
                label = String.format(Locale.US, "%02d-%02d",
                        date.get(Calendar.MONTH) + 1,
                        date.get(Calendar.DAY_OF_MONTH));
            }
            dateOptions.add(new DateOption(value, AppClock.weekdayLabel(date, language), label));
        }
        selectedDate = dateOptions.get(0).value;
    }

    /** 初始化三个标准时段选项。 */
    private void initTimeOptions() {
        timeOptions.clear();
        timeOptions.add(new TimeOption("08:00-12:00", t("seats.morning")));
        timeOptions.add(new TimeOption("14:00-18:00", t("seats.afternoon")));
        timeOptions.add(new TimeOption("18:00-22:00", t("seats.evening")));
    }

    /** 渲染日期 Chip 并绑定切换逻辑。 */
    private void setupDates() {
        LinearLayout container = findViewById(R.id.dateContainer);
        float density = getResources().getDisplayMetrics().density;
        int margin = (int) (8 * density);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (DateOption option : dateOptions) {
            View chip = inflater.inflate(R.layout.item_date_chip, container, false);
            TextView tvDay = chip.findViewById(R.id.tvDay);
            TextView tvLabel = chip.findViewById(R.id.tvLabel);
            tvDay.setText(option.day);
            tvLabel.setText(option.label);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(margin);
            chip.setLayoutParams(lp);

            InteractionEffects.apply(chip);
            chip.setOnClickListener(v -> {
                selectedDate = option.value;
                ensureSelectedTimeStillValid();
                updateDateSelection();
                syncSeatAvailability();
            });

            dateChipViews.add(chip);
            container.addView(chip);
        }
        updateDateSelection();
    }

    /** 渲染时段 Grid 并绑定选择与已结束校验。 */
    private void setupTimes() {
        GridLayout grid = findViewById(R.id.timeContainer);
        float density = getResources().getDisplayMetrics().density;
        int gap = (int) (8 * density);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (TimeOption option : timeOptions) {
            View slot = inflater.inflate(R.layout.item_time_slot, grid, false);
            ((TextView) slot.findViewById(R.id.tvSlotLabel)).setText(option.label);
            ((TextView) slot.findViewById(R.id.tvSlotTime)).setText(option.value);
            ((TextView) slot.findViewById(R.id.tvSlotAvailable)).setText(formatAvailableCount(0));

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(gap / 2, gap / 2, gap / 2, gap / 2);
            slot.setLayoutParams(lp);

            InteractionEffects.apply(slot);
            slot.setOnClickListener(v -> {
                if (TimeSlotUtils.isSlotEnded(selectedDate, option.value)) {
                    Toast.makeText(this, t("toast.slotEnded"), Toast.LENGTH_SHORT).show();
                    return;
                }
                selectedTime = option.value;
                updateTimeSelection();
                syncSeatAvailability();
            });

            timeSlotViews.add(slot);
            grid.addView(slot);
        }
        updateTimeSelection();
    }

    /** 按屏幕宽度与列数计算单个座位格子的边长（限制在 20–34dp）。 */
    private int computeSeatSizePx(int cols) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        float density = metrics.density;
        int horizontalInset = (int) ((24 + 16) * 2 * density);
        int cellSpacing = (int) (4 * density);
        int available = metrics.widthPixels - horizontalInset;
        int size = (available - cols * cellSpacing) / cols;
        int min = (int) (20 * density);
        int max = (int) (34 * density);
        return Math.max(min, Math.min(size, max));
    }

    /** 首次进入：拉取自习室详情与座位网格并构建 UI。 */
    private void loadRoomAndSeats() {
        ApiTasks.run(this, () -> {
            StudyRoom room = RoomApi.getRoom(ApiTasks.token(), roomId, selectedDate, selectedTime);
            List<Seat> seats = RoomApi.getSeats(ApiTasks.token(), roomId, selectedDate, selectedTime);
            return new Object[]{room, seats};
        }, new ApiTasks.Callback<Object[]>() {
            @Override
            public void onSuccess(Object[] data) {
                StudyRoom room = (StudyRoom) data[0];
                roomCapacity = room.total;
                ((TextView) findViewById(R.id.tvSubtitle)).setText(room.name + " · " + room.floor);
                rebuildSeatGrid((List<Seat>) data[1]);
                updateTimeSelection();
                updateTimeAvailabilityFromApi();
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    /** 按容量与 API 座位数据动态构建 GridLayout 座位图。 */
    private void rebuildSeatGrid(List<Seat> seats) {
        GridLayout grid = findViewById(R.id.seatGrid);
        grid.removeAllViews();
        seatHolders.clear();
        selectedSeat = null;
        int cols = computeSeatCols(roomCapacity);
        grid.setColumnCount(cols);
        float density = getResources().getDisplayMetrics().density;
        int seatSize = computeSeatSizePx(cols);
        int checkPad = Math.max((int) (2 * density), seatSize / 8);
        int halfGap = (int) (2 * density);

        for (Seat seat : seats) {
            FrameLayout seatRoot = new FrameLayout(this);
            View background = new View(this);
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.ic_check_white_stroke);
            check.setVisibility(View.GONE);
            check.setPadding(checkPad, checkPad, checkPad, checkPad);

            seatRoot.addView(background, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            seatRoot.addView(check, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER));

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = seatSize;
            lp.height = seatSize;
            lp.rowSpec = GridLayout.spec(seat.row, 1);
            lp.columnSpec = GridLayout.spec(seat.col, 1);
            lp.setMargins(halfGap, halfGap, halfGap, halfGap);
            seatRoot.setLayoutParams(lp);

            background.setBackgroundResource(getSeatBackground(seat.status));
            if ("available".equals(seat.status)) {
                final int seatId = seat.id;
                InteractionEffects.apply(seatRoot);
                seatRoot.setOnClickListener(v -> {
                    selectedSeat = selectedSeat != null && selectedSeat == seatId ? null : seatId;
                    refreshSeatAppearance();
                    updateUi();
                });
            } else {
                seatRoot.setOnClickListener(null);
                seatRoot.setClickable(false);
            }

            seatHolders.put(seat.id, new SeatHolder(background, check, seatRoot, seat));
            grid.addView(seatRoot);
        }
        refreshSeatAppearance();
        updateUi();
    }

    /** 按总座位数决定网格列数（6/8/10）。 */
    private static int computeSeatCols(int capacity) {
        if (capacity <= 30) {
            return 6;
        }
        if (capacity <= 50) {
            return 8;
        }
        return 10;
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncSeatAvailability();
    }

    /** 从服务端拉取最新座位占用并刷新网格与时段空位显示。 */
    private void syncSeatAvailability() {
        if (seatHolders.isEmpty()) {
            loadRoomAndSeats();
            return;
        }
        ApiTasks.run(this, () -> RoomApi.getSeats(ApiTasks.token(), roomId, selectedDate, selectedTime),
                new ApiTasks.Callback<List<Seat>>() {
                    @Override
                    public void onSuccess(List<Seat> seats) {
                        applySeats(seats);
                        updateTimeSelection();
                        updateTimeAvailabilityFromApi();
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    /** 用最新座位状态更新已有网格，保留选中态或清除无效选中。 */
    private void applySeats(List<Seat> seats) {
        Map<Integer, Seat> seatMap = new HashMap<>();
        for (Seat seat : seats) {
            seatMap.put(seat.id, seat);
        }
        if (selectedSeat != null) {
            Seat selected = seatMap.get(selectedSeat);
            if (selected == null || !"available".equals(selected.status)) {
                selectedSeat = null;
            }
        }
        for (Map.Entry<Integer, SeatHolder> entry : seatHolders.entrySet()) {
            SeatHolder holder = entry.getValue();
            Seat seat = seatMap.get(entry.getKey());
            if (seat == null) {
                continue;
            }
            holder.seat = seat;
            boolean available = "available".equals(seat.status);
            holder.root.setClickable(available);
            final int seatId = entry.getKey();
            if (available) {
                InteractionEffects.apply(holder.root);
                holder.root.setOnClickListener(v -> {
                    selectedSeat = selectedSeat != null && selectedSeat == seatId ? null : seatId;
                    refreshSeatAppearance();
                    updateUi();
                });
            } else {
                holder.root.setOnClickListener(null);
            }
        }
        refreshSeatAppearance();
        updateUi();
    }

    /** 为每个时段并行请求剩余空位数并更新 Chip 文案。 */
    private void updateTimeAvailabilityFromApi() {
        for (int i = 0; i < timeOptions.size(); i++) {
            TimeOption option = timeOptions.get(i);
            final int index = i;
            ApiTasks.run(this, () -> RoomApi.getAvailableCount(
                            ApiTasks.token(), roomId, selectedDate, option.value),
                    new ApiTasks.Callback<Integer>() {
                        @Override
                        public void onSuccess(Integer available) {
                            View slot = timeSlotViews.get(index);
                            ((TextView) slot.findViewById(R.id.tvSlotAvailable))
                                    .setText(formatAvailableCount(available));
                        }

                        @Override
                        public void onError(String message) {
                        }
                    });
        }
    }

    /** 座位状态对应的背景 drawable。 */
    private int getSeatBackground(String status) {
        if ("available".equals(status)) {
            return R.drawable.bg_seat_available;
        }
        if ("occupied".equals(status)) {
            return R.drawable.bg_seat_occupied;
        }
        return R.drawable.bg_seat_unavailable;
    }

    /** 刷新日期 Chip 的选中样式与文字颜色。 */
    private void updateDateSelection() {
        for (int i = 0; i < dateOptions.size(); i++) {
            DateOption option = dateOptions.get(i);
            View chip = dateChipViews.get(i);
            boolean selected = option.value.equals(selectedDate);
            chip.setBackgroundResource(selected
                    ? R.drawable.bg_chip_orange_selected
                    : R.drawable.bg_chip_orange_normal);

            TextView tvDay = chip.findViewById(R.id.tvDay);
            TextView tvLabel = chip.findViewById(R.id.tvLabel);
            int primaryColor = selected ? R.color.white : R.color.gray_800;
            int secondaryColor = selected ? R.color.orange_100 : R.color.gray_500;
            tvDay.setTextColor(getColor(secondaryColor));
            tvLabel.setTextColor(getColor(primaryColor));
        }
    }

    /** 刷新时段 Chip 的选中/已结束样式与空位文案颜色。 */
    private void updateTimeSelection() {
        for (int i = 0; i < timeOptions.size(); i++) {
            TimeOption option = timeOptions.get(i);
            View slot = timeSlotViews.get(i);
            boolean ended = TimeSlotUtils.isSlotEnded(selectedDate, option.value);
            boolean selected = option.value.equals(selectedTime);
            slot.setBackgroundResource(selected
                    ? R.drawable.bg_chip_orange_selected
                    : R.drawable.bg_chip_orange_normal);
            slot.setAlpha(ended ? 0.45f : 1f);

            TextView tvLabel = slot.findViewById(R.id.tvSlotLabel);
            TextView tvTime = slot.findViewById(R.id.tvSlotTime);
            TextView tvAvailable = slot.findViewById(R.id.tvSlotAvailable);
            if (ended) {
                tvLabel.setTextColor(getColor(R.color.gray_400));
                tvTime.setTextColor(getColor(R.color.gray_400));
                tvAvailable.setText(t("seats.slotEnded"));
                tvAvailable.setTextColor(getColor(R.color.gray_400));
            } else if (selected) {
                tvLabel.setTextColor(getColor(R.color.white));
                tvTime.setTextColor(getColor(R.color.orange_100));
                tvAvailable.setTextColor(getColor(R.color.orange_100));
            } else {
                tvLabel.setTextColor(getColor(R.color.gray_800));
                tvTime.setTextColor(getColor(R.color.gray_600));
                tvAvailable.setTextColor(getColor(R.color.gray_500));
            }
        }
    }

    /** 切换日期后若当前时段已结束，自动选中第一个仍可预约的时段。 */
    private void ensureSelectedTimeStillValid() {
        if (TimeSlotUtils.isSlotEnded(selectedDate, selectedTime)) {
            for (TimeOption option : timeOptions) {
                if (!TimeSlotUtils.isSlotEnded(selectedDate, option.value)) {
                    selectedTime = option.value;
                    return;
                }
            }
        }
    }

    /** 根据 selectedSeat 更新座位格子的选中勾选样式。 */
    private void refreshSeatAppearance() {
        for (SeatHolder holder : seatHolders.values()) {
            boolean isSelected = selectedSeat != null && selectedSeat == holder.seat.id;
            if (isSelected) {
                holder.background.setBackgroundResource(R.drawable.bg_seat_selected);
                holder.check.setVisibility(View.VISIBLE);
            } else {
                holder.check.setVisibility(View.GONE);
                holder.background.setBackgroundResource(getSeatBackground(holder.seat.status));
            }
        }
    }

    /** 当前选中日期的展示标签（今天/明天/MM-dd）。 */
    private String getSelectedDateLabel() {
        for (DateOption option : dateOptions) {
            if (option.value.equals(selectedDate)) {
                return option.label;
            }
        }
        return selectedDate;
    }

    /** 更新底部预约信息卡片与确认按钮文案/样式。 */
    private void updateBookingInfo() {
        if (selectedSeat == null) {
            bookingInfoCard.setVisibility(View.GONE);
            return;
        }
        bookingInfoCard.setVisibility(View.VISIBLE);
        tvBookingDate.setText(t("orders.date") + t("app.colon") + getSelectedDateLabel());
        tvBookingTime.setText(t("orders.timeSlot") + t("app.colon") + selectedTime);
        tvBookingSeat.setText(t("orders.seatNumber") + t("app.colon")
                + String.format(Locale.US, t("orders.seatNumberDisplay"), selectedSeat));
    }

    /** 格式化「剩余 N 个」文案。 */
    private String formatAvailableCount(int count) {
        return String.format(Locale.US, t("seats.availableCountFormat"), count);
    }

    /** 同步预约信息与确认按钮状态。 */
    private void updateUi() {
        updateBookingInfo();
        if (selectedSeat != null) {
            btnConfirm.setText(t("seats.confirmBooking"));
            btnConfirm.setBackgroundResource(R.drawable.bg_btn_primary);
            btnConfirm.setTextColor(getColor(R.color.white));
        } else {
            btnConfirm.setText(t("seats.selectFirst"));
            btnConfirm.setBackgroundResource(R.drawable.bg_btn_disabled);
            btnConfirm.setTextColor(getColor(R.color.gray_400));
        }
    }
}
