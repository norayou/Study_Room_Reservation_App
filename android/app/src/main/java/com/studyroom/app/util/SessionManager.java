package com.studyroom.app.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.studyroom.app.ui.LoginActivity;

import java.util.concurrent.atomic.AtomicBoolean;

/** 全局会话入口，封装 {@link PrefsHelper} 供 ApiTasks 等读取 Token。 */
public final class SessionManager {
    private static final AtomicBoolean LOGGING_OUT = new AtomicBoolean(false);

    private static SessionManager instance;
    private final Context appContext;
    private final PrefsHelper prefs;

    private SessionManager(Context context) {
        appContext = context.getApplicationContext();
        prefs = new PrefsHelper(appContext);
    }

    /** 在 Application.onCreate 中初始化。 */
    public static void init(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
    }

    /** 获取全局会话单例。 */
    public static SessionManager get() {
        return instance;
    }

    /** 当前登录 JWT，未登录时为空字符串。 */
    public String getToken() {
        return prefs.getToken();
    }

    /** 本地是否存在有效 Token（不校验 JWT 过期）。 */
    public boolean isLoggedIn() {
        return prefs.isLoggedIn();
    }

    /** 底层 SharedPreferences 封装，供登录页读写记住账号等。 */
    public PrefsHelper prefs() {
        return prefs;
    }

    /**
     * 会话失效：清除 Token 与本地订单/收藏缓存，跳转登录页（保留记住账号等设置）。
     * 可从任意 Activity 调用；并发 401 仅处理一次。
     */
    public void forceLogout(Activity activity) {
        if (!LOGGING_OUT.compareAndSet(false, true)) {
            return;
        }
        try {
            TokenRefreshCoordinator.clearCache();
            prefs.clearToken();
            DataSync.clearAll();
            Context ctx = activity != null ? activity : appContext;
            Intent intent = new Intent(ctx, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            ctx.startActivity(intent);
            if (activity != null && !activity.isFinishing()) {
                activity.finish();
            }
        } finally {
            LOGGING_OUT.set(false);
        }
    }
}
