package com.studyroom.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.studyroom.app.R;
import com.studyroom.app.ui.fragment.HomeFragment;
import com.studyroom.app.ui.fragment.MessagesFragment;
import com.studyroom.app.ui.fragment.OrdersFragment;
import com.studyroom.app.ui.fragment.ProfileFragment;
import com.studyroom.app.ui.fragment.StudyRoomListFragment;
import com.studyroom.app.api.ApiException;
import com.studyroom.app.api.AuthApi;
import com.studyroom.app.api.AuthResult;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.DataSync;
import com.studyroom.app.util.PrefsHelper;
import com.studyroom.app.util.SessionManager;

/**
 * 登录后主界面：底部导航切换四大 Fragment，并支持从预约成功页跳转到指定 Tab。
 */
public class MainActivity extends BaseActivity {
    private static final String TAG = "MainActivity";

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 未登录则重定向到登录页
        if (!new PrefsHelper(this).isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        // 后台同步订单与收藏，避免阻塞 UI 线程
        PrefsHelper prefs = new PrefsHelper(this);
        String token = prefs.getToken();
        new Thread(() -> {
            try {
                AuthResult refreshed = AuthApi.refresh(token);
                prefs.setToken(refreshed.token);
                DataSync.syncAll(refreshed.token);
            } catch (ApiException e) {
                if (e.isUnauthorized()) {
                    runOnUiThread(() -> SessionManager.get().forceLogout(MainActivity.this));
                }
            } catch (Exception e) {
                Log.w(TAG, "Startup data sync failed", e);
            }
        }).start();
        bottomNav = findViewById(R.id.bottomNav);
        updateBottomNavLabels(bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            clearBackStack();
            Fragment fragment;
            int id = item.getItemId();
            if (id == R.id.nav_orders) {
                fragment = createOrdersFragment();
            } else if (id == R.id.nav_messages) {
                fragment = new MessagesFragment();
            } else if (id == R.id.nav_profile) {
                fragment = new ProfileFragment();
            } else {
                fragment = new HomeFragment();
            }
            showTabFragment(fragment);
            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                    getSupportFragmentManager().popBackStack();
                } else {
                    setEnabled(false);
                    MainActivity.super.onBackPressed();
                }
            }
        });

        if (savedInstanceState == null) {
            // 支持 Intent 指定初始 Tab（如预约成功后打开「待签到」）
            int tab = getIntent().getIntExtra("selectTab", R.id.nav_home);
            if (tab == R.id.nav_home) {
                showTabFragment(new HomeFragment());
            }
            bottomNav.setSelectedItemId(tab);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav != null) {
            updateBottomNavLabels(bottomNav);
        }
        refreshTokenSilently();
        new Thread(() -> com.studyroom.app.util.NotificationSettingsSync.pushToServer(this)).start();
    }

    /** 后台静默续期 JWT，失败且 401 时统一登出。 */
    private void refreshTokenSilently() {
        PrefsHelper prefs = new PrefsHelper(this);
        String token = prefs.getToken();
        if (token.isEmpty()) {
            return;
        }
        new Thread(() -> {
            try {
                AuthResult result = AuthApi.refresh(token);
                prefs.setToken(result.token);
            } catch (ApiException e) {
                if (e.isUnauthorized()) {
                    runOnUiThread(() -> SessionManager.get().forceLogout(MainActivity.this));
                }
            } catch (Exception e) {
                Log.w(TAG, "Silent token refresh failed", e);
            }
        }).start();
    }

    /** 从首页进入自习室列表，压入返回栈以保留底部导航。 */
    public void openRoomList() {
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        tx.setCustomAnimations(
                R.anim.slide_in_right,
                R.anim.slide_out_left,
                R.anim.slide_in_left,
                R.anim.slide_out_right
        );
        tx.replace(R.id.fragmentContainer, new StudyRoomListFragment());
        tx.addToBackStack("rooms");
        tx.commit();
    }

    /** 从外部（如预约成功页）切换底部导航 Tab。 */
    public void selectTab(int menuItemId) {
        clearBackStack();
        bottomNav.setSelectedItemId(menuItemId);
    }

    /** 创建订单 Fragment，并消费一次性 extra「ordersTab」指定子 Tab。 */
    private OrdersFragment createOrdersFragment() {
        OrdersFragment fragment = new OrdersFragment();
        String tab = getIntent().getStringExtra("ordersTab");
        if (tab != null) {
            Bundle args = new Bundle();
            args.putString("activeStatus", tab);
            fragment.setArguments(args);
            getIntent().removeExtra("ordersTab");
        }
        return fragment;
    }

    /** 切换底部 Tab 前先清空自习室列表等二级页面栈。 */
    private void clearBackStack() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
    }

    /** 替换 fragmentContainer 为指定 Tab 根 Fragment（无返回栈动画）。 */
    private void showTabFragment(@NonNull Fragment fragment) {
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        tx.replace(R.id.fragmentContainer, fragment);
        tx.commit();
    }

    /** 语言切换后刷新底部导航菜单标题。 */
    private void updateBottomNavLabels(BottomNavigationView bottomNav) {
        AppSettingsManager settings = AppSettingsManager.get();
        bottomNav.getMenu().findItem(R.id.nav_home).setTitle(settings.t("nav.home"));
        bottomNav.getMenu().findItem(R.id.nav_orders).setTitle(settings.t("nav.orders"));
        bottomNav.getMenu().findItem(R.id.nav_messages).setTitle(settings.t("nav.messages"));
        bottomNav.getMenu().findItem(R.id.nav_profile).setTitle(settings.t("nav.profile"));
    }
}
