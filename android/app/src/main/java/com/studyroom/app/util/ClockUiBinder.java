package com.studyroom.app.util;

import android.widget.TextView;

/** 将 {@link AppClock} 每秒 tick 绑定到 TextView，Fragment 销毁时需 {@link #unbind}。 */
public final class ClockUiBinder {
    private ClockUiBinder() {
    }

    public static Runnable bind(TextView textView) {
        Runnable updater = () -> textView.setText(AppClock.get().formatDisplay());
        updater.run();
        AppClock.get().addListener(updater);
        return updater;
    }

    public static void unbind(Runnable updater) {
        if (updater != null) {
            AppClock.get().removeListener(updater);
        }
    }
}
