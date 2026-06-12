package com.studyroom.app.config;

import com.studyroom.app.admin.AdminWebAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 注册管理后台登录拦截器，保护 /admin/** 路由。 */
@Configuration
public class AdminWebConfig implements WebMvcConfigurer {

    private final AdminWebAuthInterceptor adminWebAuthInterceptor;

    public AdminWebConfig(AdminWebAuthInterceptor adminWebAuthInterceptor) {
        this.adminWebAuthInterceptor = adminWebAuthInterceptor;
    }

    /** 除登录页与静态资源外，/admin 均需 Session 登录。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminWebAuthInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/login", "/admin/css/**");
    }
}
