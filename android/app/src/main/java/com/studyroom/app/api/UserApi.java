package com.studyroom.app.api;

import org.json.JSONObject;

/** 用户资料与密码修改 REST 接口。 */
public final class UserApi {

    private UserApi() {}

    /** 拉取当前用户资料 JSON。 */
    public static JSONObject fetchProfile(String token) throws Exception {
        return ApiClient.get("/users/me", token);
    }

    /** 修改登录密码。 */
    public static void changePassword(String token, String oldPassword, String newPassword)
            throws Exception {
        JSONObject body = new JSONObject();
        body.put("oldPassword", oldPassword);
        body.put("newPassword", newPassword);
        ApiClient.post("/users/me/password", body, token);
    }

    /** 将 App 通知开关同步到服务端。 */
    public static void updateNotificationSettings(
            String token, boolean notifications, boolean reminder15Min, boolean reminderStart)
            throws Exception {
        JSONObject body = new JSONObject();
        body.put("notifications", notifications);
        body.put("reminder15Min", reminder15Min);
        body.put("reminderStart", reminderStart);
        ApiClient.put("/users/me/notification-settings", body, token);
    }
}
