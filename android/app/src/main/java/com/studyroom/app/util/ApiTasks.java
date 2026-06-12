package com.studyroom.app.util;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;

import androidx.fragment.app.Fragment;

import android.widget.Toast;

import com.studyroom.app.api.ApiException;

/**
 * 在后台线程执行 API 任务，并将结果/错误回调到主线程，避免 NetworkOnMainThreadException。
 */
public final class ApiTasks {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** 异步任务成功/失败回调。 */
    public interface Callback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    /** 在后台线程执行的 API 调用体。 */
    public interface RunnableTask<T> {
        T run() throws Exception;
    }

    private ApiTasks() {}

    /** 从 Activity 上下文启动后台 API 任务。 */
    public static <T> void run(Activity activity, RunnableTask<T> task, Callback<T> callback) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        new Thread(() -> {
            try {
                T result = task.run();
                if (activity.isFinishing()) {
                    return;
                }
                MAIN.post(() -> {
                    if (!activity.isFinishing()) {
                        callback.onSuccess(result);
                    }
                });
            } catch (ApiException e) {
                if (e.isUnauthorized()) {
                    MAIN.post(() -> {
                        if (!activity.isFinishing()) {
                            Toast.makeText(activity, e.getMessage(), Toast.LENGTH_SHORT).show();
                            SessionManager.get().forceLogout(activity);
                        }
                    });
                    return;
                }
                postError(activity, e.getMessage(), callback);
            } catch (Exception e) {
                String message = AppSettingsManager.get() != null
                        ? AppSettingsManager.get().t("api.networkError")
                        : I18nManager.translate("zh-CN", "api.networkError");
                postError(activity, message, callback);
            }
        }).start();
    }

    /** 从 Fragment 委托到其宿主 Activity 执行后台任务。 */
    public static <T> void run(Fragment fragment, RunnableTask<T> task,
                               Callback<T> callback) {
        if (fragment == null || fragment.getActivity() == null) {
            return;
        }
        run(fragment.requireActivity(), task, callback);
    }

    /** 将错误信息切回主线程并回调 onError。 */
    private static <T> void postError(Activity activity, String message, Callback<T> callback) {
        if (activity.isFinishing()) {
            return;
        }
        MAIN.post(() -> {
            if (!activity.isFinishing()) {
                callback.onError(message);
            }
        });
    }

    /** 读取当前登录 Token，供 ApiTasks 场景快捷使用。 */
    public static String token() {
        return SessionManager.get().getToken();
    }
}
