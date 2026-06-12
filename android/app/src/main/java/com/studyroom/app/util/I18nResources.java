package com.studyroom.app.util;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/**
 * 从 values / values-zh-rTW / values-en 读取文案，供 {@link I18nManager} 使用。
 * 按传入 lang 构造 ConfigurationContext，实现不 recreate Activity 的语言切换。
 * 资源缺失时回退到内存字典，保证迁移期零风险。
 */
final class I18nResources {
    private static Context appContext;

    private I18nResources() {
    }

    /** 绑定 Application Context，须在首个 Activity 之前调用。 */
    static void init(Context context) {
        appContext = context.getApplicationContext();
    }

    /** key 形如 orders.checkIn，对应资源名 orders_checkIn。 */
    static String translate(String lang, String key) {
        if (appContext == null) {
            return I18nManager.translateFromMap(lang, key);
        }
        String resName = key.replace('.', '_');
        Resources resources = localizedResources(lang);
        int id = resources.getIdentifier(resName, "string", appContext.getPackageName());
        if (id != 0) {
            return resources.getString(id);
        }
        return I18nManager.translateFromMap(lang, key);
    }

    /** 按语言构造 ConfigurationContext，读取对应 values 目录。 */
    private static Resources localizedResources(String lang) {
        Configuration config = new Configuration(appContext.getResources().getConfiguration());
        switch (lang) {
            case "zh-TW":
                config.setLocale(Locale.TRADITIONAL_CHINESE);
                break;
            case "en-US":
                config.setLocale(Locale.US);
                break;
            default:
                config.setLocale(Locale.SIMPLIFIED_CHINESE);
                break;
        }
        return appContext.createConfigurationContext(config).getResources();
    }
}
