package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 用户通知偏好（与 Android 设置页一致）。 */
@Getter
@AllArgsConstructor
public class NotificationSettingsDto {
    private boolean notifications;
    private boolean reminder15Min;
    private boolean reminderStart;
}
