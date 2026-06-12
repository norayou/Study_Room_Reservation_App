package com.studyroom.app.util;

import com.studyroom.app.entity.Reservation;

/**
 * 签到时间窗口校验，与 Android 端 {@code CheckInUtils} 逻辑一致。
 * <p>时段开始前预约：窗口为 [start−15, start]；时段中预约：窗口为 [deadline−15, min(deadline, end)]。</p>
 */
public final class CheckInUtils {

    /** 签到被拒原因，对应 App 端 i18n key。 */
    public enum RejectReason {
        /** 预约日期不是今天。 */
        NOT_TODAY,
        /** 尚未进入签到时间窗口。 */
        TOO_EARLY,
        /** 已超过签到截止时间。 */
        TOO_LATE
    }

    private CheckInUtils() {}

    /** 返回 null 表示当前时刻允许签到。 */
    public static RejectReason getCheckInRejectReason(Reservation order) {
        if (!TimeUtils.formatDate(order.getReservationDate()).equals(TimeUtils.todayDateString())) {
            return RejectReason.NOT_TODAY;
        }

        String[] parts = order.getTimeSlot().split("-");
        if (parts.length != 2) {
            return RejectReason.TOO_EARLY;
        }

        int now = TimeUtils.timeToMinutes(TimeUtils.currentTimeHHmm());
        int slotStart = TimeUtils.timeToMinutes(parts[0]);
        int slotEnd = TimeUtils.timeToMinutes(parts[1]);
        String deadlineStr = order.getCheckInDeadline() != null
                ? order.getCheckInDeadline()
                : TimeUtils.minutesToHHmm(slotStart);
        int deadline = TimeUtils.timeToMinutes(deadlineStr);

        if (deadline <= slotStart) {
            int windowStart = slotStart - TimeUtils.CHECK_IN_GRACE_MINUTES;
            if (now < windowStart) {
                return RejectReason.TOO_EARLY;
            }
            if (now > deadline) {
                return RejectReason.TOO_LATE;
            }
            return null;
        }

        int windowStart = deadline - TimeUtils.CHECK_IN_GRACE_MINUTES;
        if (now < windowStart) {
            return RejectReason.TOO_EARLY;
        }
        int windowEnd = Math.min(deadline, slotEnd);
        if (now > windowEnd) {
            return RejectReason.TOO_LATE;
        }
        return null;
    }
}
