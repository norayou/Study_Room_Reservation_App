package com.studyroom.app.controller;

import com.studyroom.app.service.OrderMaintenanceService;
import com.studyroom.app.util.TimeUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/** 健康检查与维护接口（清理过期待签到订单）。 */
@RestController
public class HealthController {

    private final OrderMaintenanceService orderMaintenanceService;

    public HealthController(OrderMaintenanceService orderMaintenanceService) {
        this.orderMaintenanceService = orderMaintenanceService;
    }

    /** 返回服务状态与 serverTimeMs，供 Android {@link com.studyroom.app.StudyRoomApp} 校时。 */
    @GetMapping({"/", "/api/health"})
    public Map<String, Object> health() {
        ZonedDateTime now = ZonedDateTime.now(TimeUtils.ZONE);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "ok");
        body.put("timezone", TimeUtils.ZONE.getId());
        body.put("serverTimeMs", now.toInstant().toEpochMilli());
        body.put("date", now.format(DateTimeFormatter.ISO_LOCAL_DATE));
        body.put("time", now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        body.put("service", "study-room-backend");
        body.put("message", "后端运行正常。管理后台：/admin/login ，API：/api/rooms");
        body.put("adminWeb", "/admin/login");
        body.put("publicApi", "/api/rooms");
        body.put("authApi", "/api/auth/login");
        return body;
    }

    /** 清理过期/旧规则待签到订单（需登录，建议管理员调用；定时任务不经过此接口）。 */
    @PostMapping("/api/health/cleanup-stale-pending")
    public Map<String, Object> cleanupStalePending() {
        OrderMaintenanceService.CleanupResult result =
                orderMaintenanceService.cleanupStalePendingOrders();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "ok");
        body.put("totalPending", result.totalPending());
        body.put("cancelled", result.cancelled());
        body.put("fixed", result.fixed());
        body.put("cancelledOrders", result.cancelledOrders());
        body.put("fixedOrders", result.fixedOrders());
        return body;
    }
}
