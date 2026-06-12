package com.studyroom.app.util;

import com.studyroom.app.entity.Violation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;

/** 累计违规禁约：每满 3 次违规，自触发违规起禁约 1 天。 */
public final class ViolationBanUtils {

    public static final int VIOLATIONS_PER_BAN = 3;
    public static final int BAN_HOURS = 24;

    private static final DateTimeFormatter VIOLATION_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter BAN_UNTIL_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ViolationBanUtils() {}

    public record BanStatus(boolean active, LocalDateTime banUntil, String banUntilLabel) {
        public static BanStatus none() {
            return new BanStatus(false, null, null);
        }
    }

    /** 注册后有效违规，按时间升序。 */
    public static List<Violation> sortedValidViolations(List<Violation> violations, LocalDateTime registeredAt) {
        return violations.stream()
                .filter(v -> !isBeforeRegistration(v, registeredAt))
                .sorted(Comparator
                        .comparing(Violation::getViolationDate)
                        .thenComparing(v -> parseViolationTime(v.getViolationTime())))
                .toList();
    }

    /**
     * 当前周期内的违规次数：满 3 次禁约 1 天，禁约期结束后清零并重新累计（0/3 起算）。
     */
    public static int countCurrentCycleViolations(List<Violation> violations, LocalDateTime registeredAt) {
        return countCurrentCycleViolations(violations, registeredAt, LocalDateTime.now(TimeUtils.ZONE));
    }

    static int countCurrentCycleViolations(
            List<Violation> violations, LocalDateTime registeredAt, LocalDateTime now) {
        List<Violation> valid = sortedValidViolations(violations, registeredAt);
        int completedCycles = countCompletedBanCycles(valid, now);
        return valid.size() - completedCycles * VIOLATIONS_PER_BAN;
    }

    /** 根据有效违规列表计算当前是否处于禁约期。 */
    public static BanStatus computeBanStatus(List<Violation> violations, LocalDateTime registeredAt) {
        List<Violation> valid = sortedValidViolations(violations, registeredAt);
        LocalDateTime now = LocalDateTime.now(TimeUtils.ZONE);
        int completedCycles = countCompletedBanCycles(valid, now);
        int cycleStart = completedCycles * VIOLATIONS_PER_BAN;
        if (valid.size() < cycleStart + VIOLATIONS_PER_BAN) {
            return BanStatus.none();
        }
        Violation trigger = valid.get(cycleStart + VIOLATIONS_PER_BAN - 1);
        LocalDateTime banUntil = toDateTime(trigger).plusHours(BAN_HOURS);
        if (!now.isBefore(banUntil)) {
            return BanStatus.none();
        }
        return new BanStatus(true, banUntil, banUntil.format(BAN_UNTIL_FMT));
    }

    /** 已结束禁约的完整周期数（每 3 次违规且禁约 24h 已过的算 1 个周期）。 */
    private static int countCompletedBanCycles(List<Violation> validSorted, LocalDateTime now) {
        int completed = 0;
        int index = 0;
        while (index + VIOLATIONS_PER_BAN <= validSorted.size()) {
            Violation trigger = validSorted.get(index + VIOLATIONS_PER_BAN - 1);
            LocalDateTime banUntil = toDateTime(trigger).plusHours(BAN_HOURS);
            if (now.isBefore(banUntil)) {
                break;
            }
            completed++;
            index += VIOLATIONS_PER_BAN;
        }
        return completed;
    }

    public static boolean isBeforeRegistration(Violation violation, LocalDateTime registeredAt) {
        LocalDate date = violation.getViolationDate();
        if (date == null) {
            return true;
        }
        return LocalDateTime.of(date, parseViolationTime(violation.getViolationTime())).isBefore(registeredAt);
    }

    private static LocalDateTime toDateTime(Violation violation) {
        return LocalDateTime.of(
                violation.getViolationDate(),
                parseViolationTime(violation.getViolationTime()));
    }

    private static LocalTime parseViolationTime(String time) {
        if (time == null || time.isBlank()) {
            return LocalTime.MIDNIGHT;
        }
        try {
            return LocalTime.parse(time.trim(), VIOLATION_TIME_FMT);
        } catch (DateTimeParseException ignored) {
            return LocalTime.MIDNIGHT;
        }
    }
}
