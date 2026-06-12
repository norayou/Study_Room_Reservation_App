package com.studyroom.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** API 统一错误响应体。 */
@Getter
@AllArgsConstructor
public class ApiError {
    private String message;
}
