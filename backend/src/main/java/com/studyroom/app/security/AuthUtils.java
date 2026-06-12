package com.studyroom.app.security;

import org.springframework.security.core.context.SecurityContextHolder;

/** 从 Spring Security 上下文读取当前登录用户 ID。 */
public final class AuthUtils {

    private AuthUtils() {}

    /** 从 SecurityContext 读取当前登录用户 ID，未登录抛异常。 */
    public static Long currentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof Long userId) {
            return userId;
        }
        throw new IllegalStateException("未登录");
    }
}
