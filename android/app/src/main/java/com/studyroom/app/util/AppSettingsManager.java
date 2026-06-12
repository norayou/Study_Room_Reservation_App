package com.studyroom.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONObject;

/**
 * 应用设置（主题、语言、通知开关等）的内存单例 + SharedPreferences 持久化。
 * 文案优先从 values/strings.xml 读取，按 language 字段切换 Locale。
 */
public class AppSettingsManager {
    private static final String TAG = "AppSettingsManager";
    private static final String PREFS = "app_settings";
    private static final String KEY_SETTINGS = "settings";
    private static AppSettingsManager instance;
    private final SharedPreferences prefs;
    private boolean darkMode;
    private String language;
    private boolean notifications = true;
    private boolean reminder15Min = true;
    private boolean reminderStart = true;
    private boolean autoRefresh = true;
    private boolean cacheEnabled = true;

    private AppSettingsManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        load();
    }

    /** 从 SharedPreferences 加载设置到内存单例。 */
    public static void init(Context context) {
        if (instance == null) {
            instance = new AppSettingsManager(context);
        }
    }

    /** 获取全局设置单例（需先 init）。 */
    public static AppSettingsManager get() {
        return instance;
    }

    /** 从 SharedPreferences 反序列化设置 JSON。 */
    private void load() {
        String saved = prefs.getString(KEY_SETTINGS, null);
        darkMode = false;
        language = "zh-CN";
        notifications = true;
        reminder15Min = true;
        reminderStart = true;
        autoRefresh = true;
        cacheEnabled = true;
        if (saved != null) {
            try {
                JSONObject json = new JSONObject(saved);
                darkMode = json.optBoolean("darkMode", false);
                language = json.optString("language", "zh-CN");
                notifications = json.optBoolean("notifications", true);
                reminder15Min = json.optBoolean("reminder15Min", true);
                reminderStart = json.optBoolean("reminderStart", true);
                autoRefresh = json.optBoolean("autoRefresh", true);
                cacheEnabled = json.optBoolean("cacheEnabled", true);
            } catch (Exception e) {
                Log.w(TAG, "Failed to load settings JSON", e);
            }
        }
    }

    /** 异步写入设置（apply）。 */
    private void save() {
        persistSettings(false);
    }

    /** 同步写入设置（commit），用于主题/语言等需立即生效项。 */
    private void saveImmediately() {
        persistSettings(true);
    }

    /** 将内存中的设置序列化为 JSON 并持久化。 */
    private void persistSettings(boolean sync) {
        try {
            JSONObject json = new JSONObject();
            json.put("darkMode", darkMode);
            json.put("language", language);
            json.put("notifications", notifications);
            json.put("reminder15Min", reminder15Min);
            json.put("reminderStart", reminderStart);
            json.put("autoRefresh", autoRefresh);
            json.put("cacheEnabled", cacheEnabled);
            if (sync) {
                prefs.edit().putString(KEY_SETTINGS, json.toString()).commit();
            } else {
                prefs.edit().putString(KEY_SETTINGS, json.toString()).apply();
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to persist settings JSON", e);
        }
    }

    /** 是否启用深色主题。 */
    public boolean isDarkMode() {
        return darkMode;
    }

    /** 切换深色主题并立即写入 SharedPreferences。 */
    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
        saveImmediately();
    }

    /** 当前界面语言代码（zh-CN / zh-TW / en-US）。 */
    public String getLanguage() {
        return language;
    }

    /** 仅简体中文使用后端返回的中文静态文案；其他语言走本地 i18n 兜底。 */
    public boolean preferApiTextContent() {
        return language == null || "zh-CN".equals(language);
    }

    /** 切换界面语言（zh-CN / zh-TW / en-US），立即持久化；Activity 在 onResume 中检测并 recreate。 */
    public void setLanguage(String language) {
        this.language = language;
        saveImmediately();
    }

    /** 是否接收推送类通知总开关。 */
    public boolean isNotifications() {
        return notifications;
    }

    public void setNotifications(boolean notifications) {
        this.notifications = notifications;
        save();
    }

    /** 预约开始前 15 分钟提醒。 */
    public boolean isReminder15Min() {
        return reminder15Min;
    }

    public void setReminder15Min(boolean reminder15Min) {
        this.reminder15Min = reminder15Min;
        save();
    }

    /** 时段开始时提醒签到。 */
    public boolean isReminderStart() {
        return reminderStart;
    }

    public void setReminderStart(boolean reminderStart) {
        this.reminderStart = reminderStart;
        save();
    }

    /** 从服务端资料回填通知开关（不触发额外同步）。 */
    public void applyNotificationSettingsFromServer(
            boolean notifications, boolean reminder15Min, boolean reminderStart) {
        this.notifications = notifications;
        this.reminder15Min = reminder15Min;
        this.reminderStart = reminderStart;
        save();
    }

    /** 列表页是否定时自动刷新。 */
    public boolean isAutoRefresh() {
        return autoRefresh;
    }

    public void setAutoRefresh(boolean autoRefresh) {
        this.autoRefresh = autoRefresh;
        save();
    }

    /** 是否启用本地缓存以减轻请求。 */
    public boolean isCacheEnabled() {
        return cacheEnabled;
    }

    public void setCacheEnabled(boolean cacheEnabled) {
        this.cacheEnabled = cacheEnabled;
        save();
    }

    /** 按当前 language 获取界面文案。 */
    public String t(String key) {
        return I18nManager.translate(language, key);
    }
}
