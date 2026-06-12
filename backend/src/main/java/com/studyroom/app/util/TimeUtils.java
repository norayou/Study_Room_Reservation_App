package com.studyroom.app.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** 业务时区、时段解析、签到截止时间与使用时长格式化。 */
public final class TimeUtils {

    /** 业务时间与 App 展示统一使用北京时间 */
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_HMS_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static final int CHECK_IN_GRACE_MINUTES = 15;

    private TimeUtils() {}

    /** 解析 yyyy-MM-dd 为 LocalDate（业务时区无关，仅日期）。 */
    public static LocalDate parseDate(String date) {
        return LocalDate.parse(date, DATE_FMT);
    }

    /** LocalDate 格式化为 yyyy-MM-dd。 */
    public static String formatDate(LocalDate date) {
        return date.format(DATE_FMT);
    }

    /** 当前北京时间 HH:mm。 */
    public static String currentTimeHHmm() {
        return LocalTime.now(ZONE).format(TIME_FMT);
    }

    /** 当前北京时间 HH:mm:ss（签到时刻等需精确到秒的场合）。 */
    public static String currentTimeHhmmss() {
        return LocalTime.now(ZONE).format(TIME_HMS_FMT);
    }

    /** 今日日期 yyyy-MM-dd（北京时间）。 */
    public static String todayDateString() {
        return LocalDate.now(ZONE).format(DATE_FMT);
    }

    /** 当前时刻毫秒时间戳（与 JVM 时钟一致，校时由客户端负责）。 */
    public static long currentTimeMillis() {
        return System.currentTimeMillis();
    }

    /** HH:mm 转当日分钟数。 */
    public static int timeToMinutes(String hhmm) {
        String[] parts = hhmm.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    /** @deprecated use {@link #computeCheckInDeadlineForNewOrder(String, String)} */
    @Deprecated
    public static String computeCheckInDeadline(String timeSlot) {
        return minutesToHHmm(getSlotStartMinutes(timeSlot));
    }

    /** 时段字符串的起始分钟数（如 08:00-12:00 → 480）。 */
    public static int getSlotStartMinutes(String timeSlot) {
        String[] parts = timeSlot.split("-");
        if (parts.length != 2) {
            return 0;
        }
        return timeToMinutes(parts[0]);
    }

    /** 时段字符串的结束分钟数。 */
    public static int getSlotEndMinutes(String timeSlot) {
        String[] parts = timeSlot.split("-");
        if (parts.length != 2) {
            return 24 * 60;
        }
        return timeToMinutes(parts[1]);
    }

    /** 分钟数格式化为 HH:mm。 */
    public static String minutesToHHmm(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    /** 预约日期是否早于今天（北京时间）。 */
    public static boolean isDateBeforeToday(String date) {
        return parseDate(date).isBefore(LocalDate.now(ZONE));
    }

    /** 判断指定日期+时段是否已结束（早于今天，或今天且当前时刻 ≥ 时段结束）。 */
    public static boolean isSlotEnded(String date, String timeSlot) {
        LocalDate reservationDate = parseDate(date);
        LocalDate today = LocalDate.now(ZONE);
        if (reservationDate.isBefore(today)) {
            return true;
        }
        if (reservationDate.isAfter(today)) {
            return false;
        }
        return timeToMinutes(currentTimeHHmm()) >= getSlotEndMinutes(timeSlot);
    }

    /** 当前是否处于该时段内（仅当 date 为今天时可能为 true）。 */
    public static boolean isBookingDuringActiveSlot(String date, String timeSlot) {
        if (!formatDate(parseDate(date)).equals(todayDateString())) {
            return false;
        }
        int now = timeToMinutes(currentTimeHHmm());
        int start = getSlotStartMinutes(timeSlot);
        int end = getSlotEndMinutes(timeSlot);
        return now >= start && now < end;
    }

    /** 旧版签到截止：时段开始后 15 分钟（与新版「时段开始前预约」规则不同）。 */
    public static String legacyPreSlotCheckInDeadline(String timeSlot) {
        return minutesToHHmm(getSlotStartMinutes(timeSlot) + CHECK_IN_GRACE_MINUTES);
    }

    /** 判断是否为旧版「时段开始+15分钟」签到截止时间。 */
    public static boolean isLegacyPreSlotCheckInDeadline(String timeSlot, String deadline) {
        if (deadline == null || timeSlot == null) {
            return false;
        }
        return timeToMinutes(deadline) == getSlotStartMinutes(timeSlot) + CHECK_IN_GRACE_MINUTES;
    }

    /**
     * 新订单签到截止时间：
     * 时段开始前预约 → 时段开始时刻；时段进行中预约 → 当前 +15 分钟（不超过时段结束）。
     */
    public static String computeCheckInDeadlineForNewOrder(String date, String timeSlot) {
        int slotStart = getSlotStartMinutes(timeSlot);
        if (isBookingDuringActiveSlot(date, timeSlot)) {
            int now = timeToMinutes(currentTimeHHmm());
            int end = getSlotEndMinutes(timeSlot);
            return minutesToHHmm(Math.min(now + CHECK_IN_GRACE_MINUTES, end));
        }
        return minutesToHHmm(slotStart);
    }

    /** 从签到时刻到当前的使用时长文案（多语言）。 */
    public static String formatUsageDuration(String checkInTime, String language) {
        int[] start = parseHms(checkInTime);
        LocalTime startTime = LocalTime.of(start[0], start[1], start[2]);
        LocalTime now = LocalTime.now(ZONE);
        long totalMins = Math.max(0,
                java.time.Duration.between(startTime, now).toMinutes());
        int hours = (int) (totalMins / 60);
        int mins = (int) (totalMins % 60);

        if ("en-US".equals(language)) {
            if (hours == 0) return mins + " min";
            return mins > 0 ? hours + "h " + mins + "m" : hours + " hours";
        }
        if ("zh-TW".equals(language)) {
            if (hours == 0) return mins + "分鐘";
            return mins > 0 ? hours + "小時" + mins + "分鐘" : hours + "小時";
        }
        if (hours == 0) return mins + "分钟";
        return mins > 0 ? hours + "小时" + mins + "分钟" : hours + "小时";
    }

    /** 刚签到时的初始时长展示（0 分钟）。 */
    public static String initialDuration(String language) {
        if ("en-US".equals(language)) return "0 min";
        if ("zh-TW".equals(language)) return "0分鐘";
        return "0分钟";
    }

    /** 解析 HH:mm 或 HH:mm:ss 为 [小时, 分钟, 秒]；无秒时默认为 0。 */
    private static int[] parseHms(String time) {
        String[] parts = time.split(":");
        int sec = parts.length >= 3 ? Integer.parseInt(parts[2]) : 0;
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), sec};
    }
}
