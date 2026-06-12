package com.studyroom.app.util;

import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.google.android.material.card.MaterialCardView;

/**
 * 模拟 Web 端 hover:scale-105 / active:scale-95 与阴影加深效果。
 * 触摸：按压缩小；鼠标悬停（模拟器/桌面）：放大 + 卡片抬高。
 */
public final class InteractionEffects {
    private static final long DURATION_MS = 120L;
    private static final float SCALE_PRESS = 0.95f;
    private static final float SCALE_HOVER = 1.05f;
    private static final float CARD_ELEVATION_NORMAL_DP = 6f;
    private static final float CARD_ELEVATION_HOVER_DP = 14f;

    private InteractionEffects() {
    }

    /** 为可点击视图添加按压缩放与悬停放大效果（非卡片样式）。 */
    public static void apply(View view) {
        apply(view, false);
    }

    /** @param cardStyle 是否为热门/列表自习室卡片（悬停时增加 elevation） */
    public static void apply(View view, boolean cardStyle) {
        view.setClickable(true);
        view.setFocusable(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            view.setDefaultFocusHighlightEnabled(false);
        }

        DecelerateInterpolator interpolator = new DecelerateInterpolator();

        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(SCALE_PRESS).scaleY(SCALE_PRESS)
                            .setDuration(DURATION_MS).setInterpolator(interpolator).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float targetScale = isHovered(v) ? SCALE_HOVER : 1f;
                    v.animate().scaleX(targetScale).scaleY(targetScale)
                            .setDuration(DURATION_MS).setInterpolator(interpolator).start();
                    break;
                default:
                    break;
            }
            return false;
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            view.setOnHoverListener((v, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_HOVER_ENTER:
                        v.animate().scaleX(SCALE_HOVER).scaleY(SCALE_HOVER)
                                .setDuration(DURATION_MS).setInterpolator(interpolator).start();
                        if (cardStyle) {
                            setCardElevation(v, CARD_ELEVATION_HOVER_DP);
                        }
                        break;
                    case MotionEvent.ACTION_HOVER_EXIT:
                        v.animate().scaleX(1f).scaleY(1f)
                                .setDuration(DURATION_MS).setInterpolator(interpolator).start();
                        if (cardStyle) {
                            setCardElevation(v, CARD_ELEVATION_NORMAL_DP);
                        }
                        break;
                    default:
                        break;
                }
                return false;
            });
        }
    }

    /** 判断视图是否处于悬停态（API 24+）。 */
    private static boolean isHovered(View v) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && v.isHovered();
    }

    /** 为 MaterialCardView 设置 elevation（单位 dp）。 */
    private static void setCardElevation(View v, float dp) {
        if (v instanceof MaterialCardView) {
            float px = dp * v.getResources().getDisplayMetrics().density;
            ((MaterialCardView) v).setCardElevation(px);
        }
    }
}
