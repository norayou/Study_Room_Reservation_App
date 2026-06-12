package com.studyroom.app.ui.fragment;

import android.app.Dialog;
import android.content.Intent;
import android.util.Log;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.studyroom.app.R;
import com.studyroom.app.api.RoomApi;
import com.studyroom.app.api.UserApi;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.DataSync;
import com.studyroom.app.ui.ChangePasswordActivity;
import com.studyroom.app.ui.HelpActivity;
import com.studyroom.app.ui.LoginActivity;
import com.studyroom.app.ui.RulesActivity;
import com.studyroom.app.ui.MainActivity;
import com.studyroom.app.ui.SettingsActivity;
import com.studyroom.app.ui.ViolationsActivity;
import com.studyroom.app.ui.adapter.RoomAdapter;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.FavoriteRepository;
import com.studyroom.app.util.InteractionEffects;
import com.studyroom.app.util.NotificationSettingsSync;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.PrefsHelper;

import java.util.ArrayList;
import java.util.List;

/** 个人中心：用户信息、统计、设置入口与退出登录。 */
public class ProfileFragment extends BaseFragment {
    private static final String TAG = "ProfileFragment";

    private LinearLayout statsContainer;
    private View banBanner;
    private TextView tvBanTitle;
    private TextView tvBanMessage;
    private LinearLayout favoritesContainer;
    private TextView tvFavoritesEmpty;
    private TextView tvFavoritesHint;
    private TextView tvFavoritesCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    /** 每次回到个人中心时刷新远程资料与收藏。 */
    @Override
    public void onResume() {
        super.onResume();
        View view = getView();
        if (view != null) {
            loadRemoteData(view);
        }
    }

    @Override
    protected void bindLocalizedTexts(@NonNull View view) {
        AppSettingsManager settings = AppSettingsManager.get();
        ((TextView) view.findViewById(R.id.tvProfileTitle)).setText(settings.t("profile.title"));
        PrefsHelper prefs = new PrefsHelper(requireContext());
        String displayName = prefs.getDisplayName();
        if (displayName.isEmpty()) {
            displayName = settings.t("profile.defaultUser");
        }
        ((TextView) view.findViewById(R.id.tvUserName)).setText(displayName);
        String phone = prefs.getAccount().isEmpty() ? "—" : prefs.getAccount();
        ((TextView) view.findViewById(R.id.tvUserPhone)).setText(phone);

        ((TextView) view.findViewById(R.id.tvFavoritesTitle)).setText(settings.t("profile.favorites"));
        tvFavoritesEmpty = view.findViewById(R.id.tvFavoritesEmpty);
        tvFavoritesEmpty.setText(settings.t("profile.favoritesEmpty"));
        tvFavoritesHint = view.findViewById(R.id.tvFavoritesHint);
        tvFavoritesHint.setText(settings.t("profile.favoritesHint"));
        tvFavoritesCount = view.findViewById(R.id.tvFavoritesCount);
        favoritesContainer = view.findViewById(R.id.favoritesContainer);

        statsContainer = view.findViewById(R.id.statsContainer);
        statsContainer.removeAllViews();
        banBanner = view.findViewById(R.id.banBanner);
        tvBanTitle = view.findViewById(R.id.tvBanTitle);
        tvBanMessage = view.findViewById(R.id.tvBanMessage);
        bindBanBanner(false, null);

        LinearLayout menu = view.findViewById(R.id.menuContainer);
        menu.removeAllViews();
        addMenuTabItem(menu, settings.t("profile.myOrders"), R.drawable.ic_clock_orange,
                R.id.nav_orders, true);
        addMenuItem(menu, settings.t("profile.changePassword"), R.drawable.ic_lock_orange,
                ChangePasswordActivity.class, true);
        addMenuItem(menu, settings.t("profile.rules"), R.drawable.ic_book_orange,
                RulesActivity.class, true);
        addMenuItem(menu, settings.t("profile.violations"), R.drawable.ic_shield_orange,
                ViolationsActivity.class, true);
        addMenuItem(menu, settings.t("profile.settings"), R.drawable.ic_settings_orange,
                SettingsActivity.class, true);
        addMenuItem(menu, settings.t("profile.help"), R.drawable.ic_help_orange,
                HelpActivity.class, false);

        TextView tvLogout = view.findViewById(R.id.tvLogout);
        tvLogout.setText(settings.t("profile.logout"));
        MaterialCardView btnLogout = view.findViewById(R.id.btnLogout);
        InteractionEffects.apply(btnLogout, true);
        btnLogout.setOnClickListener(v -> showLogoutDialog());

        loadRemoteData(view);
    }

    /** 拉取用户资料、违规数与收藏列表并刷新统计区。 */
    private void loadRemoteData(@NonNull View view) {
        ApiTasks.run(this, () -> {
            String token = ApiTasks.token();
            org.json.JSONObject profile = UserApi.fetchProfile(token);
            if (AppSettingsManager.get().isCacheEnabled()) {
                OrderRepository.get().refreshFromApi(token);
                FavoriteRepository.get().refreshFromApi(token);
            }
            return profile;
        }, new ApiTasks.Callback<org.json.JSONObject>() {
            @Override
            public void onSuccess(org.json.JSONObject profile) {
                try {
                    PrefsHelper prefs = new PrefsHelper(requireContext());
                    prefs.saveUserProfile(
                            profile.getLong("id"),
                            profile.getString("account"),
                            profile.getString("displayName"));
                    String displayName = profile.getString("displayName");
                    if (displayName.isEmpty()) {
                        displayName = AppSettingsManager.get().t("profile.defaultUser");
                    }
                    ((TextView) view.findViewById(R.id.tvUserName)).setText(displayName);
                    ((TextView) view.findViewById(R.id.tvUserPhone)).setText(profile.getString("account"));
                    NotificationSettingsSync.applyFromProfile(profile);
                    int totalStudyMinutes = profile.optInt("totalStudyMinutes", -1);
                    if (totalStudyMinutes < 0) {
                        totalStudyMinutes = profile.optInt("totalStudyHours", 0) * 60;
                    }
                    bindStats(
                            profile.optInt("monthlyBookings", 0),
                            totalStudyMinutes,
                            profile.optInt("creditScore", 100));
                    bindBanBanner(
                            profile.optBoolean("bookingBanned", false),
                            profile.optString("bookingBannedUntil", null));
                    bindFavorites(view);
                } catch (Exception e) {
                    Log.w(TAG, "Failed to bind profile data", e);
                }
            }

            @Override
            public void onError(String message) {
                bindFavorites(view);
            }
        });
    }

    /** 禁约期内展示提示条（数据来自 /users/me）。 */
    private void bindBanBanner(boolean bookingBanned, @Nullable String banUntil) {
        if (banBanner == null || tvBanTitle == null || tvBanMessage == null) {
            return;
        }
        if (!bookingBanned || banUntil == null || banUntil.isEmpty()) {
            banBanner.setVisibility(View.GONE);
            return;
        }
        AppSettingsManager settings = AppSettingsManager.get();
        tvBanTitle.setText(settings.t("profile.bookingBanTitle"));
        tvBanMessage.setText(String.format(
                java.util.Locale.US,
                settings.t("profile.bookingBanMessage"),
                banUntil));
        banBanner.setVisibility(View.VISIBLE);
    }

    /** 渲染学习时长、预约次数、信用分等统计卡片（数据来自 /users/me）。 */
    private void bindStats(int monthlyBookings, int totalStudyMinutes, int creditScore) {
        if (statsContainer == null) {
            return;
        }
        statsContainer.removeAllViews();
        AppSettingsManager settings = AppSettingsManager.get();
        addStat(statsContainer, settings.t("profile.monthlyBookings"), String.valueOf(monthlyBookings),
                R.drawable.bg_icon_box_orange, R.drawable.ic_calendar_white);
        String totalDuration = com.studyroom.app.util.TimeSlotUtils.formatDurationMinutes(
                totalStudyMinutes, settings.getLanguage());
        addStat(statsContainer, settings.t("profile.totalHours"), totalDuration,
                R.drawable.bg_icon_box_blue, R.drawable.ic_clock_white);
        addStat(statsContainer, settings.t("profile.creditScore"), String.valueOf(creditScore),
                R.drawable.bg_icon_box_green, R.drawable.ic_trending_up_white);
    }

    /** 渲染收藏自习室横向列表或空状态。 */
    private void bindFavorites(@NonNull View view) {
        if (favoritesContainer == null) {
            favoritesContainer = view.findViewById(R.id.favoritesContainer);
            tvFavoritesEmpty = view.findViewById(R.id.tvFavoritesEmpty);
            tvFavoritesHint = view.findViewById(R.id.tvFavoritesHint);
            tvFavoritesCount = view.findViewById(R.id.tvFavoritesCount);
        }
        ApiTasks.run(this, () -> {
            List<StudyRoom> result = new ArrayList<>();
            List<StudyRoom> allRooms = RoomApi.listRooms(ApiTasks.token(), null, null);
            for (int id : FavoriteRepository.get().getFavoriteIds()) {
                for (StudyRoom room : allRooms) {
                    if (room.id == id) {
                        result.add(room);
                        break;
                    }
                }
            }
            return result;
        }, new ApiTasks.Callback<List<StudyRoom>>() {
            @Override
            public void onSuccess(List<StudyRoom> favoriteRooms) {
                favoritesContainer.removeAllViews();
                if (favoriteRooms.isEmpty()) {
                    tvFavoritesCount.setText("");
                    tvFavoritesEmpty.setVisibility(View.VISIBLE);
                    tvFavoritesHint.setVisibility(View.VISIBLE);
                    return;
                }
                tvFavoritesEmpty.setVisibility(View.GONE);
                tvFavoritesHint.setVisibility(View.GONE);
                tvFavoritesCount.setText("(" + favoriteRooms.size() + ")");
                LayoutInflater inflater = LayoutInflater.from(requireContext());
                for (StudyRoom room : favoriteRooms) {
                    View card = inflater.inflate(R.layout.item_room_card, favoritesContainer, false);
                    RoomAdapter.bindRoom(card, room, RoomAdapter.DisplayMode.HOME);
                    favoritesContainer.addView(card);
                }
            }

            @Override
            public void onError(String message) {
                favoritesContainer.removeAllViews();
                tvFavoritesCount.setText("");
                tvFavoritesEmpty.setVisibility(View.VISIBLE);
                tvFavoritesHint.setVisibility(View.VISIBLE);
            }
        });
    }

    /** 向统计区添加一块数据展示卡片。 */
    private void addStat(LinearLayout parent, String label, String value, int boxBg, int iconRes) {
        View item = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_profile_stat, parent, false);
        item.findViewById(R.id.statIconBox).setBackgroundResource(boxBg);
        ((ImageView) item.findViewById(R.id.ivStatIcon)).setImageResource(iconRes);
        ((TextView) item.findViewById(R.id.tvStatValue)).setText(value);
        ((TextView) item.findViewById(R.id.tvStatLabel)).setText(label);
        parent.addView(item);
    }

    /** 向菜单列表添加一项，点击后切换主界面底部 Tab。 */
    private void addMenuTabItem(LinearLayout parent, String label, int iconRes,
                                int tabMenuId, boolean showDivider) {
        View item = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_profile_menu, parent, false);
        ((ImageView) item.findViewById(R.id.ivMenuIcon)).setImageResource(iconRes);
        ((TextView) item.findViewById(R.id.tvMenuLabel)).setText(label);
        InteractionEffects.apply(item);
        item.setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectTab(tabMenuId);
            }
        });
        parent.addView(item);
        if (showDivider) {
            addMenuDivider(parent);
        }
    }

    /** 向菜单列表添加一项入口（设置/帮助/规则等）。 */
    private void addMenuItem(LinearLayout parent, String label, int iconRes,
                             Class<?> activity, boolean showDivider) {
        View item = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_profile_menu, parent, false);
        ((ImageView) item.findViewById(R.id.ivMenuIcon)).setImageResource(iconRes);
        ((TextView) item.findViewById(R.id.tvMenuLabel)).setText(label);
        InteractionEffects.apply(item);
        item.setOnClickListener(v -> startActivity(new Intent(requireContext(), activity)));
        parent.addView(item);
        if (showDivider) {
            addMenuDivider(parent);
        }
    }

    private void addMenuDivider(LinearLayout parent) {
        View divider = new View(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1);
        int margin = (int) (16 * getResources().getDisplayMetrics().density);
        lp.setMargins(margin, 0, margin, 0);
        divider.setLayoutParams(lp);
        divider.setBackgroundColor(getResources().getColor(R.color.gray_100, null));
        parent.addView(divider);
    }

    /** 弹出退出登录确认对话框。 */
    private void showLogoutDialog() {
        AppSettingsManager settings = AppSettingsManager.get();
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_logout, null);
        dialog.setContentView(content);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialog.getWindow().setDimAmount(0.5f);
            dialog.getWindow().setLayout(
                    (int) (320 * getResources().getDisplayMetrics().density),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        ((TextView) content.findViewById(R.id.tvLogoutTitle))
                .setText(settings.t("profile.logoutConfirm"));
        ((TextView) content.findViewById(R.id.tvLogoutMessage))
                .setText(settings.t("profile.logoutMessage"));
        TextView btnCancel = content.findViewById(R.id.btnCancel);
        TextView btnConfirm = content.findViewById(R.id.btnConfirm);
        btnCancel.setText(settings.t("app.cancel"));
        btnConfirm.setText(settings.t("app.confirm"));
        InteractionEffects.apply(btnCancel);
        InteractionEffects.apply(btnConfirm);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            new PrefsHelper(requireContext()).clearAll();
            DataSync.clearAll();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            requireActivity().finish();
        });
        dialog.show();
    }
}
