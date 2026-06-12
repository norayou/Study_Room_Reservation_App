package com.studyroom.app.ui;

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
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;

import com.studyroom.app.R;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.InteractionEffects;
import com.studyroom.app.util.NotificationSettingsSync;
import com.studyroom.app.util.PrefsHelper;
import com.studyroom.app.util.ThemeHelper;

/** 应用设置：深色模式、语言、通知与缓存开关，修改后写入 SharedPreferences。 */
public class SettingsActivity extends BaseActivity {
  private static final String TAG = "SettingsActivity";

  private AppSettingsManager settings;
  private TextView btnLanguage;
  private TextView tvDarkModeSubtitle;
  private SwitchCompat darkSwitch;
  /** 防止代码回填 Switch 状态时触发重复监听。 */
  private boolean syncingSwitches;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_settings);
    settings = AppSettingsManager.get();

    View btnBack = findViewById(R.id.btnBack);
    InteractionEffects.apply(btnBack);
    btnBack.setOnClickListener(v -> finish());

    ((TextView) findViewById(R.id.tvTitle)).setText(t("settings.title"));
    ((TextView) findViewById(R.id.tvSectionNotifications)).setText(t("settings.notifications"));
    ((TextView) findViewById(R.id.tvSectionDisplay)).setText(t("settings.display"));
    ((TextView) findViewById(R.id.tvSectionData)).setText(t("settings.data"));
    ((TextView) findViewById(R.id.tvAboutTitle)).setText(t("settings.about"));
    ((TextView) findViewById(R.id.tvVersion)).setText(t("settings.version"));
    ((TextView) findViewById(R.id.tvCopyright)).setText(t("settings.copyright"));
    ((TextView) findViewById(R.id.tvLanguageTitle)).setText(t("settings.language"));
    ((TextView) findViewById(R.id.tvLanguageDesc)).setText(t("settings.languageDesc"));
    ((TextView) findViewById(R.id.btnClearCache)).setText(t("settings.clearCache"));

    btnLanguage = findViewById(R.id.btnLanguage);
    btnLanguage.setText(currentLangName());
    InteractionEffects.apply(btnLanguage);
    btnLanguage.setOnClickListener(v -> showLanguageDialog());

    TextView btnClearCache = findViewById(R.id.btnClearCache);
    InteractionEffects.apply(btnClearCache);
    btnClearCache.setOnClickListener(v -> showClearCacheDialog());

    bindToggleRow(R.id.rowNotifications, t("settings.receiveNotifications"),
        t("settings.receiveNotificationsDesc"), settings.isNotifications(),
        R.drawable.bg_switch_track_orange, (checked) -> onNotificationSettingChanged(
                () -> settings.setNotifications(checked)));

    bindToggleRow(R.id.rowReminder15, t("settings.reminder15min"),
        t("settings.reminder15minDesc"), settings.isReminder15Min(),
        R.drawable.bg_switch_track_orange, (checked) -> onNotificationSettingChanged(
                () -> settings.setReminder15Min(checked)));

    bindToggleRow(R.id.rowReminderStart, t("settings.reminderStart"),
        t("settings.reminderStartDesc"), settings.isReminderStart(),
        R.drawable.bg_switch_track_orange, (checked) -> onNotificationSettingChanged(
                () -> settings.setReminderStart(checked)));

    View darkRow = findViewById(R.id.rowDarkMode);
    TextView darkTitle = darkRow.findViewById(R.id.tvTitle);
    darkTitle.setText(t("settings.darkMode"));
    darkTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_moon_gray, 0, 0, 0);
    darkTitle.setCompoundDrawablePadding((int) (8 * getResources().getDisplayMetrics().density));
    tvDarkModeSubtitle = darkRow.findViewById(R.id.tvSubtitle);
    darkSwitch = darkRow.findViewById(R.id.switchToggle);
    styleSwitch(darkSwitch, R.drawable.bg_switch_track_blue);
    bindDarkModeSwitch();

    bindToggleRow(R.id.rowAutoRefresh, t("settings.autoRefresh"),
        t("settings.autoRefreshDesc"), settings.isAutoRefresh(),
        R.drawable.bg_switch_track_green, settings::setAutoRefresh);

    bindToggleRow(R.id.rowCache, t("settings.cache"),
        t("settings.cacheDesc"), settings.isCacheEnabled(),
        R.drawable.bg_switch_track_green, settings::setCacheEnabled);
  }

  /** 配置变更恢复后重新同步 Switch 状态，避免与内存设置不一致。 */
  @Override
  protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
    super.onRestoreInstanceState(savedInstanceState);
    syncAllSwitchStates();
  }

  @Override
  protected void onResume() {
    super.onResume();
    syncAllSwitchStates();
  }

  /** 绑定深色模式开关：写入设置并即时应用主题。 */
  private void bindDarkModeSwitch() {
    registerSettingSwitch(darkSwitch);
    syncSwitchState(darkSwitch, settings.isDarkMode());
    updateDarkModeSubtitle(settings.isDarkMode());
    darkSwitch.setOnCheckedChangeListener((buttonView, checked) -> {
      if (syncingSwitches) {
        return;
      }
      settings.setDarkMode(checked);
      updateDarkModeSubtitle(checked);
      darkSwitch.post(() -> ThemeHelper.applyTheme(SettingsActivity.this, checked));
    });
  }

  /** 从 AppSettingsManager 回填各 Switch 状态（避免触发业务监听）。 */
  private void syncAllSwitchStates() {
    syncingSwitches = true;
    syncSwitchState(findSwitch(R.id.rowNotifications), settings.isNotifications());
    syncSwitchState(findSwitch(R.id.rowReminder15), settings.isReminder15Min());
    syncSwitchState(findSwitch(R.id.rowReminderStart), settings.isReminderStart());
    if (darkSwitch != null) {
      syncSwitchState(darkSwitch, settings.isDarkMode());
      updateDarkModeSubtitle(settings.isDarkMode());
    }
    syncSwitchState(findSwitch(R.id.rowAutoRefresh), settings.isAutoRefresh());
    syncSwitchState(findSwitch(R.id.rowCache), settings.isCacheEnabled());
    syncingSwitches = false;
  }

  /** 从设置行布局中取出 SwitchCompat。 */
  private SwitchCompat findSwitch(int rowId) {
    View row = findViewById(rowId);
    return row == null ? null : row.findViewById(R.id.switchToggle);
  }

  /** 关闭 Switch 状态保存，避免与 SharedPreferences 双写冲突。 */
  private void registerSettingSwitch(SwitchCompat toggle) {
    if (toggle != null) {
      toggle.setSaveEnabled(false);
    }
  }

  /** 仅在状态不一致时更新 Switch，并跳转到当前 drawable 帧。 */
  private void syncSwitchState(SwitchCompat toggle, boolean checked) {
    if (toggle == null) {
      return;
    }
    if (toggle.isChecked() != checked) {
      toggle.setChecked(checked);
    }
    toggle.jumpDrawablesToCurrentState();
  }

  private void onNotificationSettingChanged(Runnable persist) {
    persist.run();
    new Thread(() -> NotificationSettingsSync.pushToServer(this)).start();
  }

  /** 绑定一行带标题/副标题的开关设置项。 */
  private void bindToggleRow(int rowId, String title, String subtitle, boolean checked,
                           int trackDrawable, ToggleListener listener) {
    View row = findViewById(rowId);
    ((TextView) row.findViewById(R.id.tvTitle)).setText(title);
    ((TextView) row.findViewById(R.id.tvSubtitle)).setText(subtitle);
    SwitchCompat toggle = row.findViewById(R.id.switchToggle);
    styleSwitch(toggle, trackDrawable);
    registerSettingSwitch(toggle);
    syncSwitchState(toggle, checked);
    toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
      if (syncingSwitches) {
        return;
      }
      listener.onChanged(isChecked);
    });
  }

  /** 统一设置 Switch 的 thumb/track drawable。 */
  private void styleSwitch(SwitchCompat toggle, int trackDrawable) {
    toggle.setThumbDrawable(ContextCompat.getDrawable(this, R.drawable.bg_switch_thumb));
    toggle.setTrackDrawable(ContextCompat.getDrawable(this, trackDrawable));
    toggle.jumpDrawablesToCurrentState();
  }

  /** 更新深色模式开关旁的说明文案。 */
  private void updateDarkModeSubtitle(boolean darkMode) {
    tvDarkModeSubtitle.setText(darkMode ? t("settings.darkModeEnabled") : t("settings.darkModeDisabled"));
  }

  /** 当前语言代码对应的展示名称。 */
  private String currentLangName() {
    String code = settings.getLanguage();
    if ("zh-TW".equals(code)) return t("settings.langZhTW");
    if ("en-US".equals(code)) return t("settings.langEnUS");
    return t("settings.langZhCN");
  }

  /** 弹出语言选择对话框，选中后 recreate 以应用新语言。 */
  private void showLanguageDialog() {
    Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    View content = getLayoutInflater().inflate(R.layout.dialog_language, null);
    dialog.setContentView(content);
    setupDialogWindow(dialog);

    ((TextView) content.findViewById(R.id.tvDialogTitle)).setText(t("settings.selectLanguage"));
    ((TextView) content.findViewById(R.id.tvDialogMessage)).setText(t("settings.selectLanguageDesc"));
    TextView btnCancel = content.findViewById(R.id.btnCancel);
    btnCancel.setText(t("app.cancel"));
    InteractionEffects.apply(btnCancel);
    btnCancel.setOnClickListener(v -> dialog.dismiss());

    String[] codes = {"zh-CN", "zh-TW", "en-US"};
    String[] names = {t("settings.langZhCN"), t("settings.langZhTW"), t("settings.langEnUS")};
    ViewGroup container = content.findViewById(R.id.llLanguages);
    LayoutInflater inflater = LayoutInflater.from(this);
    String current = settings.getLanguage();
    for (int i = 0; i < codes.length; i++) {
      View option = inflater.inflate(R.layout.item_language_option, container, false);
      TextView tv = option.findViewById(R.id.tvLangOption);
      tv.setText(names[i]);
      String code = codes[i];
      final String langCode = code;
      final String langName = names[i];
      boolean selected = code.equals(current);
      if (selected) {
        tv.setBackgroundResource(R.drawable.bg_btn_primary);
        tv.setTextColor(getColor(R.color.white));
      }
      InteractionEffects.apply(tv);
      tv.setOnClickListener(v -> {
        settings.setLanguage(langCode);
        btnLanguage.setText(langName);
        dialog.dismiss();
        recreate();
      });
      container.addView(option);
    }
    dialog.show();
  }

  /** 确认后清空本地缓存与远程收藏/订单并回到登录页。 */
  private void showClearCacheDialog() {
    Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    View content = getLayoutInflater().inflate(R.layout.dialog_clear_cache, null);
    dialog.setContentView(content);
    setupDialogWindow(dialog);

    ((TextView) content.findViewById(R.id.tvClearTitle)).setText(t("settings.clearCacheConfirm"));
    ((TextView) content.findViewById(R.id.tvClearMessage)).setText(t("settings.clearCacheMessage"));
    ((TextView) content.findViewById(R.id.tvClearItemsTitle)).setText(t("settings.clearCacheItems"));
    ((TextView) content.findViewById(R.id.tvClearItem1)).setText(t("settings.clearCacheItem1"));
    ((TextView) content.findViewById(R.id.tvClearItem2)).setText(t("settings.clearCacheItem2"));
    ((TextView) content.findViewById(R.id.tvClearItem3)).setText(t("settings.clearCacheItem3"));
    ((TextView) content.findViewById(R.id.tvClearItem4)).setText(t("settings.clearCacheItem4"));

    TextView btnCancel = content.findViewById(R.id.btnCancel);
    TextView btnConfirm = content.findViewById(R.id.btnConfirm);
    btnCancel.setText(t("app.cancel"));
    btnConfirm.setText(t("app.confirm"));
    InteractionEffects.apply(btnCancel);
    InteractionEffects.apply(btnConfirm);
    btnCancel.setOnClickListener(v -> dialog.dismiss());
    btnConfirm.setOnClickListener(v -> {
      new PrefsHelper(this).clearAll();
      new Thread(() -> {
        try {
          com.studyroom.app.util.FavoriteRepository.get().clearRemote(
              new com.studyroom.app.util.PrefsHelper(this).getToken());
        } catch (Exception e) {
          Log.w(TAG, "Remote favorite cache clear failed, falling back to local", e);
          com.studyroom.app.util.FavoriteRepository.get().clearLocal();
        }
        com.studyroom.app.util.OrderRepository.get().clear();
      }).start();
      settings.setLanguage("zh-CN");
      settings.setDarkMode(false);
      settings.setNotifications(true);
      settings.setReminder15Min(true);
      settings.setReminderStart(true);
      settings.setAutoRefresh(true);
      settings.setCacheEnabled(true);
      dialog.dismiss();
      startActivity(new Intent(this, LoginActivity.class));
      finishAffinity();
    });
    dialog.show();
  }

  /** 统一设置自定义 Dialog 的透明背景与宽度。 */
  private void setupDialogWindow(Dialog dialog) {
    if (dialog.getWindow() != null) {
      dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      dialog.getWindow().setDimAmount(0.5f);
      dialog.getWindow().setLayout(
          (int) (320 * getResources().getDisplayMetrics().density),
          ViewGroup.LayoutParams.WRAP_CONTENT);
    }
  }

  /** 设置项开关变更回调。 */
  private interface ToggleListener {
        void onChanged(boolean checked);
    }
}
