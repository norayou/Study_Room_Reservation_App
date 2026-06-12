package com.studyroom.app.dto;

import lombok.Builder;
import lombok.Getter;

/** 预约订单 API 响应。 */
@Getter
@Builder
public class OrderDto {
    private Long id;
    private Long roomId;
    private String roomName;
    private String roomLocation;
    private Integer seatNumber;
    private String date;
    private String timeSlot;
    private String status;
    private String checkInTime;
    private String duration;
    private String checkInDeadline;
    private String extendNote;
    /** 仅 ongoing 订单返回：当前是否可延长时段。 */
    private Boolean canExtend;
}
