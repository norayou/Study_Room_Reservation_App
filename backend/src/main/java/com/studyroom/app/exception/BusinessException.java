package com.studyroom.app.exception;

/** 业务层可预期错误，由 {@link GlobalExceptionHandler} 转为 400 响应。 */
public class BusinessException extends RuntimeException {
    /** @param message 返回给客户端的中文错误说明。 */
    public BusinessException(String message) {
        super(message);
    }
}
