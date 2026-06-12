package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 续时操作响应，包含更新后的订单与新时段信息。 */
@Getter
@AllArgsConstructor
public class ExtendResponse {
    private OrderDto order;
    private String newTimeSlot;
    private Integer addedHours;
    private Integer addedPeriods;
}
