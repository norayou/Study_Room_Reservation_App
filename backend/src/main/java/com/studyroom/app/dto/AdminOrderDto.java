package com.studyroom.app.dto;



import lombok.AllArgsConstructor;

import lombok.Getter;



/** 管理后台订单列表项（含用户账号）。 */
@Getter

@AllArgsConstructor

public class AdminOrderDto {

    private Long id;

    private Long userId;

    private String userAccount;

    private Long roomId;

    private String roomName;

    private Integer seatNumber;

    private String date;

    private String timeSlot;

    private String status;

    private String checkInTime;

    private String checkInDeadline;

    private String duration;

    private String extendNote;

    private String createdAt;

}

