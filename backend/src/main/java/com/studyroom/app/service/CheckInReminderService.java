package com.studyroom.app.service;

import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.User;
import com.studyroom.app.repository.MessageRepository;
import com.studyroom.app.repository.ReservationRepository;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** 待签到订单的站内签到提醒（开始前 15 分钟 / 时段开始时 / 截止前 10 分钟）。 */
@Service
public class CheckInReminderService {

    private static final int PRE_SLOT_REMINDER_MINUTES = 15;
    private static final int MID_SLOT_REMINDER_MINUTES = 10;

    private final ReservationRepository reservationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public CheckInReminderService(
            ReservationRepository reservationRepository,
            MessageRepository messageRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.reservationRepository = reservationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    /** 扫描今日 pending 订单并发送签到提醒，返回本次发送条数。 */
    @Transactional
    public int processReminders() {
        LocalDate today = LocalDate.now(TimeUtils.ZONE);
        List<Reservation> pending = reservationRepository.findByStatusAndReservationDate("pending", today);
        int sent = 0;
        for (Reservation reservation : pending) {
            sent += trySendReminder(reservation);
        }
        return sent;
    }

    private int trySendReminder(Reservation reservation) {
        User user = userRepository.findById(reservation.getUserId()).orElse(null);
        if (user == null || !user.isNotificationsEnabled()) {
            return 0;
        }

        int now = TimeUtils.timeToMinutes(TimeUtils.currentTimeHHmm());
        int slotStart = TimeUtils.getSlotStartMinutes(reservation.getTimeSlot());
        String deadlineStr = reservation.getCheckInDeadline() != null
                ? reservation.getCheckInDeadline()
                : TimeUtils.minutesToHHmm(slotStart);
        int deadline = TimeUtils.timeToMinutes(deadlineStr);

        if (deadline <= slotStart) {
            int minutesUntilStart = slotStart - now;
            if (user.isReminderStart() && minutesUntilStart == 0) {
                return sendOnce(reservation, "atStart", 0) ? 1 : 0;
            }
            if (user.isReminder15Min()
                    && minutesUntilStart > 0
                    && minutesUntilStart <= PRE_SLOT_REMINDER_MINUTES) {
                return sendOnce(reservation, "pre15", minutesUntilStart) ? 1 : 0;
            }
            return 0;
        }

        int minutesUntilDeadline = deadline - now;
        if (minutesUntilDeadline > 0 && minutesUntilDeadline <= MID_SLOT_REMINDER_MINUTES) {
            return sendOnce(reservation, "deadline10", minutesUntilDeadline) ? 1 : 0;
        }
        return 0;
    }

    private boolean sendOnce(Reservation reservation, String reminderKind, int minutesLeft) {
        String marker = reminderMarker(reservation.getId(), reminderKind);
        if (messageRepository.existsByUserIdAndEventKeyAndPayloadContaining(
                reservation.getUserId(), "check_in_reminder", marker)) {
            return false;
        }
        notificationService.onCheckInReminder(reservation, minutesLeft, reservation.getId(), reminderKind);
        return true;
    }

    static String reminderMarker(Long orderId, String reminderKind) {
        return "\"orderId\":" + orderId + ",\"reminderKind\":\"" + reminderKind + "\"";
    }
}
