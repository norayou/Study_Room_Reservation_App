package com.studyroom.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 管理后台群发/单发站内消息请求体。 */
@Getter
@Setter
public class PublishMessageRequest {
    /** null 或 0 表示发送给全部用户 */
    private Long userId;
    @NotBlank
    private String type;
    @NotBlank
    private String title;
    @NotBlank
    private String content;
}
