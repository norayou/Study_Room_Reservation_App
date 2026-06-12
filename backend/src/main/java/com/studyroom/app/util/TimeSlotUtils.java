package com.studyroom.app.util;

/** 时段重叠判断与续时（08–12 → 08–18 → 08–22）。 */
public final class TimeSlotUtils {

    public static final int SLOT_DURATION_HOURS = 4;

    private TimeSlotUtils() {}

    /** 判断两个时段是否时间重叠（用于座位占用计算）。 */
    public static boolean timeSlotsOverlap(String a, String b) {
        int[] rangeA = parseRange(a);
        int[] rangeB = parseRange(b);
        if (rangeA == null || rangeB == null) return a.equals(b);
        return rangeA[0] < rangeB[1] && rangeB[0] < rangeA[1];
    }

    /** 当前时段结束时间是否早于 22:00（还可续时）。 */
    public static boolean canExtendTimeSlot(String timeSlot) {
        int[] range = parseRange(timeSlot);
        if (range == null) return false;
        return range[1] < 22 * 60;
    }

    /** 将时段延长一档：08–12 → 08–18 → 08–22；无法再延长时返回 null。 */
    public static ExtendResult extendTimeSlot(String timeSlot) {
        int[] range = parseRange(timeSlot);
        if (range == null || range[1] >= 22 * 60) return null;

        int newEndMin;
        if (range[1] <= 12 * 60) {
            newEndMin = 18 * 60;
        } else if (range[1] <= 18 * 60) {
            newEndMin = 22 * 60;
        } else {
            return null;
        }

        String newTimeSlot = minutesToHHmm(range[0]) + "-" + minutesToHHmm(newEndMin);
        return new ExtendResult(newTimeSlot, SLOT_DURATION_HOURS, 1);
    }

    /** 按语言生成订单 extendNote 展示文案。 */
    public static String buildExtendNote(String language, ExtendResult result) {
        if ("en-US".equals(language)) {
            return "Extended " + result.addedHours() + "h (" + result.addedPeriods()
                    + " slot). Current: " + result.newTimeSlot();
        }
        if ("zh-TW".equals(language)) {
            return "已延長 " + result.addedHours() + " 小時（新增 " + result.addedPeriods()
                    + " 個時段），當前預約：" + result.newTimeSlot();
        }
        return "已延长 " + result.addedHours() + " 小时（新增 " + result.addedPeriods()
                + " 个时段），当前预约：" + result.newTimeSlot();
    }

    /** 解析 HH:mm-HH:mm 为 [startMin, endMin]，非法返回 null。 */
    private static int[] parseRange(String timeSlot) {
        String[] parts = timeSlot.split("-");
        if (parts.length != 2) return null;
        try {
            int start = timeToMinutes(parts[0]);
            int end = timeToMinutes(parts[1]);
            return new int[]{start, end};
        } catch (Exception e) {
            return null;
        }
    }

    /** HH:mm 转当日分钟数。 */
    private static int timeToMinutes(String hhmm) {
        String[] p = hhmm.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    /** 分钟数格式化为 HH:mm。 */
    private static String minutesToHHmm(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    /** 续时结果：新时段、增加小时数、增加段数。 */
    public record ExtendResult(String newTimeSlot, int addedHours, int addedPeriods) {}
}
