package com.studyroom.app.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * SharedPreferences 封装：持久化 JWT、用户资料、记住账号与自动登录开关。
 */
public class PrefsHelper {
    private static final String PREFS = "study_room_prefs";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_ACCOUNT = "account";
    private static final String KEY_DISPLAY_NAME = "displayName";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_AUTO_LOGIN = "autoLogin";

    private final SharedPreferences prefs;

    public PrefsHelper(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 是否持有有效 Token（仅本地判断，不校验过期）。 */
    public boolean isLoggedIn() {
        return prefs.getString(KEY_TOKEN, null) != null;
    }

    /** 保存 JWT，供后续 API 请求鉴权。 */
    public void setToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    /** 供 ApiClient 放入 Authorization 头。 */
    public String getToken() {
        return prefs.getString(KEY_TOKEN, "");
    }

    /** 登录成功后持久化用户 id、账号与昵称。 */
    public void saveUserProfile(long userId, String account, String displayName) {
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_ACCOUNT, account)
                .putString(KEY_DISPLAY_NAME, displayName)
                .apply();
    }

    /** 当前用户昵称，用于个人中心展示。 */
    public String getDisplayName() {
        return prefs.getString(KEY_DISPLAY_NAME, "");
    }

    /** 登出时清除 Token 与用户资料，保留记住账号设置。 */
    public void clearToken() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_DISPLAY_NAME)
                .apply();
    }

    /** 「记住账号」勾选时保存，下次打开登录页自动填充。 */
    public void setAccount(String account) {
        prefs.edit().putString(KEY_ACCOUNT, account).apply();
    }

    public String getAccount() {
        return prefs.getString(KEY_ACCOUNT, "");
    }

    /** 与登录页「自动登录」开关联动。 */
    public void setAutoLogin(boolean autoLogin) {
        prefs.edit().putBoolean(KEY_AUTO_LOGIN, autoLogin).apply();
    }

    public boolean isAutoLogin() {
        return prefs.getBoolean(KEY_AUTO_LOGIN, false);
    }

    /** 注销账号或重置应用时清空全部偏好。 */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
