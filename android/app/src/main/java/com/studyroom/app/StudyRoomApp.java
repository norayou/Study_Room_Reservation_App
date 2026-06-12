package com.studyroom.app;

import android.app.Application;
import android.util.Log;

import com.studyroom.app.api.ApiClient;
import com.studyroom.app.util.AppClock;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.FavoriteRepository;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.SessionManager;
import com.studyroom.app.util.I18nManager;
import com.studyroom.app.util.ThemeHelper;

import org.json.JSONObject;

/**
 * 应用入口：初始化全局单例（设置、时钟、会话、订单/收藏缓存），并与后端校时。
 */
public class StudyRoomApp extends Application {
    private static final String TAG = "StudyRoomApp";

    @Override
    public void onCreate() {
        super.onCreate();
        // 本地偏好与内存仓库需在任意 Activity 使用前完成初始化
        AppSettingsManager.init(this);
        I18nManager.init(this);
        AppClock.init();
        SessionManager.init(this);
        OrderRepository.init(this);
        FavoriteRepository.init(this);
        ThemeHelper.applyTheme(AppSettingsManager.get().isDarkMode());
        syncServerClock();
    }

    /** 启动时拉取 /health，使 App 展示时间与后端（北京时间）一致。 */
    private void syncServerClock() {
        new Thread(() -> {
            try {
                JSONObject health = ApiClient.get("/health", null);
                if (health.has("serverTimeMs")) {
                    AppClock.get().syncServerTime(health.getLong("serverTimeMs"));
                }
            } catch (Exception e) {
                Log.w(TAG, "Server time sync failed", e);
            }
        }).start();
    }
}
