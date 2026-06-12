package com.studyroom.app.ui.fragment;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.studyroom.app.R;
import com.studyroom.app.data.Order;
import com.studyroom.app.ui.SeatSelectionActivity;
import com.studyroom.app.ui.adapter.OrderAdapter;
import com.studyroom.app.ui.adapter.OrdersTabPagerAdapter;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.ClockUiBinder;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.RoomMapper;
import com.studyroom.app.util.TimeSlotUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 我的订单：顶部 Tab + ViewPager2 分页展示 pending/ongoing/completed/cancelled。
 */
public class OrdersFragment extends BaseFragment {
    private static final String[] STATUSES = {"pending", "ongoing", "completed", "cancelled"};
    private static final int[] TAB_ICONS = {
            R.drawable.ic_alert_white,
            R.drawable.ic_clock_white,
            R.drawable.ic_check_circle_white,
            R.drawable.ic_x_white
    };

    private String activeStatus = "pending";
    private final List<View> tabViews = new ArrayList<>();
    private Runnable clockUpdater;
    private ViewPager2 viewPager;
    private OrdersTabPagerAdapter pagerAdapter;
    private OrderAdapter.OnOrderActionListener orderActionListener;
    private boolean viewPagerInitialized;
    private final ViewPager2.OnPageChangeCallback pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            activeStatus = OrdersTabPagerAdapter.statusAt(position);
            refreshTabs();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_orders, container, false);
    }

    @Override
    protected void bindLocalizedTexts(@NonNull View view) {
        if (getArguments() != null && getArguments().containsKey("activeStatus")) {
            activeStatus = getArguments().getString("activeStatus", "pending");
            getArguments().remove("activeStatus");
        }

        AppSettingsManager settings = AppSettingsManager.get();
        ((TextView) view.findViewById(R.id.tvOrdersTitle)).setText(settings.t("orders.title"));

        TextView tvAppClock = view.findViewById(R.id.tvAppClock);
        if (tvAppClock != null) {
            ClockUiBinder.unbind(clockUpdater);
            clockUpdater = ClockUiBinder.bind(tvAppClock);
        }

        buildTabs(view);
        setupViewPager(view);
    }

    /** 供子 Fragment 绑定订单操作回调。 */
    public OrderAdapter.OnOrderActionListener getOrderActionListener() {
        if (orderActionListener == null) {
            orderActionListener = createOrderActionListener();
        }
        return orderActionListener;
    }

    private void buildTabs(@NonNull View view) {
        LinearLayout tabs = view.findViewById(R.id.tabContainer);
        tabs.removeAllViews();
        tabViews.clear();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        AppSettingsManager settings = AppSettingsManager.get();
        for (int i = 0; i < STATUSES.length; i++) {
            String status = STATUSES[i];
            View tab = inflater.inflate(R.layout.item_order_tab, tabs, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            int margin = (int) (2 * getResources().getDisplayMetrics().density);
            lp.setMargins(margin, 0, margin, 0);
            tab.setLayoutParams(lp);

            ((ImageView) tab.findViewById(R.id.ivTabIcon)).setImageResource(TAB_ICONS[i]);
            ((TextView) tab.findViewById(R.id.tvTabLabel)).setText(settings.t("orders." + status));
            int tabIndex = i;
            tab.setOnClickListener(v -> {
                if (viewPager != null) {
                    viewPager.setCurrentItem(tabIndex, true);
                }
            });
            tabs.addView(tab);
            tabViews.add(tab);
        }
        refreshTabs();
    }

    private void setupViewPager(@NonNull View view) {
        viewPager = view.findViewById(R.id.vpOrders);
        if (!viewPagerInitialized) {
            pagerAdapter = new OrdersTabPagerAdapter(this);
            viewPager.setAdapter(pagerAdapter);
            viewPager.setOffscreenPageLimit(1);
            viewPager.registerOnPageChangeCallback(pageChangeCallback);
            viewPagerInitialized = true;
        }
        viewPager.setCurrentItem(OrdersTabPagerAdapter.indexOf(activeStatus), false);
        refreshTabs();
        reloadOrders();
    }

    private OrderAdapter.OnOrderActionListener createOrderActionListener() {
        return new OrderAdapter.OnOrderActionListener() {
            @Override
            public void onCheckIn(Order order) {
                runOrderAction(() -> OrderRepository.get().checkIn(ApiTasks.token(), order.id),
                        "toast.checkInSuccess", "ongoing");
            }

            @Override
            public void onCancel(Order order) {
                runOrderAction(() -> OrderRepository.get().cancel(ApiTasks.token(), order.id),
                        "toast.cancelSuccess", "cancelled");
            }

            @Override
            public void onExtend(Order order) {
                boolean canExtend = order.canExtend != null
                        ? order.canExtend
                        : TimeSlotUtils.canExtendTimeSlot(order.timeSlot);
                if (!canExtend) {
                    if (TimeSlotUtils.isEveningMaxSlot(order.timeSlot)) {
                        toast("toast.extendEveningMax");
                    } else {
                        toast("toast.extendFailed");
                    }
                    return;
                }
                String lang = AppSettingsManager.get().getLanguage();
                ApiTasks.run(requireActivity(), () ->
                                OrderRepository.get().extend(ApiTasks.token(), order.id, lang),
                        new ApiTasks.Callback<TimeSlotUtils.ExtendResult>() {
                            @Override
                            public void onSuccess(TimeSlotUtils.ExtendResult result) {
                                AppSettingsManager settings = AppSettingsManager.get();
                                toast(settings.t("toast.extendSuccess") + "："
                                        + TimeSlotUtils.buildExtendToast(settings.getLanguage(), result));
                                reloadOrders();
                            }

                            @Override
                            public void onError(String message) {
                                toast(mapError(message, "toast.extendFailed"));
                            }
                        });
            }

            @Override
            public void onRelease(Order order) {
                String lang = AppSettingsManager.get().getLanguage();
                runOrderAction(() -> OrderRepository.get().release(ApiTasks.token(), order.id, lang),
                        "toast.releaseSuccess", "completed");
            }

            @Override
            public void onBookAgain(Order order) {
                int roomId = OrderRepository.get().getRoomIdForBookAgain(order.id);
                startActivity(new Intent(requireContext(), SeatSelectionActivity.class)
                        .putExtra("roomId", roomId)
                        .putExtra("roomName", RoomMapper.roomName(roomId)));
            }
        };
    }

    /** 在后台线程执行的订单 API 调用。 */
    private interface OrderAction {
        Order run() throws Exception;
    }

    /** 统一执行订单操作并在成功后切换到对应 Tab。 */
    private void runOrderAction(OrderAction action, String successKey, String nextTab) {
        ApiTasks.run(requireActivity(), action::run, new ApiTasks.Callback<Order>() {
            @Override
            public void onSuccess(Order order) {
                toast(successKey);
                selectTab(nextTab);
                reloadOrders();
            }

            @Override
            public void onError(String message) {
                toast(mapError(message, successKey));
            }
        });
    }

    private void selectTab(String status) {
        activeStatus = status;
        if (viewPager != null) {
            viewPager.setCurrentItem(OrdersTabPagerAdapter.indexOf(status), true);
        }
        refreshTabs();
    }

    /** 将后端错误码映射为本地化 Toast 文案。 */
    private String mapError(String message, String fallbackKey) {
        if (message == null) {
            return AppSettingsManager.get().t(fallbackKey);
        }
        if (message.contains("CHECK_IN_NOT_TODAY")) {
            return AppSettingsManager.get().t("toast.checkInNotToday");
        }
        if (message.contains("CHECK_IN_TOO_EARLY")) {
            return AppSettingsManager.get().t("toast.checkInTooEarly");
        }
        if (message.contains("CHECK_IN_TOO_LATE")) {
            return AppSettingsManager.get().t("toast.checkInTooLate");
        }
        if (message.contains("SEAT_ALREADY_BOOKED")) {
            return AppSettingsManager.get().t("toast.seatAlreadyBooked");
        }
        if (message.contains("USER_SLOT_ALREADY_BOOKED")) {
            return AppSettingsManager.get().t("toast.userSlotAlreadyBooked");
        }
        if (message.contains("CANCEL_NOT_ALLOWED")) {
            return AppSettingsManager.get().t("toast.cancelNotAllowed");
        }
        if (message.contains("RELEASE_NOT_ALLOWED")) {
            return AppSettingsManager.get().t("toast.releaseNotAllowed");
        }
        if (message.contains("EXTEND_FAILED")) {
            return AppSettingsManager.get().t("toast.extendFailed");
        }
        return message;
    }

    /** 从服务端刷新订单缓存并更新各 Tab 页。 */
    private void reloadOrders() {
        ApiTasks.run(this, () -> {
            OrderRepository.get().refreshFromApi(ApiTasks.token());
            OrderRepository.get().refreshLocalizedNames();
            return OrderRepository.get().getOrders();
        }, new ApiTasks.Callback<List<Order>>() {
            @Override
            public void onSuccess(List<Order> orders) {
                refreshAllTabFragments();
            }

            @Override
            public void onError(String message) {
                refreshAllTabFragments();
            }
        });
    }

    private void refreshAllTabFragments() {
        for (Fragment child : getChildFragmentManager().getFragments()) {
            if (child instanceof OrdersTabFragment && child.isAdded()) {
                ((OrdersTabFragment) child).refreshOrders();
            }
        }
    }

    /** 显示短时 Toast（key 为 i18n 键）。 */
    private void toast(String key) {
        Toast.makeText(requireContext(), AppSettingsManager.get().t(key), Toast.LENGTH_SHORT).show();
    }

    /** 高亮当前选中的订单状态 Tab。 */
    private void refreshTabs() {
        int orange = ContextCompat.getColor(requireContext(), R.color.orange_500);
        for (int i = 0; i < tabViews.size(); i++) {
            View tab = tabViews.get(i);
            boolean active = STATUSES[i].equals(activeStatus);
            tab.setBackgroundResource(active ? R.drawable.bg_orders_tab_active : android.R.color.transparent);
            ImageView icon = tab.findViewById(R.id.ivTabIcon);
            TextView label = tab.findViewById(R.id.tvTabLabel);
            if (active) {
                icon.setColorFilter(orange);
                label.setTextColor(orange);
            } else {
                icon.setColorFilter(Color.WHITE);
                label.setTextColor(Color.WHITE);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            reloadOrders();
        }
    }

    @Override
    public void onDestroyView() {
        if (viewPager != null) {
            viewPager.unregisterOnPageChangeCallback(pageChangeCallback);
            viewPager = null;
        }
        pagerAdapter = null;
        viewPagerInitialized = false;
        orderActionListener = null;
        ClockUiBinder.unbind(clockUpdater);
        clockUpdater = null;
        tabViews.clear();
        super.onDestroyView();
    }
}
