package com.studyroom.app.service;

import com.studyroom.app.entity.Reservation;
import com.studyroom.app.repository.ReservationRepository;
import com.studyroom.app.util.CheckInUtils;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 待签到订单维护：自动取消过期/超时订单，并修正旧版错误的签到截止时间。
 */
@Service
public class OrderMaintenanceService {

    private final ReservationRepository reservationRepository;
    private final ViolationService violationService;

    public OrderMaintenanceService(
            ReservationRepository reservationRepository,
            ViolationService violationService
    ) {
        this.reservationRepository = reservationRepository;
        this.violationService = violationService;
    }

    /** 定时任务入口，供 {@link SchedulingConfig} 调用。 */
    @Transactional
    public int processExpiredPendingOrders() {
        return cleanupStalePendingOrders().cancelled();
    }

    /** 定时任务：时段已结束的 ongoing 订单自动完成并记「未及时释放」违规。 */
    @Transactional
    public int processExpiredOngoingOrders() {
        List<Reservation> ongoing = reservationRepository.findByStatus("ongoing");
        int completed = 0;
        for (Reservation reservation : ongoing) {
            String date = TimeUtils.formatDate(reservation.getReservationDate());
            if (TimeUtils.isSlotEnded(date, reservation.getTimeSlot())
                    && completeOngoingNoRelease(reservation)) {
                completed++;
            }
        }
        return completed;
    }

    /**
     * 清理无效待签到订单：过期、时段已结束、签到超时，以及旧版错误签到截止时间。
     */
    /** 扫描全部 pending 订单并执行取消/截止时刻修正，返回详细结果供健康检查接口使用。 */
    @Transactional
    public CleanupResult cleanupStalePendingOrders() {
        List<Reservation> pending = reservationRepository.findByStatus("pending");
        List<Map<String, Object>> cancelledDetails = new ArrayList<>();
        List<Map<String, Object>> fixedDetails = new ArrayList<>();
        int cancelled = 0;
        int fixed = 0;

        for (Reservation reservation : pending) {
            String date = TimeUtils.formatDate(reservation.getReservationDate());
            if (shouldCancelStalePending(reservation, date)
                    && cancelPending(reservation)) {
                cancelled++;
                cancelledDetails.add(orderSummary(reservation, date, "stale"));
            } else if (shouldFixLegacyDeadline(reservation, date)) {
                int slotStart = TimeUtils.getSlotStartMinutes(reservation.getTimeSlot());
                String oldDeadline = reservation.getCheckInDeadline();
                reservation.setCheckInDeadline(TimeUtils.minutesToHHmm(slotStart));
                reservationRepository.save(reservation);
                fixed++;
                Map<String, Object> detail = orderSummary(reservation, date, "legacy_deadline_fixed");
                detail.put("oldCheckInDeadline", oldDeadline);
                detail.put("newCheckInDeadline", reservation.getCheckInDeadline());
                fixedDetails.add(detail);
            }
        }

        return new CleanupResult(cancelled, fixed, pending.size(), cancelledDetails, fixedDetails);
    }

    /** 日期已过、时段已结束或签到窗口已关闭则取消。 */
    private boolean shouldCancelStalePending(Reservation reservation, String date) {
        if (TimeUtils.isDateBeforeToday(date)) {
            return true;
        }
        if (TimeUtils.isSlotEnded(date, reservation.getTimeSlot())) {
            return true;
        }
        return CheckInUtils.getCheckInRejectReason(reservation) == CheckInUtils.RejectReason.TOO_LATE;
    }

    /** 旧版「开始+15分钟」截止时刻且仍可签到时，修正为时段开始时刻。 */
    private boolean shouldFixLegacyDeadline(Reservation reservation, String date) {
        if (!TimeUtils.isLegacyPreSlotCheckInDeadline(
                reservation.getTimeSlot(), reservation.getCheckInDeadline())) {
            return false;
        }
        if (TimeUtils.isDateBeforeToday(date)) {
            return false;
        }
        if (TimeUtils.isSlotEnded(date, reservation.getTimeSlot())) {
            return false;
        }
        return CheckInUtils.getCheckInRejectReason(reservation) != CheckInUtils.RejectReason.TOO_LATE;
    }

    /** 时段结束后强制完成 ongoing 订单并记违规；返回 false 表示已被用户释放或其他实例处理。 */
    private boolean completeOngoingNoRelease(Reservation reservation) {
        String duration = reservation.getCheckInTime() != null
                ? TimeUtils.formatUsageDuration(reservation.getCheckInTime(), "zh-CN")
                : TimeUtils.initialDuration("zh-CN");
        int updated = reservationRepository.completeOngoingIfStillActive(
                reservation.getId(), duration);
        if (updated == 0) {
            return false;
        }
        reservation.setStatus("completed");
        reservation.setDuration(duration);
        reservation.setCheckInDeadline(null);
        violationService.recordFromUnreleasedReservation(reservation);
        return true;
    }

    /** 取消 pending 订单并记录违规；返回 false 表示已被用户取消或其他实例处理。 */
    private boolean cancelPending(Reservation reservation) {
        int updated = reservationRepository.cancelPendingIfStillActive(reservation.getId());
        if (updated == 0) {
            return false;
        }
        reservation.setStatus("cancelled");
        reservation.setCheckInDeadline(null);
        violationService.recordFromExpiredReservation(reservation);
        return true;
    }

    /** 构建管理端/日志用的订单摘要 Map。 */
    private static Map<String, Object> orderSummary(Reservation r, String date, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("userId", r.getUserId());
        m.put("date", date);
        m.put("timeSlot", r.getTimeSlot());
        m.put("seatNumber", r.getSeatNumber());
        m.put("checkInDeadline", r.getCheckInDeadline());
        m.put("reason", reason);
        return m;
    }

    /** 清理任务执行结果摘要。 */
    public record CleanupResult(
            int cancelled,
            int fixed,
            int totalPending,
            List<Map<String, Object>> cancelledOrders,
            List<Map<String, Object>> fixedOrders
    ) {}
}
