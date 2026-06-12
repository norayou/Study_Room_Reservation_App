package com.studyroom.app.util;

/** 自习室今日热度（占座率）计算。 */
public final class RoomHeatUtils {

    private RoomHeatUtils() {}

    /**
     * 今日热度 = 当日不重复占座数（pending + ongoing 按座位去重）÷ 总座位 × 100，上限 100。
     */
    public static int computeHeat(long occupiedSeats, int totalSeats) {
        if (totalSeats <= 0 || occupiedSeats <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(occupiedSeats * 100.0 / totalSeats));
    }
}
