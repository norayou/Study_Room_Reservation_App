package com.studyroom.app.ui.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.studyroom.app.ui.fragment.OrdersTabFragment;

/** 订单页 ViewPager2 适配器：四个状态各一页。 */
public class OrdersTabPagerAdapter extends FragmentStateAdapter {

    private static final String[] STATUSES = {"pending", "ongoing", "completed", "cancelled"};

    public OrdersTabPagerAdapter(@NonNull Fragment host) {
        super(host);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return OrdersTabFragment.newInstance(STATUSES[position]);
    }

    @Override
    public int getItemCount() {
        return STATUSES.length;
    }

    public static String statusAt(int position) {
        return STATUSES[position];
    }

    public static int indexOf(String status) {
        for (int i = 0; i < STATUSES.length; i++) {
            if (STATUSES[i].equals(status)) {
                return i;
            }
        }
        return 0;
    }
}
