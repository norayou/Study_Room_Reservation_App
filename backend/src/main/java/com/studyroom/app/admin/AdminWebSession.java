package com.studyroom.app.admin;

import jakarta.servlet.http.HttpSession;

/** HttpSession 中管理员登录状态的读写。 */
public final class AdminWebSession {

    public static final String ADMIN_USER_ID = "adminUserId";
    public static final String ADMIN_ACCOUNT = "adminAccount";
    public static final String LOGIN_AT = "adminLoginAt";

    /** 登录后最长保持时长：12 小时（与 server.servlet.session.timeout 一致）。 */
    public static final int SESSION_MAX_SECONDS = 12 * 60 * 60;

    private AdminWebSession() {
    }

    public static boolean isLoggedIn(HttpSession session) {
        if (session == null || session.getAttribute(ADMIN_USER_ID) == null) {
            return false;
        }
        Long loginAt = (Long) session.getAttribute(LOGIN_AT);
        if (loginAt != null && System.currentTimeMillis() - loginAt > SESSION_MAX_SECONDS * 1000L) {
            logout(session);
            return false;
        }
        return true;
    }

    /** 写入管理员 userId 与 account 到 Session，并记录登录时刻。 */
    public static void login(HttpSession session, Long userId, String account) {
        session.setMaxInactiveInterval(SESSION_MAX_SECONDS);
        session.setAttribute(ADMIN_USER_ID, userId);
        session.setAttribute(ADMIN_ACCOUNT, account);
        session.setAttribute(LOGIN_AT, System.currentTimeMillis());
    }

    /** 心跳或页面请求时续期空闲计时（绝对 12 小时上限不变）。 */
    public static void touch(HttpSession session) {
        if (session != null && session.getAttribute(ADMIN_USER_ID) != null) {
            session.setMaxInactiveInterval(SESSION_MAX_SECONDS);
        }
    }

    public static void logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
    }
}
