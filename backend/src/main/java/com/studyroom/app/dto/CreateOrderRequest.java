package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 创建预约请求体。 */
@Getter
@Setter
public class CreateOrderRequest {
    @NotNull
    private Long roomId;
    @NotNull
    private Integer seatNumber;
    @NotBlank
    private String date;
    @NotBlank
    private String timeSlot;
}
