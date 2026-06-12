package com.studyroom.app.controller;

import com.studyroom.app.dto.*;
import com.studyroom.app.security.AuthUtils;
import com.studyroom.app.service.AdminService;
import com.studyroom.app.service.AppContentService;
import com.studyroom.app.service.ViolationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 管理后台 REST API（需 ADMIN 角色）。 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final ViolationService violationService;
    private final AppContentService appContentService;

    public AdminController(
            AdminService adminService,
            ViolationService violationService,
            AppContentService appContentService
    ) {
        this.adminService = adminService;
        this.violationService = violationService;
        this.appContentService = appContentService;
    }

    /** 管理端仪表盘统计数据。 */
    @GetMapping("/stats")
    public AdminStatsDto stats() {
        return adminService.getStats();
    }

    /** 各自习室利用率统计。 */
    @GetMapping("/stats/utilization")
    public Map<String, List<RoomUtilizationDto>> utilization() {
        return Map.of("items", adminService.getRoomUtilization());
    }

    /** 用户列表，支持关键字搜索。 */
    @GetMapping("/users")
    public Map<String, List<AdminUserDto>> users(@RequestParam(required = false) String q) {
        return Map.of("items", adminService.listUsers(q));
    }

    /** 单个用户详情。 */
    @GetMapping("/users/{id}")
    public AdminUserDto getUser(@PathVariable Long id) {
        return adminService.getUser(id);
    }

    /** 创建普通用户或管理员账号。 */
    @PostMapping("/users")
    public AdminUserDto createUser(@Valid @RequestBody CreateUserRequest request) {
        return adminService.createUser(request);
    }

    /** 更新用户昵称、角色或密码。 */
    @PutMapping("/users/{id}")
    public AdminUserDto updateUser(@PathVariable Long id, @RequestBody UpdateUserRequest request) {
        return adminService.updateUser(id, request);
    }

    /** 删除用户及其关联数据（禁止删唯一管理员与当前登录账号）。 */
    @DeleteMapping("/users/{id}")
    public Map<String, String> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id, AuthUtils.currentUserId());
        return Map.of("message", "用户已删除");
    }

    /** 订单列表，可按状态与自习室筛选。 */
    @GetMapping("/orders")
    public Map<String, List<AdminOrderDto>> orders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roomId
    ) {
        return Map.of("items", adminService.listOrders(status, roomId));
    }

    /** 管理员取消指定订单。 */
    @PostMapping("/orders/{id}/cancel")
    public OrderDto cancelOrder(@PathVariable Long id) {
        return adminService.cancelOrder(id);
    }

    /** 批量取消订单，跳过无法取消的项。 */
    @PostMapping("/orders/batch-cancel")
    public Map<String, Object> batchCancelOrders(@RequestBody Map<String, List<Long>> body) {
        int count = adminService.batchCancelOrders(body.get("orderIds"));
        return Map.of("message", "已取消 " + count + " 个订单", "count", count);
    }

    /** 自习室列表（管理端）。 */
    @GetMapping("/rooms")
    public Map<String, List<StudyRoomDto>> rooms() {
        return Map.of("items", adminService.listRooms());
    }

    /** 新增自习室。 */
    @PostMapping("/rooms")
    public StudyRoomDto createRoom(@Valid @RequestBody CreateStudyRoomRequest request) {
        return adminService.createRoom(request);
    }

    /** 更新自习室信息与开放状态。 */
    @PutMapping("/rooms/{id}")
    public StudyRoomDto updateRoom(@PathVariable Long id, @RequestBody UpdateStudyRoomRequest request) {
        return adminService.updateRoom(id, request);
    }

    /** 删除自习室（无进行中预约时）。 */
    @DeleteMapping("/rooms/{id}")
    public Map<String, String> deleteRoom(@PathVariable Long id) {
        adminService.deleteRoom(id);
        return Map.of("message", "自习室已删除");
    }

    /** 全站消息列表（含用户账号）。 */
    @GetMapping("/messages")
    public Map<String, List<AdminMessageDto>> messages() {
        return Map.of("items", adminService.listMessages());
    }

    /** 向指定用户或全部普通用户群发站内消息。 */
    @PostMapping("/messages")
    public Map<String, Object> publishMessage(@Valid @RequestBody PublishMessageRequest request) {
        int count = adminService.publishMessage(request);
        return Map.of("message", "消息已发布", "recipientCount", count);
    }

    /** 删除单条站内消息。 */
    @DeleteMapping("/messages/{id}")
    public Map<String, String> deleteMessage(@PathVariable Long id) {
        adminService.deleteMessage(id);
        return Map.of("message", "消息已删除");
    }

    /** 全部违规记录。 */
    @GetMapping("/violations")
    public Map<String, List<AdminViolationDto>> violations() {
        return Map.of("items", adminService.listViolations());
    }

    /** 手动录入违规记录。 */
    @PostMapping("/violations")
    public AdminViolationDto createViolation(@Valid @RequestBody CreateViolationRequest request) {
        return violationService.create(request);
    }

    /** 更新违规记录。 */
    @PutMapping("/violations/{id}")
    public AdminViolationDto updateViolation(@PathVariable Long id, @RequestBody UpdateViolationRequest request) {
        return violationService.update(id, request);
    }

    /** 删除违规记录。 */
    @DeleteMapping("/violations/{id}")
    public Map<String, String> deleteViolation(@PathVariable Long id) {
        violationService.delete(id);
        return Map.of("message", "违规记录已删除");
    }

    /** 帮助/规则等静态内容管理列表。 */
    @GetMapping("/content")
    public Map<String, List<AdminContentDto>> content() {
        return Map.of("items", appContentService.listAll());
    }

    /** 新增帮助/规则等内容条目。 */
    @PostMapping("/content")
    public AdminContentDto createContent(@Valid @RequestBody CreateContentRequest request) {
        return appContentService.create(request);
    }

    /** 更新内容条目。 */
    @PutMapping("/content/{id}")
    public AdminContentDto updateContent(@PathVariable Long id, @RequestBody UpdateContentRequest request) {
        return appContentService.update(id, request);
    }

    /** 删除内容条目。 */
    @DeleteMapping("/content/{id}")
    public Map<String, String> deleteContent(@PathVariable Long id) {
        appContentService.delete(id);
        return Map.of("message", "内容已删除");
    }
}
