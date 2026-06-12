package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 管理后台仪表盘统计数据。 */
@Getter
@AllArgsConstructor
public class AdminStatsDto {
    private long userCount;
    private long roomCount;
    private long orderCount;
    private long todayOrderCount;
    private long pendingOrderCount;
    private long ongoingOrderCount;
    private long violationCount;
}
