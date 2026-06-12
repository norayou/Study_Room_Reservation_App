package com.studyroom.app.util;

import com.studyroom.app.data.Order;
import com.studyroom.app.data.Seat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 座位可用性计算：结合本地基础布局与已有订单，判断某时段各座位状态。
 * 服务端返回真实占用数据时以 API 为准，本类主要用于离线/兜底逻辑。
 */
public final class SeatAvailability {
    public static final int MAX_SEAT_COLS = 10;
    public static final String[] DEFAULT_TIME_SLOTS = {
            "08:00-12:00", "14:00-18:00", "18:00-22:00"
    };

    private SeatAvailability() {
    }

    /** 根据容量计算网格列数（不超过 {@link #MAX_SEAT_COLS}）。 */
    public static int computeSeatCols(int capacity) {
        if (capacity <= 0) {
            return 1;
        }
        return capacity <= MAX_SEAT_COLS ? capacity : MAX_SEAT_COLS;
    }

    /** 根据 roomId 生成确定性伪随机的基础座位图（available/occupied/unavailable）。 */
    public static List<Seat> generateBaseSeats(int roomId, int capacity) {
        int seatCount = Math.max(1, capacity);
        int cols = computeSeatCols(seatCount);
        List<Seat> seats = new ArrayList<>();
        Random random = new Random(roomId * 9973L);
        int id = 1;
        for (int row = 0; id <= seatCount; row++) {
            for (int col = 0; col < cols && id <= seatCount; col++) {
                double value = random.nextDouble();
                String status;
                if (value < 0.6) {
                    status = "available";
                } else if (value < 0.85) {
                    status = "occupied";
                } else {
                    status = "unavailable";
                }
                seats.add(new Seat(id++, status, row, col));
            }
        }
        return seats;
    }

    /** pending 与 ongoing 订单均占用座位。 */
    public static boolean isOrderBlocking(Order order) {
        return "pending".equals(order.status) || "ongoing".equals(order.status);
    }

    /** 统计指定日期/时段内已被 pending 或 ongoing 订单占用的座位号。 */
    public static Set<Integer> getBookedSeatNumbers(
            List<Order> orders, int roomId, String date, String timeSlot) {
        Set<Integer> booked = new HashSet<>();
        for (Order order : orders) {
            if (order.roomId == roomId
                    && order.date.equals(date)
                    && isOrderBlocking(order)
                    && TimeSlotUtils.timeSlotsOverlap(order.timeSlot, timeSlot)) {
                booked.add(order.seatNumber);
            }
        }
        return booked;
    }

    /** 合并基础布局状态与订单占用，得到最终展示状态。 */
    public static String resolveSeatStatus(String baseStatus, boolean isBooked) {
        if ("unavailable".equals(baseStatus)) {
            return "unavailable";
        }
        if (isBooked || "occupied".equals(baseStatus)) {
            return "occupied";
        }
        return "available";
    }

    /** 生成某自习室在指定日期/时段下的完整座位列表（含占用叠加）。 */
    public static List<Seat> getSeatsForSlot(
            List<Order> orders, int roomId, int capacity, String date, String timeSlot) {
        Set<Integer> booked = getBookedSeatNumbers(orders, roomId, date, timeSlot);
        List<Seat> seats = new ArrayList<>();
        for (Seat base : generateBaseSeats(roomId, capacity)) {
            seats.add(new Seat(
                    base.id,
                    resolveSeatStatus(base.status, booked.contains(base.id)),
                    base.row,
                    base.col));
        }
        return seats;
    }

    /** 统计座位列表中 available 数量。 */
    public static int countAvailableSeats(List<Seat> seats) {
        int count = 0;
        for (Seat seat : seats) {
            if ("available".equals(seat.status)) {
                count++;
            }
        }
        return count;
    }

    /** 某时段剩余可预约座位数（本地订单缓存推算）。 */
    public static int getSlotAvailableCount(
            List<Order> orders, int roomId, int capacity, String date, String timeSlot) {
        return countAvailableSeats(getSeatsForSlot(orders, roomId, capacity, date, timeSlot));
    }

    /** 今日首个默认时段的剩余空位（用于列表页展示）。 */
    public static int getRoomAvailableForToday(List<Order> orders, int roomId, int capacity) {
        int available = getSlotAvailableCount(
                orders, roomId, capacity, AppClock.get().todayDateString(), DEFAULT_TIME_SLOTS[0]);
        return Math.min(available, capacity);
    }

    /** 判断指定座位在日期/时段下是否仍可预约。 */
    public static boolean isSeatBookable(
            List<Order> orders, int roomId, int capacity, String date, String timeSlot,
            int seatNumber) {
        for (Seat seat : getSeatsForSlot(orders, roomId, capacity, date, timeSlot)) {
            if (seat.id == seatNumber) {
                return "available".equals(seat.status);
            }
        }
        return false;
    }
}
