package com.studyroom.app.dto;

import lombok.Builder;
import lombok.Getter;

/** 单个座位状态（available / occupied）及网格坐标。 */
@Getter
@Builder
public class SeatDto {
    private Integer id;
    private String status;
    private Integer row;
    private Integer col;
}
