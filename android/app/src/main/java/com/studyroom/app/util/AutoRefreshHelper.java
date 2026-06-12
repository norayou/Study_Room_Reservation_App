package com.studyroom.app.util;

import android.os.Handler;
import android.os.Looper;

/** 页面可见时按固定间隔重复执行刷新任务（onPause 时需 stop）。 */
public final class AutoRefreshHelper {

    private static final long DEFAULT_INTERVAL_MS = 5_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick;

    public AutoRefreshHelper(Runnable onRefresh) {
        this(DEFAULT_INTERVAL_MS, onRefresh);
    }

    public AutoRefreshHelper(long intervalMs, Runnable onRefresh) {
        tick = new Runnable() {
            @Override
            public void run() {
                onRefresh.run();
                handler.postDelayed(this, intervalMs);
            }
        };
    }

    public void start() {
        stop();
        handler.post(tick);
    }

    public void stop() {
        handler.removeCallbacks(tick);
    }
}
