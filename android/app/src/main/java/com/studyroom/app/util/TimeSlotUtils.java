package com.studyroom.app.util;

import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 时段字符串工具：解析 HH:mm-HH:mm、判断重叠/是否已结束、延长时段等。
 */
public final class TimeSlotUtils {
    /** 系统标准预约时段（与后端一致）。 */
    public static final String[] STANDARD_TIME_SLOTS = {
            "08:00-12:00", "14:00-18:00", "18:00-22:00"
    };
    public static final int SLOT_DURATION_HOURS = 4;

    /** 时段在一天内的起止分钟区间。 */
    public static final class TimeRange {
        /** 时段开始，自 0:00 起的分钟数。 */
        public final int startMin;
        /** 时段结束（不含），自 0:00 起的分钟数。 */
        public final int endMin;

        TimeRange(int startMin, int endMin) {
            this.startMin = startMin;
            this.endMin = endMin;
        }
    }

    /** 延长接口返回：新时段字符串、增加小时数与时段数。 */
    public static final class ExtendResult {
        public final String newTimeSlot;
        public final int addedHours;
        public final int addedPeriods;

        /** @param addedPeriods 本次续时合并的标准时段个数（通常为 1）。 */
        public ExtendResult(String newTimeSlot, int addedHours, int addedPeriods) {
            this.newTimeSlot = newTimeSlot;
            this.addedHours = addedHours;
            this.addedPeriods = addedPeriods;
        }
    }

    private TimeSlotUtils() {
    }

    /** 解析 HH:mm-HH:mm 为分钟区间；格式非法返回 null。 */
    public static TimeRange parseTimeSlotRange(String timeSlot) {
        if (timeSlot == null) return null;
        String[] parts = timeSlot.split("-");
        if (parts.length != 2) return null;
        try {
            String[] start = parts[0].split(":");
            String[] end = parts[1].split(":");
            int startMin = Integer.parseInt(start[0]) * 60 + Integer.parseInt(start[1]);
            int endMin = Integer.parseInt(end[0]) * 60 + Integer.parseInt(end[1]);
            return new TimeRange(startMin, endMin);
        } catch (Exception e) {
            return null;
        }
    }

    /** 两时段是否有时间重叠（用于座位占用判断）。 */
    public static boolean timeSlotsOverlap(String a, String b) {
        TimeRange rangeA = parseTimeSlotRange(a);
        TimeRange rangeB = parseTimeSlotRange(b);
        if (rangeA == null || rangeB == null) {
            return a != null && a.equals(b);
        }
        return rangeA.startMin < rangeB.endMin && rangeB.startMin < rangeA.endMin;
    }

    /** 当前时段结束时间是否早于 22:00（还可续时）。 */
    public static boolean canExtendTimeSlot(String timeSlot) {
        TimeRange range = parseTimeSlotRange(timeSlot);
        return range != null && range.endMin < 22 * 60;
    }

    /** 是否为晚间完整时段（18:00–22:00），已达当日最长不可再延。 */
    public static boolean isEveningMaxSlot(String timeSlot) {
        TimeRange range = parseTimeSlotRange(timeSlot);
        return range != null && range.startMin >= 18 * 60 && range.endMin >= 22 * 60;
    }

    /** 预约日期是否早于今天（字符串 yyyy-MM-dd 比较）。 */
    public static boolean isDateBeforeToday(String date) {
        return date != null && date.compareTo(AppClock.get().todayDateString()) < 0;
    }

    /** 预约日期早于今天，或今天且当前时刻已过时段结束时间。 */
    public static boolean isSlotEnded(String date, String timeSlot) {
        if (date == null || timeSlot == null) {
            return true;
        }
        String today = AppClock.get().todayDateString();
        if (date.compareTo(today) < 0) {
            return true;
        }
        if (date.compareTo(today) > 0) {
            return false;
        }
        TimeRange range = parseTimeSlotRange(timeSlot);
        if (range == null) {
            return false;
        }
        return AppClock.get().currentTimeMinutes() >= range.endMin;
    }

    /** 今天且当前时刻落在 [start, end) 内，属于时段进行中预约场景。 */
    public static boolean isBookingDuringActiveSlot(String date, String timeSlot) {
        if (date == null || !date.equals(AppClock.get().todayDateString())) {
            return false;
        }
        TimeRange range = parseTimeSlotRange(timeSlot);
        if (range == null) {
            return false;
        }
        int now = AppClock.get().currentTimeMinutes();
        return now >= range.startMin && now < range.endMin;
    }

    /**
     * 将时段延长一档：08–12 → 08–18 → 08–22；无法再延长时返回 null。
     * 规则与后端 TimeSlotUtils.extendTimeSlot 一致。
     */
    public static ExtendResult extendTimeSlot(String timeSlot) {
        TimeRange range = parseTimeSlotRange(timeSlot);
        if (range == null || range.endMin >= 22 * 60) {
            return null;
        }
        int newEndMin;
        if (range.endMin <= 12 * 60) {
            newEndMin = 18 * 60;
        } else if (range.endMin <= 18 * 60) {
            newEndMin = 22 * 60;
        } else {
            return null;
        }
        String newTimeSlot = minutesToHhmm(range.startMin) + "-" + minutesToHhmm(newEndMin);
        return new ExtendResult(newTimeSlot, SLOT_DURATION_HOURS, 1);
    }

    /** 按当前语言格式化延长说明（用于订单 extendNote 展示）。 */
    public static String buildExtendNote(String language, ExtendResult result) {
        return String.format(java.util.Locale.US, I18nManager.translate(language, "orders.extendNote"),
                result.addedHours, result.addedPeriods, result.newTimeSlot);
    }

    /** 按当前语言格式化延长成功 Toast 文案。 */
    public static String buildExtendToast(String language, ExtendResult result) {
        return String.format(java.util.Locale.US, I18nManager.translate(language, "orders.extendToast"),
                result.addedHours);
    }

    /** 自签到时刻起经过的毫秒数（不足 0 时返回 -1）。 */
    public static long elapsedMsSinceCheckIn(String date, String checkInTime) {
        return elapsedMsSinceCheckIn(date, checkInTime, null);
    }

    /**
     * @param checkInEpochMs 本机签到瞬间（优先）；否则解析 checkInTime（支持 HH:mm:ss）
     */
    public static long elapsedMsSinceCheckIn(String date, String checkInTime, Long checkInEpochMs) {
        if (checkInEpochMs != null) {
            return Math.max(0, AppClock.get().nowMs() - checkInEpochMs);
        }
        if (date == null || checkInTime == null) {
            return -1;
        }
        try {
            String[] dateParts = date.split("-");
            String[] timeParts = checkInTime.split(":");
            Calendar start = AppClock.get().getNow();
            start.set(Calendar.YEAR, Integer.parseInt(dateParts[0]));
            start.set(Calendar.MONTH, Integer.parseInt(dateParts[1]) - 1);
            start.set(Calendar.DAY_OF_MONTH, Integer.parseInt(dateParts[2]));
            start.set(Calendar.HOUR_OF_DAY, Integer.parseInt(timeParts[0]));
            start.set(Calendar.MINUTE, Integer.parseInt(timeParts[1]));
            start.set(Calendar.SECOND, timeParts.length >= 3 ? Integer.parseInt(timeParts[2]) : 0);
            start.set(Calendar.MILLISECOND, 0);
            return Math.max(0, AppClock.get().nowMs() - start.getTimeInMillis());
        } catch (Exception e) {
            return -1;
        }
    }

    /** 签到时间展示：有秒则显示 HH:mm:ss，否则 HH:mm。 */
    public static String formatCheckInTimeDisplay(String checkInTime) {
        if (checkInTime == null) {
            return "";
        }
        return checkInTime;
    }

    /**
     * 已使用时长计时器文案（X分Y秒），与待签到倒计时格式一致，每秒刷新。
     */
    public static String formatUsageTimer(String date, String checkInTime, String language) {
        return formatUsageTimer(date, checkInTime, language, null);
    }

    public static String formatUsageTimer(
            String date, String checkInTime, String language, Long checkInEpochMs) {
        long elapsed = elapsedMsSinceCheckIn(date, checkInTime, checkInEpochMs);
        if (elapsed < 0) {
            return "";
        }
        int totalSecs = (int) (elapsed / 1000);
        int mins = totalSecs / 60;
        int secs = totalSecs % 60;
        return String.format(java.util.Locale.getDefault(),
                I18nManager.translate(language, "orders.countdownFormat"), mins, secs);
    }

    /**
     * 从预约日期 + 签到时刻到当前的使用时长（已完成订单等静态展示用）。
     * 与后端 {@code TimeUtils.formatUsageDuration} 文案格式一致。
     */
    public static String formatUsageDuration(String date, String checkInTime, String language) {
        long elapsed = elapsedMsSinceCheckIn(date, checkInTime);
        if (elapsed < 0) {
            return "";
        }
        return formatDurationMinutes((int) (elapsed / 60000), language);
    }

    /** 将分钟数格式化为多语言时长文案。 */
    public static String formatDurationMinutes(int totalMins, String language) {
        int hours = totalMins / 60;
        int mins = totalMins % 60;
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

    /**
     * 订单总时长展示：解析库中任意语言的 duration 文案，按当前 App 语言重新格式化。
     */
    public static String localizeOrderDuration(String duration, String language) {
        if (duration == null || duration.isBlank()) {
            return "";
        }
        String trimmed = duration.trim();
        if ("本次学习".equals(trimmed) || "this session".equalsIgnoreCase(trimmed)
                || "本次學習".equals(trimmed)) {
            return I18nManager.translate(language, "msg.duration.default");
        }
        int minutes = parseDurationMinutes(trimmed);
        if (minutes >= 0) {
            return formatDurationMinutes(minutes, language);
        }
        return trimmed;
    }

    private static final Pattern HOURS_MINUTES_ZH =
            Pattern.compile("(\\d+)\\s*(?:小时|小時)\\s*(\\d+)\\s*(?:分钟|分鐘)");
    private static final Pattern HOURS_ONLY_ZH = Pattern.compile("(\\d+)\\s*(?:小时|小時)");
    private static final Pattern MINUTES_ONLY_ZH = Pattern.compile("(\\d+)\\s*(?:分钟|分鐘)");
    private static final Pattern HOURS_MINUTES_EN =
            Pattern.compile("(\\d+)\\s*h\\s*(\\d+)\\s*m", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOURS_ONLY_EN =
            Pattern.compile("(\\d+)\\s*(?:hours?|h)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MINUTES_ONLY_EN =
            Pattern.compile("(\\d+)\\s*(?:min|m)\\b", Pattern.CASE_INSENSITIVE);

    /** 解析时长文案为分钟数；无法识别时返回 -1。 */
    public static int parseDurationMinutes(String duration) {
        if (duration == null || duration.isBlank()) {
            return -1;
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
        return -1;
    }

    /** 分钟数格式化为 HH:mm。 */
    private static String minutesToHhmm(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        return String.format("%02d:%02d", h, m);
    }
}
