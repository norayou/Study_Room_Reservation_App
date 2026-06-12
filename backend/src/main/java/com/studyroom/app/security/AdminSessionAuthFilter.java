package com.studyroom.app.security;

import com.studyroom.app.admin.AdminWebSession;
import com.studyroom.app.entity.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 将 Web 管理端 HttpSession 登录态桥接到 Spring Security（ROLE_ADMIN）。
 * REST API 仍由 {@link JwtAuthFilter} 处理，本过滤器仅作用于 /admin/**（除登录与静态资源）。
 */
@Component
public class AdminSessionAuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (isAdminProtectedPath(request)) {
            HttpSession session = request.getSession(false);
            if (AdminWebSession.isLoggedIn(session)) {
                Long userId = (Long) session.getAttribute(AdminWebSession.ADMIN_USER_ID);
                List<SimpleGrantedAuthority> authorities = List.of(
                        new SimpleGrantedAuthority("ROLE_" + UserRole.ADMIN.name())
                );
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userId, null, authorities);
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }

    private static boolean isAdminProtectedPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;
        if (!path.startsWith("/admin")) {
            return false;
        }
        return !path.equals("/admin/login")
                && !path.startsWith("/admin/css/");
    }
}
