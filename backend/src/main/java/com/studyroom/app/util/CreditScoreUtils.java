package com.studyroom.app.util;

import com.studyroom.app.dto.CreditBonusDto;
import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.Violation;
import com.studyroom.app.util.ViolationBanUtils.BanStatus;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 信用分：违规扣分 + 连续完成加分 + 无违规周期加分（上限 100）。 */
public final class CreditScoreUtils {

    public static final int BASE_SCORE = 100;
    public static final int PENALTY_PER_VIOLATION = 5;
    public static final int MIN_BOOKING_SCORE = 60;
    public static final int BONUS_PER_TWO_CONSECUTIVE = 5;
    public static final int BONUS_PER_CLEAN_PERIOD = 10;
    public static final int CLEAN_STREAK_DAYS = 30;
    public static final int CONSECUTIVE_COMPLETIONS = 2;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter VIOLATION_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private CreditScoreUtils() {}

    public record CreditScoreResult(
            int score,
            int violationPenalty,
            int consecutiveBonus,
            int cleanStreakBonus,
            List<CreditBonusDto> bonuses
    ) {}

    public static CreditScoreResult compute(
            List<Violation> violations,
            List<Reservation> reservations,
            LocalDateTime registeredAt,
            BanStatus banStatus
    ) {
        return compute(violations, reservations, registeredAt, banStatus, LocalDateTime.now(TimeUtils.ZONE));
    }

    static CreditScoreResult compute(
            List<Violation> violations,
            List<Reservation> reservations,
            LocalDateTime registeredAt,
            BanStatus banStatus,
            LocalDateTime now
    ) {
        List<Violation> validViolations = violations.stream()
                .filter(v -> !ViolationBanUtils.isBeforeRegistration(v, registeredAt))
                .sorted(Comparator
                        .comparing(Violation::getViolationDate)
                        .thenComparing(v -> parseViolationTime(v.getViolationTime())))
                .toList();

        List<CreditBonusDto> consecutiveItems = listConsecutiveBonuses(validViolations, reservations, registeredAt);
        List<CreditBonusDto> cleanItems = listCleanStreakBonuses(validViolations, registeredAt, banStatus, now);
        List<CreditBonusDto> bonuses = mergeBonuses(consecutiveItems, cleanItems);

        int violationCount = validViolations.size();
        int violationPenalty = violationCount * PENALTY_PER_VIOLATION;
        int consecutiveBonus = consecutiveItems.stream().mapToInt(CreditBonusDto::getPoints).sum();
        int cleanStreakBonus = cleanItems.stream().mapToInt(CreditBonusDto::getPoints).sum();
        int raw = BASE_SCORE - violationPenalty + consecutiveBonus + cleanStreakBonus;
        int score = Math.min(BASE_SCORE, Math.max(0, raw));
        return new CreditScoreResult(score, violationPenalty, consecutiveBonus, cleanStreakBonus, bonuses);
    }

    private static List<CreditBonusDto> mergeBonuses(
            List<CreditBonusDto> consecutiveItems,
            List<CreditBonusDto> cleanItems
    ) {
        List<CreditBonusDto> merged = new ArrayList<>(consecutiveItems.size() + cleanItems.size());
        merged.addAll(consecutiveItems);
        merged.addAll(cleanItems);
        merged.sort(Comparator
                .comparing(CreditBonusDto::getDate).reversed()
                .thenComparing(CreditBonusDto::getTime).reversed());
        return merged;
    }

    /** 连续完成 2 次预约且其间无违规，每达成一次 +5。 */
    static List<CreditBonusDto> listConsecutiveBonuses(
            List<Violation> validViolations,
            List<Reservation> reservations,
            LocalDateTime registeredAt
    ) {
        List<Reservation> completed = reservations.stream()
                .filter(r -> "completed".equals(r.getStatus()))
                .filter(r -> !isReservationBeforeRegistration(r, registeredAt))
                .sorted(Comparator.comparing(CreditScoreUtils::completionDateTime))
                .toList();

        List<CreditBonusDto> items = new ArrayList<>();
        int consecutive = 0;
        LocalDateTime previousCompletion = null;

        for (Reservation reservation : completed) {
            LocalDateTime completedAt = completionDateTime(reservation);
            if (previousCompletion != null
                    && hasViolationBetween(validViolations, previousCompletion, completedAt)) {
                consecutive = 1;
            } else {
                consecutive++;
            }
            if (consecutive >= CONSECUTIVE_COMPLETIONS) {
                items.add(toBonusDto("consecutive", BONUS_PER_TWO_CONSECUTIVE, completedAt));
                consecutive = 0;
            }
            previousCompletion = completedAt;
        }
        return items;
    }

    /** 禁约期结束后（或末次违规后），每满 30 天无新违规 +10。 */
    static List<CreditBonusDto> listCleanStreakBonuses(
            List<Violation> validViolations,
            LocalDateTime registeredAt,
            BanStatus banStatus,
            LocalDateTime now
    ) {
        List<CreditBonusDto> items = new ArrayList<>();
        if (banStatus.active()) {
            return items;
        }
        LocalDateTime resetPoint = cleanStreakStart(validViolations, registeredAt);
        if (now.isBefore(resetPoint)) {
            return items;
        }
        long periods = ChronoUnit.DAYS.between(resetPoint, now) / CLEAN_STREAK_DAYS;
        for (long i = 1; i <= periods; i++) {
            LocalDateTime earnedAt = resetPoint.plusDays(CLEAN_STREAK_DAYS * i);
            if (!earnedAt.isAfter(now)) {
                items.add(toBonusDto("clean_streak", BONUS_PER_CLEAN_PERIOD, earnedAt));
            }
        }
        return items;
    }

    static LocalDateTime cleanStreakStart(List<Violation> validViolations, LocalDateTime registeredAt) {
        if (validViolations.isEmpty()) {
            return registeredAt;
        }
        Violation last = validViolations.get(validViolations.size() - 1);
        LocalDateTime lastAt = violationDateTime(last);
        if (validViolations.size() % ViolationBanUtils.VIOLATIONS_PER_BAN == 0) {
            return lastAt.plusHours(ViolationBanUtils.BAN_HOURS);
        }
        return lastAt;
    }

    private static CreditBonusDto toBonusDto(String type, int points, LocalDateTime earnedAt) {
        return new CreditBonusDto(
                type,
                points,
                earnedAt.format(DATE_FMT),
                earnedAt.format(TIME_FMT));
    }

    private static boolean hasViolationBetween(
            List<Violation> violations,
            LocalDateTime afterExclusive,
            LocalDateTime endInclusive
    ) {
        for (Violation violation : violations) {
            LocalDateTime at = violationDateTime(violation);
            if (at.isAfter(afterExclusive) && !at.isAfter(endInclusive)) {
                return true;
            }
        }
        return false;
    }

    static LocalDateTime completionDateTime(Reservation reservation) {
        int endMinutes = TimeUtils.getSlotEndMinutes(reservation.getTimeSlot());
        return LocalDateTime.of(
                reservation.getReservationDate(),
                LocalTime.of(endMinutes / 60, endMinutes % 60));
    }

    static LocalDateTime violationDateTime(Violation violation) {
        return LocalDateTime.of(violation.getViolationDate(), parseViolationTime(violation.getViolationTime()));
    }

    private static boolean isReservationBeforeRegistration(Reservation reservation, LocalDateTime registeredAt) {
        return completionDateTime(reservation).isBefore(registeredAt);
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
