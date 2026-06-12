package com.studyroom.app.controller;

import com.studyroom.app.dto.ChangePasswordRequest;
import com.studyroom.app.dto.MessageDto;
import com.studyroom.app.dto.NotificationSettingsDto;
import com.studyroom.app.dto.UpdateNotificationSettingsRequest;
import com.studyroom.app.dto.UserProfileDto;
import com.studyroom.app.dto.ViolationDto;
import jakarta.validation.Valid;
import com.studyroom.app.service.UserDataService;
import com.studyroom.app.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 用户资料、消息、违规、收藏等个人数据 API。 */
@RestController
@RequestMapping("/api")
public class UserDataController {

    private final UserDataService userDataService;
    private final UserService userService;

    public UserDataController(UserDataService userDataService, UserService userService) {
        this.userDataService = userDataService;
        this.userService = userService;
    }

    /** 当前登录用户资料。 */
    @GetMapping("/users/me")
    public UserProfileDto currentUser() {
        return userService.getCurrentProfile();
    }

    /** 修改登录密码，需校验原密码。 */
    @PostMapping("/users/me/password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request.getOldPassword(), request.getNewPassword());
        return Map.of("message", "密码修改成功");
    }

    /** 读取通知偏好。 */
    @GetMapping("/users/me/notification-settings")
    public NotificationSettingsDto getNotificationSettings() {
        return userService.getNotificationSettings();
    }

    /** 同步 App 通知开关。 */
    @PutMapping("/users/me/notification-settings")
    public NotificationSettingsDto updateNotificationSettings(
            @Valid @RequestBody UpdateNotificationSettingsRequest request) {
        return userService.updateNotificationSettings(request);
    }

    /** 站内消息列表（按时间倒序）。 */
    @GetMapping("/messages")
    public Map<String, List<MessageDto>> listMessages() {
        return Map.of("items", userDataService.listMessages());
    }

    /** 未读消息数量。 */
    @GetMapping("/messages/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", userDataService.countUnreadMessages());
    }

    /** 单条消息标记已读。 */
    @PostMapping("/messages/{id}/read")
    public MessageDto markMessageRead(@PathVariable Long id) {
        return userDataService.markMessageRead(id);
    }

    /** 单条消息标记未读。 */
    @PostMapping("/messages/{id}/unread")
    public MessageDto markMessageUnread(@PathVariable Long id) {
        return userDataService.markMessageUnread(id);
    }

    /** 全部消息标记已读。 */
    @PostMapping("/messages/read-all")
    public Map<String, Object> markAllMessagesRead() {
        int count = userDataService.markAllMessagesRead();
        return Map.of("message", "已全部标记为已读", "count", count);
    }

    /** 当前用户违规记录列表。 */
    @GetMapping("/violations")
    public Map<String, List<ViolationDto>> listViolations() {
        return Map.of("items", userDataService.listViolations());
    }

    /** 收藏自习室 id 列表。 */
    @GetMapping("/favorites")
    public Map<String, List<Long>> listFavorites() {
        return Map.of("items", userDataService.listFavoriteIds());
    }

    /** 切换指定自习室收藏状态，返回最新收藏 id 列表。 */
    @PostMapping("/favorites/{roomId}")
    public Map<String, List<Long>> toggleFavorite(@PathVariable Long roomId) {
        return Map.of("items", userDataService.toggleFavorite(roomId));
    }

    /** 清空全部收藏。 */
    @DeleteMapping("/favorites")
    public void clearFavorites() {
        userDataService.clearFavorites();
    }
}
