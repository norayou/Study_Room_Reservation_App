package com.studyroom.app.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.data.Order;
import com.studyroom.app.ui.adapter.OrderAdapter;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.OrderRepository;

import java.util.ArrayList;
import java.util.List;

/** 订单 ViewPager 单页：展示某一状态下的订单列表。 */
public class OrdersTabFragment extends BaseFragment {

    private static final String ARG_STATUS = "status";

    private String status = "pending";
    private OrderAdapter adapter;

    public static OrdersTabFragment newInstance(String status) {
        OrdersTabFragment fragment = new OrdersTabFragment();
        Bundle args = new Bundle();
        args.putString(ARG_STATUS, status);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            status = getArguments().getString(ARG_STATUS, "pending");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_orders_tab, container, false);
    }

    @Override
    protected void bindLocalizedTexts(@NonNull View view) {
        if (adapter == null) {
            RecyclerView rv = view.findViewById(R.id.rvOrders);
            rv.setLayoutManager(new LinearLayoutManager(requireContext()));
            adapter = new OrderAdapter();
            adapter.setActionListener(resolveActionListener());
            rv.setAdapter(adapter);
        } else {
            adapter.setActionListener(resolveActionListener());
        }
        refreshOrders(view);
    }

    /** 从父级 OrdersFragment 获取订单操作回调。 */
    private OrderAdapter.OnOrderActionListener resolveActionListener() {
        Fragment parent = getParentFragment();
        if (parent instanceof OrdersFragment) {
            return ((OrdersFragment) parent).getOrderActionListener();
        }
        return null;
    }

    /** 按当前状态过滤并刷新列表与空状态。 */
    public void refreshOrders() {
        View view = getView();
        if (view != null) {
            refreshOrders(view);
        }
    }

    private void refreshOrders(@NonNull View view) {
        if (adapter == null) {
            return;
        }
        List<Order> filtered = new ArrayList<>();
        for (Order order : OrderRepository.get().getOrders()) {
            if (status.equals(order.status)) {
                filtered.add(order);
            }
        }
        adapter.setOrders(filtered);

        View empty = view.findViewById(R.id.emptyOrders);
        RecyclerView rv = view.findViewById(R.id.rvOrders);
        AppSettingsManager settings = AppSettingsManager.get();
        ((TextView) view.findViewById(R.id.tvEmptyTitle)).setText(settings.t("orders.noOrders"));
        ((TextView) view.findViewById(R.id.tvEmptyHint)).setText(settings.t("orders.goBook"));
        if (filtered.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            empty.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (adapter != null) {
            adapter.stopCountdown();
        }
    }

    @Override
    public void onDestroyView() {
        if (adapter != null) {
            adapter.stopCountdown();
            adapter = null;
        }
        super.onDestroyView();
    }
}
