package com.studyroom.app.service;

import com.studyroom.app.dto.CreateOrderRequest;
import com.studyroom.app.dto.ExtendResponse;
import com.studyroom.app.dto.OrderDto;
import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.StudyRoom;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.ReservationRepository;
import com.studyroom.app.repository.StudyRoomRepository;
import com.studyroom.app.security.AuthUtils;
import com.studyroom.app.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 预约订单业务：创建、签到、取消、续时、释放座位。
 * 签到规则与 {@link CheckInUtils}、{@link TimeUtils} 保持一致。
 */
@Service
public class OrderService {

    private static final Map<CheckInUtils.RejectReason, String> REJECT_MESSAGES = Map.of(
            CheckInUtils.RejectReason.NOT_TODAY, "CHECK_IN_NOT_TODAY",
            CheckInUtils.RejectReason.TOO_EARLY, "CHECK_IN_TOO_EARLY",
            CheckInUtils.RejectReason.TOO_LATE, "CHECK_IN_TOO_LATE"
    );

    private final ReservationRepository reservationRepository;
    private final StudyRoomRepository studyRoomRepository;
    private final NotificationService notificationService;
    private final CreditScoreService creditScoreService;

    public OrderService(
            ReservationRepository reservationRepository,
            StudyRoomRepository studyRoomRepository,
            NotificationService notificationService,
            CreditScoreService creditScoreService
    ) {
        this.reservationRepository = reservationRepository;
        this.studyRoomRepository = studyRoomRepository;
        this.notificationService = notificationService;
        this.creditScoreService = creditScoreService;
    }

    /** 查询当前用户的预约列表，可按 status 过滤。 */
    public List<OrderDto> listOrders(String status) {
        Long userId = AuthUtils.currentUserId();
        List<Reservation> reservations = status == null || status.isBlank()
                ? reservationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                : reservationRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status);
        return reservations.stream().map(this::toDto).toList();
    }

    /** 创建预约：时段未结束且座位可用时允许下单，并写入签到截止时间。 */
    @Transactional
    public OrderDto createOrder(CreateOrderRequest request) {
        Long userId = AuthUtils.currentUserId();
        creditScoreService.assertCanBook(userId);
        StudyRoom room = studyRoomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new BusinessException("自习室不存在"));
        if (!Boolean.TRUE.equals(room.getIsOpen())) {
            throw new BusinessException("自习室暂未开放");
        }
        if (TimeUtils.isDateBeforeToday(request.getDate())) {
            throw new BusinessException("SLOT_ENDED");
        }
        if (TimeUtils.isSlotEnded(request.getDate(), request.getTimeSlot())) {
            throw new BusinessException("SLOT_ENDED");
        }

        LocalDate date = TimeUtils.parseDate(request.getDate());
        List<String> activeStatuses = List.of("pending", "ongoing");
        List<Reservation> roomOrders = reservationRepository
                .findActiveByRoomAndDateForUpdate(request.getRoomId(), date, activeStatuses);

        if (!SeatUtils.isSeatBookable(
                roomOrders,
                request.getRoomId(),
                room.getTotalSeats(),
                request.getDate(),
                request.getTimeSlot(),
                request.getSeatNumber()
        )) {
            throw new BusinessException("SEAT_ALREADY_BOOKED");
        }
        assertUserSlotAvailable(userId, date, request.getTimeSlot(), null);

        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setRoomId(request.getRoomId());
        reservation.setSeatNumber(request.getSeatNumber());
        reservation.setReservationDate(date);
        reservation.setTimeSlot(request.getTimeSlot());
        reservation.setStatus("pending");
        reservation.setCheckInDeadline(
                TimeUtils.computeCheckInDeadlineForNewOrder(request.getDate(), request.getTimeSlot()));
        try {
            reservationRepository.save(reservation);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("SEAT_ALREADY_BOOKED");
        }
        notificationService.onOrderCreated(reservation);
        return toDto(reservation);
    }

    /** 在签到窗口内将 pending 订单转为 ongoing。 */
    @Transactional
    public OrderDto checkIn(Long id) {
        Reservation reservation = getOwnedReservation(id);
        if (!"pending".equals(reservation.getStatus())) {
            throw new BusinessException("订单状态不允许签到");
        }
        CheckInUtils.RejectReason reason = CheckInUtils.getCheckInRejectReason(reservation);
        if (reason != null) {
            throw new BusinessException(REJECT_MESSAGES.get(reason));
        }
        reservation.setStatus("ongoing");
        reservation.setCheckInTime(TimeUtils.currentTimeHhmmss());
        reservation.setDuration(TimeUtils.initialDuration("zh-CN"));
        reservation.setCheckInDeadline(null);
        reservationRepository.save(reservation);
        notificationService.onOrderCheckedIn(reservation);
        return toDto(reservation);
    }

    /** 用户主动取消 pending 订单。 */
    @Transactional
    public OrderDto cancel(Long id) {
        Reservation reservation = getOwnedReservation(id);
        if (!"pending".equals(reservation.getStatus())) {
            throw new BusinessException("CANCEL_NOT_ALLOWED");
        }
        reservation.setStatus("cancelled");
        reservation.setCheckInDeadline(null);
        reservationRepository.save(reservation);
        notificationService.onOrderCancelled(reservation, "您已取消预约");
        return toDto(reservation);
    }

    /** 判断 ongoing 订单是否还可续时（未超过 22:00 且延长后座位无冲突）。 */
    public boolean canExtend(Long id) {
        Reservation reservation = getOwnedReservation(id);
        return computeCanExtend(reservation);
    }

    private boolean computeCanExtend(Reservation reservation) {
        if (!"ongoing".equals(reservation.getStatus())) {
            return false;
        }
        TimeSlotUtils.ExtendResult result = TimeSlotUtils.extendTimeSlot(reservation.getTimeSlot());
        if (result == null) {
            return false;
        }
        if (hasUserSlotConflict(
                reservation.getUserId(), reservation.getReservationDate(), result.newTimeSlot(), reservation.getId())) {
            return false;
        }
        return isExtendSlotAvailable(reservation, result.newTimeSlot(), false);
    }

    /** 同一用户同一天重叠时段仅允许一笔 pending/ongoing 预约。 */
    private void assertUserSlotAvailable(
            Long userId, LocalDate date, String timeSlot, Long excludeReservationId) {
        if (hasUserSlotConflict(userId, date, timeSlot, excludeReservationId)) {
            throw new BusinessException("USER_SLOT_ALREADY_BOOKED");
        }
    }

    private boolean hasUserSlotConflict(
            Long userId, LocalDate date, String timeSlot, Long excludeReservationId) {
        List<Reservation> userActive = reservationRepository.findByUserIdAndReservationDateAndStatusIn(
                userId, date, List.of("pending", "ongoing"));
        for (Reservation existing : userActive) {
            if (excludeReservationId != null && excludeReservationId.equals(existing.getId())) {
                continue;
            }
            if (TimeSlotUtils.timeSlotsOverlap(existing.getTimeSlot(), timeSlot)) {
                return true;
            }
        }
        return false;
    }

    /** 校验延长后时段内座位是否可用；写入前使用 forUpdate 加锁再查。 */
    private boolean isExtendSlotAvailable(Reservation reservation, String newTimeSlot, boolean forUpdate) {
        StudyRoom room = studyRoomRepository.findById(reservation.getRoomId()).orElse(null);
        if (room == null) {
            return false;
        }
        String date = TimeUtils.formatDate(reservation.getReservationDate());
        List<String> activeStatuses = List.of("pending", "ongoing");
        List<Reservation> roomOrders = forUpdate
                ? reservationRepository.findActiveByRoomAndDateForUpdate(
                        reservation.getRoomId(), reservation.getReservationDate(), activeStatuses)
                : reservationRepository.findByRoomIdAndReservationDateAndStatusIn(
                        reservation.getRoomId(), reservation.getReservationDate(), activeStatuses);
        return SeatUtils.isSeatBookableExcluding(
                roomOrders,
                reservation.getRoomId(),
                room.getTotalSeats(),
                date,
                newTimeSlot,
                reservation.getSeatNumber(),
                reservation.getId());
    }

    /** 延长当前时段（08–12 → 08–18 → 08–22）。 */
    @Transactional
    public ExtendResponse extend(Long id, String language) {
        Reservation reservation = getOwnedReservation(id);
        if (!"ongoing".equals(reservation.getStatus())) {
            throw new BusinessException("EXTEND_FAILED");
        }
        TimeSlotUtils.ExtendResult result = TimeSlotUtils.extendTimeSlot(reservation.getTimeSlot());
        if (result == null) {
            throw new BusinessException("EXTEND_FAILED");
        }
        if (!isExtendSlotAvailable(reservation, result.newTimeSlot(), true)) {
            throw new BusinessException("SEAT_ALREADY_BOOKED");
        }
        assertUserSlotAvailable(
                reservation.getUserId(), reservation.getReservationDate(), result.newTimeSlot(), reservation.getId());
        reservation.setTimeSlot(result.newTimeSlot());
        reservation.setExtendNote(TimeSlotUtils.buildExtendNote(
                language != null ? language : "zh-CN", result));
        if (reservation.getCheckInTime() != null) {
            reservation.setDuration(TimeUtils.formatUsageDuration(
                    reservation.getCheckInTime(), language != null ? language : "zh-CN"));
        }
        try {
            reservationRepository.save(reservation);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("SEAT_ALREADY_BOOKED");
        }
        notificationService.onOrderExtended(reservation);
        return new ExtendResponse(
                toDto(reservation),
                result.newTimeSlot(),
                result.addedHours(),
                result.addedPeriods()
        );
    }

    /** 提前结束使用，将 ongoing 订单标记为 completed。 */
    @Transactional
    public OrderDto release(Long id, String language) {
        Reservation reservation = getOwnedReservation(id);
        if (!"ongoing".equals(reservation.getStatus())) {
            throw new BusinessException("RELEASE_NOT_ALLOWED");
        }
        if (reservation.getCheckInTime() != null) {
            reservation.setDuration(TimeUtils.formatUsageDuration(
                    reservation.getCheckInTime(), language != null ? language : "zh-CN"));
        } else {
            reservation.setDuration(TimeUtils.initialDuration(language != null ? language : "zh-CN"));
        }
        reservation.setStatus("completed");
        reservationRepository.save(reservation);
        notificationService.onOrderReleased(reservation);
        return toDto(reservation);
    }

    /** 校验订单存在且属于当前登录用户。 */
    private Reservation getOwnedReservation(Long id) {
        Long userId = AuthUtils.currentUserId();
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        if (!reservation.getUserId().equals(userId)) {
            throw new BusinessException("无权操作此订单");
        }
        return reservation;
    }

    /** 预约实体转 OrderDto，填充自习室名称与位置展示字段。 */
    private OrderDto toDto(Reservation r) {
        StudyRoom room = studyRoomRepository.findById(r.getRoomId()).orElse(null);
        String roomName = room != null && room.getName() != null && !room.getName().isBlank()
                ? room.getName()
                : RoomCatalog.roomName(r.getRoomId());
        String roomLocation = room != null && room.getLocation() != null
                ? room.getLocation() + " · " + room.getBuilding() + " · " + room.getFloor()
                : null;
        return OrderDto.builder()
                .id(r.getId())
                .roomId(r.getRoomId())
                .roomName(roomName)
                .roomLocation(roomLocation)
                .seatNumber(r.getSeatNumber())
                .date(TimeUtils.formatDate(r.getReservationDate()))
                .timeSlot(r.getTimeSlot())
                .status(r.getStatus())
                .checkInTime(r.getCheckInTime())
                .duration(r.getDuration())
                .checkInDeadline(r.getCheckInDeadline())
                .extendNote(r.getExtendNote())
                .canExtend("ongoing".equals(r.getStatus()) ? computeCanExtend(r) : null)
                .build();
    }
}
