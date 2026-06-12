package com.studyroom.app.util;

import com.studyroom.app.api.AuthApi;
import com.studyroom.app.api.AuthResult;

/**
 * 串行化 token 续期，避免并发 401 重复调用 /api/auth/refresh。
 */
public final class TokenRefreshCoordinator {

    private static final Object LOCK = new Object();
    private static volatile String lastRefreshedToken;

    private TokenRefreshCoordinator() {
    }

    /**
     * 使用当前 token 续期；成功则写入 Prefs 并返回新 token，失败返回 null。
     */
    public static String refreshIfNeeded(String currentToken) {
        if (currentToken == null || currentToken.isEmpty()) {
            return null;
        }
        SessionManager session = SessionManager.get();
        if (session == null) {
            return null;
        }
        PrefsHelper prefs = session.prefs();
        synchronized (LOCK) {
            String latest = prefs.getToken();
            if (latest != null && !latest.isEmpty() && !latest.equals(currentToken)
                    && lastRefreshedToken != null && latest.equals(lastRefreshedToken)) {
                return latest;
            }
            try {
                AuthResult result = AuthApi.refresh(currentToken);
                if (result == null || result.token == null || result.token.isEmpty()) {
                    return null;
                }
                prefs.setToken(result.token);
                lastRefreshedToken = result.token;
                return result.token;
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static void clearCache() {
        lastRefreshedToken = null;
    }
}
