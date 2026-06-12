package com.studyroom.app.util;

import android.content.Context;
import android.util.Log;

import com.studyroom.app.api.UserApi;

import org.json.JSONObject;

/**
 * 将 App 设置页的通知开关与服务端同步，供签到提醒定时任务读取。
 */
public final class NotificationSettingsSync {
    private static final String TAG = "NotificationSettingsSync";

    private NotificationSettingsSync() {}

    /** 从用户资料 JSON 回填本地通知开关（登录/刷新资料时）。 */
    public static void applyFromProfile(JSONObject profile) {
        if (profile == null || !profile.has("notifications")) {
            return;
        }
        AppSettingsManager settings = AppSettingsManager.get();
        settings.applyNotificationSettingsFromServer(
                profile.optBoolean("notifications", true),
                profile.optBoolean("reminder15Min", true),
                profile.optBoolean("reminderStart", true));
    }

    /** 将本地通知开关推送到服务端（后台线程调用）。 */
    public static void pushToServer(Context context) {
        PrefsHelper prefs = new PrefsHelper(context);
        String token = prefs.getToken();
        if (token == null || token.isEmpty()) {
            return;
        }
        AppSettingsManager settings = AppSettingsManager.get();
        try {
            UserApi.updateNotificationSettings(
                    token,
                    settings.isNotifications(),
                    settings.isReminder15Min(),
                    settings.isReminderStart());
        } catch (Exception e) {
            Log.w(TAG, "Failed to sync notification settings", e);
        }
    }
}
