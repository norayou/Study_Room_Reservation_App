package com.studyroom.app.util;

import com.studyroom.app.data.Order;

/**
 * 签到时间窗口判断（与后端 CheckInUtils 规则一致）。
 * <p>
 * 时段开始前预约：截止时刻 = 时段开始，窗口为开始前 15 分钟至开始时刻；
 * 时段进行中预约：截止时刻 = 预约后 15 分钟，窗口为预约时刻至截止时刻。
 */
public final class CheckInUtils {

    /** 签到宽限时间（分钟）。 */
    public static final int CHECK_IN_GRACE_MINUTES = 15;

    private CheckInUtils() {
    }

    /**
     * 判断当前是否允许签到；允许则返回 null，否则返回 I18n toast key。
     */
    public static String getCheckInErrorKey(Order order) {
        if (order == null || !"pending".equals(order.status)) {
            return null;
        }
        if (!AppClock.get().todayDateString().equals(order.date)) {
            return "toast.checkInNotToday";
        }

        String[] parts = order.timeSlot.split("-");
        if (parts.length != 2) {
            return "toast.checkInTooEarly";
        }

        int now = AppClock.get().currentTimeMinutes();
        int slotStart = parseTimeMinutes(parts[0]);
        int slotEnd = parseTimeMinutes(parts[1]);
        String deadlineStr = order.checkInDeadline != null
                ? order.checkInDeadline
                : minutesToHhmm(slotStart);
        int deadline = parseTimeMinutes(deadlineStr);

        if (deadline <= slotStart) {
            // 时段开始前预约：在 [start-15, start] 内签到
            int windowStart = slotStart - CHECK_IN_GRACE_MINUTES;
            if (now < windowStart) {
                return "toast.checkInTooEarly";
            }
            if (now > deadline) {
                return "toast.checkInTooLate";
            }
            return null;
        }

        // 时段进行中预约：在 [deadline-15, min(deadline, slotEnd)] 内签到
        int windowStart = deadline - CHECK_IN_GRACE_MINUTES;
        if (now < windowStart) {
            return "toast.checkInTooEarly";
        }
        int windowEnd = Math.min(deadline, slotEnd);
        if (now > windowEnd) {
            return "toast.checkInTooLate";
        }
        return null;
    }

    /** 将 HH:mm 解析为当日分钟数（0–1439）。 */
    private static int parseTimeMinutes(String hhmm) {
        String[] parts = hhmm.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    /** 分钟数格式化为 HH:mm。 */
    private static String minutesToHhmm(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }
}
