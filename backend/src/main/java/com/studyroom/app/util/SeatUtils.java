package com.studyroom.app.util;

import com.studyroom.app.dto.SeatDto;
import com.studyroom.app.entity.Reservation;

import java.util.*;

/** 座位网格布局与占用计算，列数规则与 Android 端保持一致。 */
public final class SeatUtils {

    public static final String DEFAULT_TIME_SLOT = "08:00-12:00";

    private SeatUtils() {}

    /**
     * 与 Android {@code SeatSelectionActivity.computeSeatCols} 保持一致，
     * 否则 App 端 GridLayout 列数不足会在渲染座位时崩溃。
     */
    public static int computeSeatCols(int capacity) {
        if (capacity <= 0) {
            return 1;
        }
        if (capacity <= 30) {
            return 6;
        }
        if (capacity <= 50) {
            return 8;
        }
        return 10;
    }

    /** 生成指定日期时段下的座位网格（含 pending/ongoing 占用）。 */
    public static List<SeatDto> getSeatsForSlot(
            List<Reservation> orders,
            long roomId,
            int capacity,
            String date,
            String timeSlot
    ) {
        Set<Integer> booked = getBookedSeatNumbers(orders, roomId, date, timeSlot);
        List<SeatDto> seats = new ArrayList<>();
        int seatCount = Math.max(1, capacity);
        int cols = computeSeatCols(seatCount);
        int id = 1;
        for (int row = 0; id <= seatCount; row++) {
            for (int col = 0; col < cols && id <= seatCount; col++) {
                String status = resolveSeatStatus(booked.contains(id));
                seats.add(SeatDto.builder()
                        .id(id)
                        .status(status)
                        .row(row)
                        .col(col)
                        .build());
                id++;
            }
        }
        return seats;
    }

    /** 统计 available 状态座位数。 */
    public static int countAvailableSeats(List<SeatDto> seats) {
        return (int) seats.stream().filter(s -> "available".equals(s.getStatus())).count();
    }

    /** 指定座位在该日期时段是否仍可预约。 */
    public static boolean isSeatBookable(
            List<Reservation> orders,
            long roomId,
            int capacity,
            String date,
            String timeSlot,
            int seatNumber
    ) {
        return getSeatsForSlot(orders, roomId, capacity, date, timeSlot).stream()
                .filter(s -> s.getId().equals(seatNumber))
                .findFirst()
                .map(s -> "available".equals(s.getStatus()))
                .orElse(false);
    }

    /** 续时等场景：排除当前订单后判断座位在新时段是否可用。 */
    public static boolean isSeatBookableExcluding(
            List<Reservation> orders,
            long roomId,
            int capacity,
            String date,
            String timeSlot,
            int seatNumber,
            long excludeReservationId
    ) {
        List<Reservation> others = orders.stream()
                .filter(o -> o.getId() == null || o.getId() != excludeReservationId)
                .toList();
        return isSeatBookable(others, roomId, capacity, date, timeSlot, seatNumber);
    }

    /** 根据是否被订单占用返回 occupied 或 available。 */
    private static String resolveSeatStatus(boolean isBooked) {
        return isBooked ? "occupied" : "available";
    }

    /** 收集与指定时段重叠的 pending/ongoing 订单占用的座位号。 */
    private static Set<Integer> getBookedSeatNumbers(
            List<Reservation> orders,
            long roomId,
            String date,
            String timeSlot
    ) {
        Set<Integer> booked = new HashSet<>();
        for (Reservation order : orders) {
            if (order.getRoomId().equals(roomId)
                    && TimeUtils.formatDate(order.getReservationDate()).equals(date)
                    && isOrderBlockingSeat(order.getStatus())
                    && TimeSlotUtils.timeSlotsOverlap(order.getTimeSlot(), timeSlot)) {
                booked.add(order.getSeatNumber());
            }
        }
        return booked;
    }

    /** pending 与 ongoing 订单均占用座位。 */
    private static boolean isOrderBlockingSeat(String status) {
        return "pending".equals(status) || "ongoing".equals(status);
    }

    /** 统计当日活跃预约中不重复座位数（同座多场计 1）。 */
    public static int countDistinctOccupiedSeats(List<Reservation> activeOrders) {
        if (activeOrders == null || activeOrders.isEmpty()) {
            return 0;
        }
        return (int) activeOrders.stream()
                .map(Reservation::getSeatNumber)
                .distinct()
                .count();
    }
}
