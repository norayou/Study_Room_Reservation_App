package com.studyroom.app.util;

import com.studyroom.app.entity.Reservation;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 个人中心统计：本月预约次数、累计学习时长。 */
public final class ProfileStatsUtils {

    private static final Pattern HOURS_MINUTES_ZH = Pattern.compile("(\\d+)\\s*(?:小时|小時)\\s*(\\d+)\\s*(?:分钟|分鐘)");
    private static final Pattern HOURS_ONLY_ZH = Pattern.compile("(\\d+)\\s*(?:小时|小時)");
    private static final Pattern MINUTES_ONLY_ZH = Pattern.compile("(\\d+)\\s*(?:分钟|分鐘)");
    private static final Pattern HOURS_MINUTES_EN = Pattern.compile("(\\d+)\\s*h\\s*(\\d+)\\s*m", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOURS_ONLY_EN = Pattern.compile("(\\d+)\\s*(?:hours?|h)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MINUTES_ONLY_EN = Pattern.compile("(\\d+)\\s*(?:min|m)\\b", Pattern.CASE_INSENSITIVE);

    private ProfileStatsUtils() {}

    /** 本月有效预约数（不含 cancelled）。 */
    public static int countMonthlyBookings(List<Reservation> reservations, String monthPrefix) {
        int count = 0;
        for (Reservation reservation : reservations) {
            if (reservation.getReservationDate() == null) {
                continue;
            }
            String date = TimeUtils.formatDate(reservation.getReservationDate());
            if (!date.startsWith(monthPrefix)) {
                continue;
            }
            if ("cancelled".equals(reservation.getStatus())) {
                continue;
            }
            count++;
        }
        return count;
    }

    /** 累计学习时长（分钟），仅统计 completed 订单。 */
    public static int totalStudyMinutes(List<Reservation> reservations) {
        long totalMinutes = 0;
        for (Reservation reservation : reservations) {
            if (!"completed".equals(reservation.getStatus())) {
                continue;
            }
            totalMinutes += studyMinutes(reservation);
        }
        return (int) Math.min(Integer.MAX_VALUE, totalMinutes);
    }

    static int studyMinutes(Reservation reservation) {
        String duration = reservation.getDuration();
        if (duration != null && !duration.isBlank()) {
            int parsed = parseDurationMinutes(duration);
            // 已写入 duration（含「0分钟」）时以订单记录为准，勿用时段结束时间估算
            if (parsed > 0 || isExplicitZeroDuration(duration)) {
                return parsed;
            }
        }
        if (reservation.getCheckInTime() != null && reservation.getTimeSlot() != null) {
            int start = timeToMinutes(reservation.getCheckInTime());
            int end = TimeUtils.getSlotEndMinutes(reservation.getTimeSlot());
            return Math.max(0, end - start);
        }
        return 0;
    }

    private static boolean isExplicitZeroDuration(String duration) {
        String text = duration.trim().toLowerCase();
        return "0 min".equals(text)
                || "0分钟".equals(text)
                || "0分鐘".equals(text)
                || text.matches("0\\s*(?:min|m|分钟|分鐘)\\b");
    }

    static int parseDurationMinutes(String duration) {
        if (duration == null || duration.isBlank()) {
            return 0;
        }
        String text = duration.trim();

        Matcher matcher = HOURS_MINUTES_ZH.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2));
        }
        matcher = HOURS_MINUTES_EN.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2));
        }
        matcher = HOURS_ONLY_ZH.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1)) * 60;
        }
        matcher = HOURS_ONLY_EN.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1)) * 60;
        }
        matcher = MINUTES_ONLY_ZH.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        matcher = MINUTES_ONLY_EN.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }

    private static int timeToMinutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    /** 累计时长展示：X小时Y分钟 / Xh Ym / 纯分钟。 */
    public static String formatTotalStudyDuration(int totalMinutes, String language) {
        if (totalMinutes <= 0) {
            if ("en-US".equals(language)) {
                return "0 min";
            }
            if ("zh-TW".equals(language)) {
                return "0分鐘";
            }
            return "0分钟";
        }
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        if ("en-US".equals(language)) {
            if (hours == 0) {
                return mins + " min";
            }
            return mins > 0 ? hours + "h " + mins + "m" : hours + " hours";
        }
        if ("zh-TW".equals(language)) {
            if (hours == 0) {
                return mins + "分鐘";
            }
            return mins > 0 ? hours + "小時" + mins + "分鐘" : hours + "小時";
        }
        if (hours == 0) {
            return mins + "分钟";
        }
        return mins > 0 ? hours + "小时" + mins + "分钟" : hours + "小时";
    }
}
