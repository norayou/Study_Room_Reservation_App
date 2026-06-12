package com.studyroom.app.util;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

/** 深色/浅色主题切换，配合 AppCompatDelegate 与单 Activity 局部 nightMode。 */
public class ThemeHelper {
    /** 全局应用深色/浅色主题（无 Activity 时仅改默认 nightMode）。 */
    public static void applyTheme(boolean darkMode) {
        applyTheme(null, darkMode);
    }

    /** 同时更新全局与指定 Activity 的 localNightMode。 */
    public static void applyTheme(AppCompatActivity activity, boolean darkMode) {
        int mode = darkMode
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO;
        AppCompatDelegate.setDefaultNightMode(mode);
        if (activity != null) {
            activity.getDelegate().setLocalNightMode(mode);
        }
    }

  /** 在 Activity super.onCreate() 之前调用，确保布局按当前设置的主题加载。 */
    public static void syncLocalNightMode(AppCompatActivity activity) {
        AppSettingsManager settings = AppSettingsManager.get();
        if (settings == null) {
            return;
        }
        int mode = settings.isDarkMode()
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO;
        activity.getDelegate().setLocalNightMode(mode);
    }
}
