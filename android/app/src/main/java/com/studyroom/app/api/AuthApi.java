package com.studyroom.app.api;

import org.json.JSONObject;

/** 认证相关 REST 接口：登录、注册、拉取个人资料。 */
public final class AuthApi {

    private AuthApi() {}

    /** 账号密码登录，返回 JWT 与用户资料。 */
    public static AuthResult login(String account, String password) throws Exception {
        JSONObject body = new JSONObject();
        body.put("account", account);
        body.put("password", password);
        JSONObject res = ApiClient.post("/auth/login", body);
        return parseAuth(res);
    }

    /** 注册新用户并返回 JWT（服务端通常同时完成自动登录）。 */
    public static AuthResult register(String account, String password, String displayName) throws Exception {
        JSONObject body = new JSONObject();
        body.put("account", account);
        body.put("password", password);
        body.put("displayName", displayName);
        JSONObject res = ApiClient.post("/auth/register", body);
        return parseAuth(res);
    }

    /** 拉取当前登录用户资料 JSON（/users/me）。 */
    public static JSONObject fetchProfile(String token) throws Exception {
        return ApiClient.get("/users/me", token);
    }

    /** 使用当前有效 Token 换取新 JWT（/auth/refresh）。 */
    public static AuthResult refresh(String token) throws Exception {
        JSONObject res = ApiClient.post("/auth/refresh", new JSONObject(), token);
        return parseAuth(res);
    }

    /** 从登录/注册响应 JSON 解析 token 与用户字段。 */
    private static AuthResult parseAuth(JSONObject res) throws Exception {
        return new AuthResult(
                res.getString("token"),
                res.getLong("userId"),
                res.getString("account"),
                res.getString("displayName"),
                res.optString("role", "USER")
        );
    }
}
