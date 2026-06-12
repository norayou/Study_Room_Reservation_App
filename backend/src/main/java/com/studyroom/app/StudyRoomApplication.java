package com.studyroom.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 应用入口。
 * 启动后提供 REST API（/api/**）与管理后台（/admin/**）。
 */
@SpringBootApplication
public class StudyRoomApplication {

    /** 启动 Spring Boot 应用。 */
    public static void main(String[] args) {
        SpringApplication.run(StudyRoomApplication.class, args);
    }
}
