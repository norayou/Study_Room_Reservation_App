package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** 当前登录用户资料。 */
@Getter
@AllArgsConstructor
public class UserProfileDto {
    private Long id;
    private String account;
    private String displayName;
    private String role;
    /** 当前禁约周期内违规次数（0–3，禁约期结束后归零重新累计）。 */
    private int violationCount;
    /** 信用分 = min(100, 100 - 违规×5 + 连续完成加分 + 无违规周期加分)。 */
    private int creditScore;
    /** 违规扣分合计（违规数 × 5）。 */
    private int creditViolationPenalty;
    /** 连续完成 2 次预约加分合计。 */
    private int creditConsecutiveBonus;
    /** 禁约结束后每 30 天无违规加分合计。 */
    private int creditCleanStreakBonus;
    /** 加分明细（含日期，供账单展示）。 */
    private List<CreditBonusDto> creditBonuses;
    /** 本月有效预约次数（不含 cancelled）。 */
    private int monthlyBookings;
    /** 累计学习时长（分钟，completed 订单汇总）。 */
    private int totalStudyMinutes;
    /** 是否处于累计违规禁约期。 */
    private boolean bookingBanned;
    /** 禁约截止时间（yyyy-MM-dd HH:mm），未禁约时为 null。 */
    private String bookingBannedUntil;
    /** 是否接收签到类提醒（与 App 设置同步）。 */
    private boolean notifications;
    private boolean reminder15Min;
    private boolean reminderStart;
}
