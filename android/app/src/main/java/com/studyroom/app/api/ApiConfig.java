package com.studyroom.app.api;

/**
 * 后端 API 根地址。
 * <ul>
 *   <li>Android 模拟器：{@code 10.0.2.2} 表示宿主机本机</li>
 *   <li>真机调试：改为电脑局域网 IP，如 {@code http://192.168.1.100:8080/api}</li>
 * </ul>
 */
public final class ApiConfig {
    public static final String BASE_URL = "http://10.0.2.2:8080/api";

    private ApiConfig() {}
}
