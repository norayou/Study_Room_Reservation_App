package com.studyroom.app.ui;

import android.content.res.Configuration;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.ThemeHelper;

/**
 * Activity 基类：统一主题/语言切换，并提供 {@link #t(String)} 多语言文案访问。
 */
public abstract class BaseActivity extends AppCompatActivity {
    /** 记录进入页面时的语言，用于 onResume 检测变更并 recreate。 */
    private String appliedLanguage;

    /** 按当前语言从 I18n 字典取文案。 */
    protected String t(String key) {
        return AppSettingsManager.get().t(key);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.syncLocalNightMode(this);
        super.onCreate(savedInstanceState);
        AppSettingsManager settings = AppSettingsManager.get();
        if (settings != null) {
            appliedLanguage = settings.getLanguage();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        AppSettingsManager settings = AppSettingsManager.get();
        if (settings == null) {
            return;
        }

        boolean shouldBeDark = settings.isDarkMode();
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
        if (shouldBeDark != isDark) {
            ThemeHelper.applyTheme(this, shouldBeDark);
            return;
        }

        String currentLanguage = settings.getLanguage();
        if (appliedLanguage != null && !appliedLanguage.equals(currentLanguage)) {
            appliedLanguage = currentLanguage;
            recreate();
            return;
        }
    }
}
