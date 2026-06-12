package com.studyroom.app.service;

import com.studyroom.app.entity.Message;
import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.StudyRoom;
import com.studyroom.app.repository.MessageRepository;
import com.studyroom.app.repository.StudyRoomRepository;
import com.studyroom.app.util.RoomCatalog;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 订单状态变更时向用户 inbox 写入消息通知（含 eventKey/payload 供客户端多语言）。 */
@Service
public class NotificationService {

    private final MessageRepository messageRepository;
    private final StudyRoomRepository studyRoomRepository;

    public NotificationService(MessageRepository messageRepository, StudyRoomRepository studyRoomRepository) {
        this.messageRepository = messageRepository;
        this.studyRoomRepository = studyRoomRepository;
    }

    /** 写入一条站内消息；title/content 为简体展示文案，eventKey/payload 供 Android 本地化。 */
    @Transactional
    public void send(Long userId, String type, String eventKey, String title, String content, String payload) {
        Message message = new Message();
        message.setUserId(userId);
        message.setType(type);
        message.setEventKey(eventKey);
        message.setTitle(title);
        message.setContent(content);
        message.setPayload(payload);
        message.setTimeLabel("刚刚");
        message.setIsRead(false);
        messageRepository.save(message);
    }

    /** 预约成功：写入 booking_created 通知。 */
    @Transactional
    public void onOrderCreated(Reservation reservation) {
        String roomName = resolveRoomName(reservation.getRoomId());
        String date = TimeUtils.formatDate(reservation.getReservationDate());
        String slot = reservation.getTimeSlot();
        send(reservation.getUserId(), "success", "booking_created", "预约成功",
                "您已成功预约" + roomName + " " + reservation.getSeatNumber() + "号座位，预约时间："
                        + date + " " + slot,
                payload(reservation.getRoomId(), reservation.getSeatNumber(), date, slot, null, null, null));
    }

    /** 签到成功：写入 check_in 通知。 */
    @Transactional
    public void onOrderCheckedIn(Reservation reservation) {
        String roomName = resolveRoomName(reservation.getRoomId());
        send(reservation.getUserId(), "success", "check_in", "签到成功",
                "您已成功签到" + roomName + " " + reservation.getSeatNumber() + "号座位，祝学习愉快！",
                payload(reservation.getRoomId(), reservation.getSeatNumber(), null, null, null, null, null));
    }

    /** 预约取消：写入 booking_cancelled 通知（含 reasonKey）。 */
    @Transactional
    public void onOrderCancelled(Reservation reservation, String reason) {
        String roomName = resolveRoomName(reservation.getRoomId());
        String date = TimeUtils.formatDate(reservation.getReservationDate());
        String slot = reservation.getTimeSlot();
        String reasonKey = resolveCancelReasonKey(reason);
        send(reservation.getUserId(), "warning", "booking_cancelled", "预约取消",
                reason + "：" + roomName + " " + reservation.getSeatNumber() + "号座位，"
                        + date + " " + slot,
                payload(reservation.getRoomId(), reservation.getSeatNumber(), date, slot, reasonKey, null, null));
    }

    /** 主动释放座位：写入 study_completed 通知。 */
    @Transactional
    public void onOrderReleased(Reservation reservation) {
        String duration = reservation.getDuration() != null ? reservation.getDuration() : "本次学习";
        send(reservation.getUserId(), "success", "study_completed", "学习完成",
                "您已完成本次学习，" + duration + "，继续加油！",
                payload(null, null, null, null, null, duration, null));
    }

    /** 时段延长：写入 extended 通知。 */
    @Transactional
    public void onOrderExtended(Reservation reservation) {
        String roomName = resolveRoomName(reservation.getRoomId());
        send(reservation.getUserId(), "info", "extended", "时段延长",
                "您预约的" + roomName + "座位已延长至 " + reservation.getTimeSlot(),
                payload(reservation.getRoomId(), null, null, reservation.getTimeSlot(), null, null, null));
    }

    /** 签到提醒：写入 check_in_reminder 通知。 */
    @Transactional
    public void onCheckInReminder(Reservation reservation, int minutesLeft, Long orderId, String reminderKind) {
        String roomName = resolveRoomName(reservation.getRoomId());
        String title;
        String content;
        if ("deadline10".equals(reminderKind)) {
            title = "签到提醒";
            content = "您预约的" + roomName + "座位请在" + minutesLeft + "分钟内完成签到，逾期将自动取消";
        } else if ("atStart".equals(reminderKind)) {
            title = "签到提醒";
            content = "您预约的" + roomName + "座位已开始，请立即签到";
        } else {
            title = "即将签到";
            content = "您预约的" + roomName + "座位将在" + minutesLeft + "分钟后开始，请准时签到";
        }
        send(reservation.getUserId(), "warning", "check_in_reminder", title, content,
                payload(reservation.getRoomId(), reservation.getSeatNumber(), null,
                        reservation.getTimeSlot(), null, null, minutesLeft, orderId, reminderKind));
    }

    /** 累计违规满 3 次：写入 violation_ban 禁约通知。 */
    @Transactional
    public void onViolationBookingBan(Long userId, String banUntilLabel) {
        send(userId, "warning", "violation_ban", "预约受限",
                "您已累计违规3次，将于 " + banUntilLabel + " 前禁止预约",
                "{\"banUntil\":\"" + escapeJson(banUntilLabel) + "\"}");
    }

    /** 时段结束未释放：自动完成订单并写入 no_release 通知。 */
    @Transactional
    public void onOrderAutoCompletedNoRelease(Reservation reservation) {
        String roomName = resolveRoomName(reservation.getRoomId());
        send(reservation.getUserId(), "warning", "no_release", "未及时释放座位",
                "您预约的" + roomName + " " + reservation.getSeatNumber()
                        + "号座位在时段结束后未释放，系统已自动结束订单并记录1次违规",
                payload(reservation.getRoomId(), reservation.getSeatNumber(), null,
                        reservation.getTimeSlot(), null, null, null));
    }

    /** 超时未签到自动取消：写入 expired 通知。 */
    @Transactional
    public void onOrderExpired(Reservation reservation) {
        String roomName = resolveRoomName(reservation.getRoomId());
        send(reservation.getUserId(), "warning", "expired", "预约过期",
                "您预约的" + roomName + " " + reservation.getSeatNumber() + "号座位未在规定时间内签到，预约已自动取消",
                payload(reservation.getRoomId(), reservation.getSeatNumber(), null, null, null, null, null));
    }

    /** 将取消原因文案映射为客户端可本地化的 reasonKey。 */
    private static String resolveCancelReasonKey(String reason) {
        if ("管理员已取消您的预约".equals(reason)) {
            return "admin";
        }
        return "user";
    }

    /** 组装消息 payload JSON，供 Android MessageMapper 多语言渲染。 */
    private static String payload(Long roomId, Integer seatNumber, String date, String timeSlot,
                                  String reasonKey, String duration, Integer minutesLeft) {
        return payload(roomId, seatNumber, date, timeSlot, reasonKey, duration, minutesLeft, null, null);
    }

    private static String payload(Long roomId, Integer seatNumber, String date, String timeSlot,
                                  String reasonKey, String duration, Integer minutesLeft,
                                  Long orderId, String reminderKind) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        if (roomId != null) {
            sb.append("\"roomId\":").append(roomId);
            first = false;
        }
        if (seatNumber != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"seatNumber\":").append(seatNumber);
            first = false;
        }
        if (date != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"date\":\"").append(date).append('"');
            first = false;
        }
        if (timeSlot != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"timeSlot\":\"").append(timeSlot).append('"');
            first = false;
        }
        if (reasonKey != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"reasonKey\":\"").append(reasonKey).append('"');
            first = false;
        }
        if (duration != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"duration\":\"").append(escapeJson(duration)).append('"');
            first = false;
        }
        if (minutesLeft != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"minutesLeft\":").append(minutesLeft);
            first = false;
        }
        if (orderId != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"orderId\":").append(orderId);
            first = false;
        }
        if (reminderKind != null) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"reminderKind\":\"").append(escapeJson(reminderKind)).append('"');
        }
        sb.append('}');
        return sb.toString();
    }

    /** 转义 JSON 字符串中的反斜杠与双引号。 */
    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** 优先读数据库自习室名，否则回退 RoomCatalog 静态名。 */
    private String resolveRoomName(Long roomId) {
        StudyRoom room = studyRoomRepository.findById(roomId).orElse(null);
        if (room != null && room.getName() != null && !room.getName().isBlank()) {
            return room.getName();
        }
        return RoomCatalog.roomName(roomId);
    }
}
