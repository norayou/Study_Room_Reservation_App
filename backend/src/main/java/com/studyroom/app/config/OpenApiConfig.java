package com.studyroom.app.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** SpringDoc OpenAPI：自动生成 REST API 文档与 Swagger UI。 */
@Configuration
public class OpenApiConfig {

  private static final String BEARER_SCHEME = "Bearer Authentication";

  @Bean
  public OpenAPI studyRoomOpenAPI() {
    return new OpenAPI()
        .info(new Info()
            .title("自习室预约系统 API")
            .description("Android 客户端与管理员 REST 接口。列表类响应通常为 { \"items\": [...] }，单资源接口直接返回 DTO。")
            .version("1.0.0")
            .contact(new Contact().name("Study Room App")))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
        .components(new Components()
            .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                .name(BEARER_SCHEME)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("登录或注册后返回的 JWT，请求头：Authorization: Bearer <token>")));
  }
}
