package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 自习室当日利用率统计（管理后台图表用）。 */
@Getter
@AllArgsConstructor
public class RoomUtilizationDto {
    private Long roomId;
    private String roomName;
    private int totalSeats;
    private long todayOrders;
    private long ongoingOrders;
    private int utilizationPercent;
    private boolean isHot;
}
