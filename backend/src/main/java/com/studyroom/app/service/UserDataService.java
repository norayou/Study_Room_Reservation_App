package com.studyroom.app.service;

import com.studyroom.app.dto.MessageDto;
import com.studyroom.app.dto.ViolationDto;
import com.studyroom.app.entity.FavoriteRoom;
import com.studyroom.app.entity.Message;
import com.studyroom.app.entity.User;
import com.studyroom.app.entity.Violation;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.FavoriteRoomRepository;
import com.studyroom.app.repository.MessageRepository;
import com.studyroom.app.repository.StudyRoomRepository;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.repository.ViolationRepository;
import com.studyroom.app.security.AuthUtils;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

/** 用户消息、违规记录、收藏自习室等业务。 */
@Service
public class UserDataService {

    private static final DateTimeFormatter VIOLATION_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    /** 旧版演示消息使用的相对时间文案（真实业务通知统一为「刚刚」）。 */
    private static final Set<String> LEGACY_DEMO_MESSAGE_TIME_LABELS = Set.of(
            "2分钟前", "10分钟前", "1小时前", "昨天"
    );

    private final MessageRepository messageRepository;
    private final ViolationRepository violationRepository;
    private final FavoriteRoomRepository favoriteRoomRepository;
    private final StudyRoomRepository studyRoomRepository;
    private final UserRepository userRepository;

    public UserDataService(
            MessageRepository messageRepository,
            ViolationRepository violationRepository,
            FavoriteRoomRepository favoriteRoomRepository,
            StudyRoomRepository studyRoomRepository,
            UserRepository userRepository
    ) {
        this.messageRepository = messageRepository;
        this.violationRepository = violationRepository;
        this.favoriteRoomRepository = favoriteRoomRepository;
        this.studyRoomRepository = studyRoomRepository;
        this.userRepository = userRepository;
    }

    /** 当前用户的站内消息列表（按 id 倒序）。 */
    public List<MessageDto> listMessages() {
        Long userId = AuthUtils.currentUserId();
        return messageRepository.findByUserIdOrderByIdDesc(userId).stream()
                .map(this::toMessageDto)
                .toList();
    }

    /** 未读消息数量。 */
    public long countUnreadMessages() {
        return messageRepository.countByUserIdAndIsReadFalse(AuthUtils.currentUserId());
    }

    /** 将单条消息标记为已读。 */
    @Transactional
    public MessageDto markMessageRead(Long messageId) {
        return setMessageReadState(messageId, true);
    }

    /** 将单条消息标记为未读。 */
    @Transactional
    public MessageDto markMessageUnread(Long messageId) {
        return setMessageReadState(messageId, false);
    }

    private MessageDto setMessageReadState(Long messageId, boolean read) {
        Long userId = AuthUtils.currentUserId();
        Message message = messageRepository.findByIdAndUserId(messageId, userId)
                .orElseThrow(() -> new BusinessException("消息不存在"));
        message.setIsRead(read);
        messageRepository.save(message);
        return toMessageDto(message);
    }

    /** 将全部未读消息标记为已读，返回本次更新条数。 */
    @Transactional
    public int markAllMessagesRead() {
        Long userId = AuthUtils.currentUserId();
        List<Message> unread = messageRepository.findByUserIdOrderByIdDesc(userId).stream()
                .filter(m -> !Boolean.TRUE.equals(m.getIsRead()))
                .toList();
        for (Message message : unread) {
            message.setIsRead(true);
            messageRepository.save(message);
        }
        return unread.size();
    }

    /** 当前用户有效违规条数（与 listViolations 过滤规则一致）。 */
    public int countCurrentUserViolations() {
        return listViolations().size();
    }

    /** 违规记录列表（过滤注册前的演示数据）。 */
    public List<ViolationDto> listViolations() {
        Long userId = AuthUtils.currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        LocalDateTime registeredAt = user.getCreatedAt().atZone(TimeUtils.ZONE).toLocalDateTime();
        return violationRepository.findByUserIdOrderByViolationDateDesc(userId).stream()
                .filter(v -> !isViolationBeforeRegistration(v, registeredAt))
                .map(this::toViolationDto)
                .toList();
    }

    /** 不展示注册账号之前产生的违规（含历史演示种子数据）。 */
    private static boolean isViolationBeforeRegistration(Violation violation, LocalDateTime registeredAt) {
        LocalDate date = violation.getViolationDate();
        if (date == null) {
            return true;
        }
        LocalTime time = parseViolationTime(violation.getViolationTime());
        LocalDateTime violationAt = LocalDateTime.of(date, time);
        return violationAt.isBefore(registeredAt);
    }

    /** 解析违规记录中的 HH:mm 时间，失败时返回 00:00。 */
    private static LocalTime parseViolationTime(String time) {
        if (time == null || time.isBlank()) {
            return LocalTime.MIDNIGHT;
        }
        try {
            return LocalTime.parse(time.trim(), VIOLATION_TIME_FMT);
        } catch (DateTimeParseException ignored) {
            return LocalTime.MIDNIGHT;
        }
    }

    /** 当前用户收藏的自习室 id 列表。 */
    public List<Long> listFavoriteIds() {
        Long userId = AuthUtils.currentUserId();
        return favoriteRoomRepository.findByUserId(userId).stream()
                .map(FavoriteRoom::getRoomId)
                .toList();
    }

    /** 切换收藏状态，返回最新收藏 id 列表。 */
    @Transactional
    public List<Long> toggleFavorite(Long roomId) {
        Long userId = AuthUtils.currentUserId();
        if (!studyRoomRepository.existsById(roomId)) {
            throw new BusinessException("自习室不存在");
        }
        if (favoriteRoomRepository.existsByUserIdAndRoomId(userId, roomId)) {
            favoriteRoomRepository.deleteByUserIdAndRoomId(userId, roomId);
        } else {
            FavoriteRoom favorite = new FavoriteRoom();
            favorite.setUserId(userId);
            favorite.setRoomId(roomId);
            favoriteRoomRepository.save(favorite);
        }
        return listFavoriteIds();
    }

    /** 清空当前用户全部收藏。 */
    @Transactional
    public void clearFavorites() {
        favoriteRoomRepository.deleteByUserId(AuthUtils.currentUserId());
    }

    /**
     * 登录/注册时清理历史演示数据，不再向新用户注入假消息或假违规。
     */
    @Transactional
    public void cleanupLegacyDemoData(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        LocalDateTime registeredAt = user.getCreatedAt().atZone(TimeUtils.ZONE).toLocalDateTime();

        List<Violation> violations = violationRepository.findByUserIdOrderByViolationDateDesc(userId);
        for (Violation violation : violations) {
            if (isViolationBeforeRegistration(violation, registeredAt)) {
                violationRepository.delete(violation);
            }
        }

        List<Message> messages = messageRepository.findByUserIdOrderByIdDesc(userId);
        for (Message message : messages) {
            if (isLegacyDemoMessage(message)) {
                messageRepository.delete(message);
            }
        }
    }

    /** 判断是否为旧版种子数据中的演示消息（相对时间标签）。 */
    private static boolean isLegacyDemoMessage(Message message) {
        if (message.getTimeLabel() == null) {
            return false;
        }
        return LEGACY_DEMO_MESSAGE_TIME_LABELS.contains(message.getTimeLabel().trim());
    }

    /** Message 实体转 API DTO。 */
    private MessageDto toMessageDto(Message m) {
        return MessageDto.builder()
                .id(m.getId())
                .type(m.getType())
                .title(m.getTitle())
                .content(m.getContent())
                .time(m.getTimeLabel())
                .isRead(m.getIsRead())
                .eventKey(m.getEventKey())
                .payload(m.getPayload())
                .build();
    }

    /** Violation 实体转 API DTO。 */
    private ViolationDto toViolationDto(Violation v) {
        return ViolationDto.builder()
                .id(v.getId())
                .type(v.getType())
                .description(v.getDescription())
                .date(TimeUtils.formatDate(v.getViolationDate()))
                .time(v.getViolationTime())
                .penalty(v.getPenalty())
                .status(v.getStatus())
                .typeKey(v.getTypeKey())
                .payload(v.getPayload())
                .build();
    }
}
