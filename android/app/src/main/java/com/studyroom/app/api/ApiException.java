package com.studyroom.app.api;

/** HTTP 非 2xx 时抛出；message 通常来自服务端 JSON，可直接 Toast 展示。 */
public class ApiException extends Exception {
    private final int httpCode;

    /** @param message 服务端错误或网络层说明，可直接展示给用户。 */
    public ApiException(String message) {
        this(message, 0);
    }

    public ApiException(String message, int httpCode) {
        super(message);
        this.httpCode = httpCode;
    }

    public int getHttpCode() {
        return httpCode;
    }

    /** 携带 Token 的请求返回 401，表示会话失效。 */
    public boolean isUnauthorized() {
        return httpCode == 401;
    }
}
