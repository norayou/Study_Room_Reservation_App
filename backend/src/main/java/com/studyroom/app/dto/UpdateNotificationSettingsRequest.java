package com.studyroom.app.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 同步 App 通知开关到服务端。 */
@Getter
@Setter
public class UpdateNotificationSettingsRequest {
    @NotNull
    private Boolean notifications;
    @NotNull
    private Boolean reminder15Min;
    @NotNull
    private Boolean reminderStart;
}
