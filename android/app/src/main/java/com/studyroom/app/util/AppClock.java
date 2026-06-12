package com.studyroom.app.util;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 应用时钟：统一使用北京时间，支持与后端 /health 校时，并向 UI 注册每秒 tick 监听。
 */
public class AppClock {
    private static final TimeZone BEIJING = TimeZone.getTimeZone("Asia/Shanghai");

    private static AppClock instance;
    private final List<Runnable> listeners = new ArrayList<>();
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean ticking;
    /** 与后端 /api/health 校时后的偏移（毫秒），0 表示仅用北京时间 */
    private long serverOffsetMs;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            List<Runnable> snapshot = new ArrayList<>(listeners);
            for (Runnable listener : snapshot) {
                listener.run();
            }
            handler.postDelayed(this, 1000);
        }
    };

    /** 在 Application.onCreate 中初始化单例。 */
    public static void init() {
        if (instance == null) {
            instance = new AppClock();
        }
    }

    public static AppClock get() {
        return instance;
    }

    /** 当前时刻的 Calendar（北京时间 + 可选服务端偏移）。 */
    public Calendar getNow() {
        Calendar calendar = Calendar.getInstance(BEIJING);
        if (serverOffsetMs != 0) {
            calendar.setTimeInMillis(System.currentTimeMillis() + serverOffsetMs);
        }
        return calendar;
    }

    /** 当前时刻毫秒时间戳（含校时偏移）。 */
    public long nowMs() {
        return System.currentTimeMillis() + serverOffsetMs;
    }

    /** 使用后端返回的 serverTimeMs 与本地时钟对齐（仍按北京时间展示） */
    public synchronized void syncServerTime(long serverTimeMs) {
        serverOffsetMs = serverTimeMs - System.currentTimeMillis();
        List<Runnable> snapshot = new ArrayList<>(listeners);
        for (Runnable listener : snapshot) {
            listener.run();
        }
    }

    /** 今日日期 yyyy-MM-dd。 */
    public String todayDateString() {
        Calendar c = getNow();
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH));
    }

    /** 当前时刻 HH:mm。 */
    public String currentTimeHHmm() {
        Calendar c = getNow();
        return String.format(Locale.US, "%02d:%02d",
                c.get(Calendar.HOUR_OF_DAY),
                c.get(Calendar.MINUTE));
    }

    /** 当前时刻的当日分钟数。 */
    public int currentTimeMinutes() {
        Calendar c = getNow();
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    /** 首页/列表顶栏日期时间，格式随 language 切换（含星期）。 */
    public String formatDisplay() {
        Calendar c = getNow();
        String language = AppSettingsManager.get().getLanguage();
        String date = String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH));
        String time = String.format(Locale.US, "%02d:%02d:%02d",
                c.get(Calendar.HOUR_OF_DAY),
                c.get(Calendar.MINUTE),
                c.get(Calendar.SECOND));

        if ("en-US".equals(language)) {
            String[] weekdays = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            return weekdays[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + date + " " + time;
        }

        String[] weekdays = {"日", "一", "二", "三", "四", "五", "六"};
        String prefix = "zh-TW".equals(language) ? "週" : "周";
        return date + " " + prefix + weekdays[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + time;
    }

    /** 选座页日期标签用的星期缩写（如 周一 / Mon）。 */
    public static String weekdayLabel(Calendar date, String language) {
        if ("en-US".equals(language)) {
            return new SimpleDateFormat("EEE", Locale.US).format(date.getTime());
        }
        String[] weekdays = {"日", "一", "二", "三", "四", "五", "六"};
        String prefix = "zh-TW".equals(language) ? "週" : "周";
        return prefix + weekdays[date.get(Calendar.DAY_OF_WEEK) - 1];
    }

    /** 注册每秒 tick 监听（如顶栏时钟 TextView）。 */
    public void addListener(Runnable listener) {
        listeners.add(listener);
        startIfNeeded();
    }

    /** 移除 tick 监听；Fragment 销毁时务必调用。 */
    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    /** 有监听者时启动主线程每秒轮询。 */
    private void startIfNeeded() {
        if (ticking || listeners.isEmpty()) {
            return;
        }
        ticking = true;
        handler.post(ticker);
    }
}
