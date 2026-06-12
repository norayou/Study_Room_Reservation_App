package com.studyroom.app.admin;

import com.studyroom.app.util.RoomCatalog;

/** 管理后台 Thymeleaf 模板用的中文标签与 CSS badge 类名。 */
public final class AdminLabels {

    private AdminLabels() {
    }

    public static String roomName(Long roomId) {
        return RoomCatalog.roomName(roomId);
    }

    public static String orderStatusLabel(String status) {
        return switch (status) {
            case "pending" -> "待签到";
            case "ongoing" -> "进行中";
            case "completed" -> "已完成";
            case "cancelled" -> "已取消";
            default -> status;
        };
    }

    public static String orderStatusClass(String status) {
        return switch (status) {
            case "pending" -> "badge-amber";
            case "ongoing" -> "badge-blue";
            case "completed" -> "badge-green";
            case "cancelled" -> "badge-gray";
            default -> "badge-gray";
        };
    }

    public static String violationStatusLabel(String status) {
        return switch (status) {
            case "pending" -> "待处理";
            case "resolved" -> "已处理";
            default -> status;
        };
    }

    public static String violationStatusClass(String status) {
        return switch (status) {
            case "pending" -> "badge-orange";
            case "resolved" -> "badge-green";
            default -> "badge-gray";
        };
    }

    public static String roleLabel(String role) {
        return "ADMIN".equals(role) ? "管理员" : "普通用户";
    }

    public static String roleClass(String role) {
        return "ADMIN".equals(role) ? "badge-orange" : "badge-gray";
    }

    public static String messageTypeLabel(String type) {
        return switch (type) {
            case "info" -> "系统公告";
            case "warning" -> "提醒";
            case "success" -> "成功通知";
            default -> type;
        };
    }

    public static String messageTypeClass(String type) {
        return switch (type) {
            case "info" -> "badge-blue";
            case "warning" -> "badge-amber";
            case "success" -> "badge-green";
            default -> "badge-gray";
        };
    }
}
