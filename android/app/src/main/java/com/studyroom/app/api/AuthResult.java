package com.studyroom.app.api;

/** 登录/注册成功后服务端返回的 Token 与用户基本信息。 */
public class AuthResult {
    /** JWT，后续请求放入 Authorization 头。 */
    public final String token;
    public final long userId;
    /** 手机号或学号，用于登录表单回显。 */
    public final String account;
    /** 昵称，展示在「我的」页面。 */
    public final String displayName;
    /** USER / ADMIN，客户端一般仅区分是否管理员。 */
    public final String role;

    /** 构造登录/注册成功后的会话信息。 */
    public AuthResult(String token, long userId, String account, String displayName, String role) {
        this.token = token;
        this.userId = userId;
        this.account = account;
        this.displayName = displayName;
        this.role = role;
    }
}
