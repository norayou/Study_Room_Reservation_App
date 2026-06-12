package com.studyroom.app.ui.fragment;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.api.RoomApi;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.ui.MainActivity;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.ui.adapter.RoomAdapter;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.ClockUiBinder;
import com.studyroom.app.util.InteractionEffects;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.ThemeHelper;

/** 首页：展示欢迎语、时钟、热门自习室列表与快捷入口。 */
public class HomeFragment extends BaseFragment {
    private RoomAdapter roomAdapter;
    private boolean themeToggleInitialized;
    private Runnable clockUpdater;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    protected void bindLocalizedTexts(@NonNull View view) {
        AppSettingsManager settings = AppSettingsManager.get();
        ((TextView) view.findViewById(R.id.tvWelcome)).setText(settings.t("home.welcome") + " 👋");
        ((TextView) view.findViewById(R.id.tvStartStudy)).setText(settings.t("home.startStudy"));
        ((TextView) view.findViewById(R.id.tvHotRooms)).setText(settings.t("home.hotRooms"));
        TextView tvViewAll = view.findViewById(R.id.tvViewAll);
        tvViewAll.setText(settings.t("home.viewAll") + " →");
        ColorStateList linkColors = ContextCompat.getColorStateList(requireContext(), R.color.text_link_orange);
        tvViewAll.setTextColor(linkColors);
        ((TextView) view.findViewById(R.id.tvTodayTip)).setText(settings.t("home.todayTip"));
        ((TextView) view.findViewById(R.id.tvCheckInReminder)).setText(settings.t("home.checkInReminder"));
        ((TextView) view.findViewById(R.id.tvCheckInDetail)).setText(settings.t("home.checkInDetail"));

        TextView tvAppClock = view.findViewById(R.id.tvAppClock);
        if (tvAppClock != null) {
            ClockUiBinder.unbind(clockUpdater);
            clockUpdater = ClockUiBinder.bind(tvAppClock);
        }

        View btnThemeToggle = view.findViewById(R.id.btnThemeToggle);
        btnThemeToggle.setContentDescription(settings.t("settings.darkMode"));
        if (!themeToggleInitialized) {
            themeToggleInitialized = true;
            InteractionEffects.apply(btnThemeToggle);
            btnThemeToggle.setOnClickListener(v -> {
                AppSettingsManager mgr = AppSettingsManager.get();
                boolean dark = !mgr.isDarkMode();
                mgr.setDarkMode(dark);
                if (requireActivity() instanceof AppCompatActivity) {
                    ThemeHelper.applyTheme((AppCompatActivity) requireActivity(), dark);
                }
                updateBookIcon(view);
            });
        }
        updateBookIcon(view);

        InteractionEffects.apply(tvViewAll);
        tvViewAll.setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).openRoomList();
            }
        });

        LinearLayout quickActions = view.findViewById(R.id.quickActions);
        quickActions.removeAllViews();
        Runnable openRooms = () -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).openRoomList();
            }
        };
        addQuickAction(quickActions, settings.t("home.findRoom"),
                R.drawable.ic_search_white, R.drawable.bg_icon_box_orange, openRooms);
        addQuickAction(quickActions, settings.t("home.myOrders"),
                R.drawable.ic_clock_white, R.drawable.bg_icon_box_amber,
                () -> {
                    if (requireActivity() instanceof MainActivity) {
                        ((MainActivity) requireActivity()).selectTab(R.id.nav_orders);
                    }
                });
        addQuickAction(quickActions, settings.t("home.quickBook"),
                R.drawable.ic_zap_white, R.drawable.bg_icon_box_yellow, openRooms);

        RecyclerView rv = view.findViewById(R.id.rvHotRooms);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        roomAdapter = new RoomAdapter(new java.util.ArrayList<>(), RoomAdapter.DisplayMode.HOME);
        rv.setAdapter(roomAdapter);
        loadHotRooms();
    }

    /** 拉取热门自习室并刷新横向列表。 */
    private void loadHotRooms() {
        if (roomAdapter == null || getActivity() == null) {
            return;
        }
        ApiTasks.run(this, () -> RoomApi.listHotRooms(ApiTasks.token(), null, null),
                new ApiTasks.Callback<java.util.List<StudyRoom>>() {
                    @Override
                    public void onSuccess(java.util.List<StudyRoom> rooms) {
                        roomAdapter.updateRooms(rooms);
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHotRooms();
    }

    @Override
    public void onDestroyView() {
        ClockUiBinder.unbind(clockUpdater);
        clockUpdater = null;
        themeToggleInitialized = false;
        super.onDestroyView();
    }

    /** 按深色模式切换首页书本装饰图标。 */
    private void updateBookIcon(@NonNull View view) {
        ImageView ivBook = view.findViewById(R.id.ivBookIcon);
        if (ivBook == null) {
            return;
        }
        boolean dark = AppSettingsManager.get().isDarkMode();
        ivBook.setImageResource(dark ? R.drawable.ic_book_closed_white : R.drawable.ic_book_white);
    }

    /** 向快捷入口区添加一个等宽按钮（预约/订单等）。 */
    private void addQuickAction(LinearLayout parent, String label, int iconRes, int boxBgRes,
                                Runnable action) {
        View item = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_quick_action, parent, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        int margin = (int) (6 * getResources().getDisplayMetrics().density);
        lp.setMargins(margin, 0, margin, 0);
        item.setLayoutParams(lp);

        FrameLayout iconBox = item.findViewById(R.id.iconBox);
        iconBox.setBackgroundResource(boxBgRes);
        ((ImageView) item.findViewById(R.id.ivIcon)).setImageResource(iconRes);
        ((TextView) item.findViewById(R.id.tvLabel)).setText(label);
        InteractionEffects.apply(item);
        item.setOnClickListener(v -> action.run());
        parent.addView(item);
    }
}
