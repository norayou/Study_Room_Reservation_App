package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 信用分加分明细（供客户端账单展示）。 */
@Getter
@AllArgsConstructor
public class CreditBonusDto {
    /** consecutive / clean_streak */
    private String type;
    private int points;
    private String date;
    private String time;
}
