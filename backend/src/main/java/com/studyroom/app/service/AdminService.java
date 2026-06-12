package com.studyroom.app.service;



import com.studyroom.app.dto.*;

import com.studyroom.app.entity.Message;

import com.studyroom.app.entity.Reservation;

import com.studyroom.app.entity.StudyRoom;

import com.studyroom.app.entity.User;

import com.studyroom.app.entity.UserRole;

import com.studyroom.app.entity.Violation;

import com.studyroom.app.exception.BusinessException;

import com.studyroom.app.repository.FavoriteRoomRepository;

import com.studyroom.app.repository.MessageRepository;

import com.studyroom.app.repository.ReservationRepository;

import com.studyroom.app.repository.StudyRoomRepository;

import com.studyroom.app.repository.UserRepository;

import com.studyroom.app.repository.ViolationRepository;

import com.studyroom.app.util.RoomCatalog;

import com.studyroom.app.util.SeatUtils;

import com.studyroom.app.util.TimeUtils;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import java.time.LocalDate;

import java.time.ZoneId;

import java.time.format.DateTimeFormatter;

import java.util.List;

import java.util.Map;

import java.util.stream.Collectors;



/** 管理后台业务：用户、自习室、订单、消息、统计等 CRUD。 */
@Service

public class AdminService {



    private static final List<String> ACTIVE_ORDER_STATUSES = List.of("pending", "ongoing");

    private static final List<String> MESSAGE_TYPES = List.of("info", "warning", "success");



    private static final DateTimeFormatter INSTANT_FMT =

            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

                    .withZone(ZoneId.of("Asia/Shanghai"));



    private final UserRepository userRepository;

    private final StudyRoomRepository studyRoomRepository;

    private final ReservationRepository reservationRepository;

    private final ViolationRepository violationRepository;

    private final MessageRepository messageRepository;

    private final FavoriteRoomRepository favoriteRoomRepository;

    private final StudyRoomService studyRoomService;

    private final PasswordEncoder passwordEncoder;

    private final NotificationService notificationService;

    private final ViolationService violationService;



    public AdminService(

            UserRepository userRepository,

            StudyRoomRepository studyRoomRepository,

            ReservationRepository reservationRepository,

            ViolationRepository violationRepository,

            MessageRepository messageRepository,

            FavoriteRoomRepository favoriteRoomRepository,

            StudyRoomService studyRoomService,

            PasswordEncoder passwordEncoder,

            NotificationService notificationService,

            ViolationService violationService

    ) {

        this.userRepository = userRepository;

        this.studyRoomRepository = studyRoomRepository;

        this.reservationRepository = reservationRepository;

        this.violationRepository = violationRepository;

        this.messageRepository = messageRepository;

        this.favoriteRoomRepository = favoriteRoomRepository;

        this.studyRoomService = studyRoomService;

        this.passwordEncoder = passwordEncoder;

        this.notificationService = notificationService;

        this.violationService = violationService;

    }



    /** 管理端仪表盘：用户/自习室/订单/违规等汇总统计。 */
    public AdminStatsDto getStats() {

        LocalDate today = TimeUtils.parseDate(TimeUtils.todayDateString());

        return new AdminStatsDto(

                userRepository.count(),

                studyRoomRepository.count(),

                reservationRepository.count(),

                reservationRepository.countByReservationDate(today),

                reservationRepository.countByStatus("pending"),

                reservationRepository.countByStatus("ongoing"),

                violationRepository.count()

        );

    }



    /** 用户列表（无搜索条件）。 */
    public List<AdminUserDto> listUsers() {
        return listUsers(null);
    }

    /** 按账号或昵称关键字过滤用户列表。 */
    public List<AdminUserDto> listUsers(String query) {

        String q = query == null ? "" : query.trim().toLowerCase();

        return userRepository.findAll().stream()

                .filter(u -> q.isEmpty()
                        || u.getAccount().toLowerCase().contains(q)
                        || (u.getDisplayName() != null && u.getDisplayName().toLowerCase().contains(q)))

                .map(this::toUserDto)

                .toList();

    }



    /** 按 id 查询用户详情。 */
    public AdminUserDto getUser(Long id) {

        User user = userRepository.findById(id)

                .orElseThrow(() -> new BusinessException("用户不存在"));

        return toUserDto(user);

    }



    /** 创建用户（BCrypt 密码、角色校验）。 */
    @Transactional

    public AdminUserDto createUser(CreateUserRequest request) {

        String account = request.getAccount().trim();

        validateAccount(account);

        if (userRepository.existsByAccount(account)) {

            throw new BusinessException("账号已存在");

        }

        User user = new User();

        user.setAccount(account);

        user.setDisplayName(request.getDisplayName().trim());

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        user.setRole(parseRole(request.getRole()));

        userRepository.save(user);

        return toUserDto(user);

    }



    /** 更新用户资料；禁止移除唯一管理员。 */
    @Transactional

    public AdminUserDto updateUser(Long id, UpdateUserRequest request) {

        User user = userRepository.findById(id)

                .orElseThrow(() -> new BusinessException("用户不存在"));

        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {

            user.setDisplayName(request.getDisplayName().trim());

        }

        if (request.getRole() != null && !request.getRole().isBlank()) {

            UserRole newRole = parseRole(request.getRole());

            if (user.getRole() == UserRole.ADMIN && newRole == UserRole.USER

                    && userRepository.countByRole(UserRole.ADMIN) <= 1) {

                throw new BusinessException("不能移除唯一的管理员账号");

            }

            user.setRole(newRole);

        }

        if (request.getPassword() != null && !request.getPassword().isBlank()) {

            if (request.getPassword().length() < 6) {

                throw new BusinessException("密码至少6位");

            }

            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        }

        userRepository.save(user);

        return toUserDto(user);

    }



    /** 级联删除用户收藏/消息/违规/订单，禁止删自己或唯一管理员。 */
    @Transactional

    public void deleteUser(Long id, Long operatorUserId) {

        User user = userRepository.findById(id)

                .orElseThrow(() -> new BusinessException("用户不存在"));

        if (operatorUserId != null && operatorUserId.equals(id)) {

            throw new BusinessException("不能删除当前登录的管理员账号");

        }

        if (user.getRole() == UserRole.ADMIN && userRepository.countByRole(UserRole.ADMIN) <= 1) {

            throw new BusinessException("不能删除唯一的管理员账号");

        }

        if (reservationRepository.existsByUserIdAndStatusIn(id, ACTIVE_ORDER_STATUSES)) {

            throw new BusinessException("该用户存在进行中的预约，无法删除");

        }

        favoriteRoomRepository.deleteByUserId(id);

        messageRepository.deleteByUserId(id);

        violationRepository.deleteByUserId(id);

        reservationRepository.deleteByUserId(id);

        userRepository.delete(user);

    }



    /** 全部订单列表。 */
    public List<AdminOrderDto> listOrders(String status) {
        return listOrders(status, null);
    }

    /** 按状态与自习室 id 筛选订单。 */
    public List<AdminOrderDto> listOrders(String status, Long roomId) {

        Map<Long, String> accounts = userRepository.findAll().stream()

                .collect(Collectors.toMap(User::getId, User::getAccount));

        Map<Long, String> roomNames = studyRoomRepository.findAll().stream()

                .collect(Collectors.toMap(StudyRoom::getId, this::resolveRoomName));

        List<Reservation> reservations = reservationRepository.findAllByOrderByCreatedAtDesc();

        return reservations.stream()

                .filter(r -> status == null || status.isBlank() || status.equals(r.getStatus()))

                .filter(r -> roomId == null || roomId.equals(r.getRoomId()))

                .map(r -> toOrderDto(r, accounts.getOrDefault(r.getUserId(), "—"), roomNames.get(r.getRoomId())))

                .toList();

    }



    /** 管理端自习室列表（含今日余座等）。 */
    public List<StudyRoomDto> listRooms() {

        return studyRoomService.listRooms(null, null);

    }



    @Transactional

    /** 新增自习室记录。 */
    public StudyRoomDto createRoom(CreateStudyRoomRequest request) {

        StudyRoom room = new StudyRoom();

        room.setName(request.getName().trim());

        room.setBuilding(request.getBuilding().trim());

        room.setFloor(request.getFloor().trim());

        room.setLocation(request.getLocation().trim());

        room.setDescription(trimOrNull(request.getDescription()));

        room.setCoverImageUrl(trimOrNull(request.getCoverImageUrl()));

        room.setTotalSeats(request.getTotalSeats());

        room.setHasSocket(request.getHasSocket() != null ? request.getHasSocket() : true);

        room.setIsSilent(request.getIsSilent() != null ? request.getIsSilent() : true);

        room.setIsOpen(request.getIsOpen() != null ? request.getIsOpen() : true);

        room.setTodayHeat(request.getTodayHeat() != null ? request.getTodayHeat() : 0);

        room.setOpenTime(request.getOpenTime() != null && !request.getOpenTime().isBlank()

                ? request.getOpenTime().trim() : "08:00 - 22:00");

        room.setIsHot(request.getIsHot() != null ? request.getIsHot() : false);

        studyRoomRepository.save(room);

        return studyRoomService.getRoom(room.getId(), null, null);

    }



    @Transactional

    /** 更新自习室元数据与开放状态。 */
    public StudyRoomDto updateRoom(Long id, UpdateStudyRoomRequest request) {

        StudyRoom room = studyRoomRepository.findById(id)

                .orElseThrow(() -> new BusinessException("自习室不存在"));

        applyRoomUpdates(room, request);

        studyRoomRepository.save(room);

        return studyRoomService.getRoom(id, null, null);

    }



    @Transactional

    /** 删除自习室及关联收藏/订单（无进行中预约时）。 */
    public void deleteRoom(Long id) {

        StudyRoom room = studyRoomRepository.findById(id)

                .orElseThrow(() -> new BusinessException("自习室不存在"));

        if (reservationRepository.existsByRoomIdAndStatusIn(id, ACTIVE_ORDER_STATUSES)) {

            throw new BusinessException("该自习室存在进行中的预约，无法删除");

        }

        favoriteRoomRepository.deleteByRoomId(id);

        reservationRepository.deleteByRoomId(id);

        studyRoomRepository.delete(room);

    }



    /** 管理员取消订单并通知用户。 */
    @Transactional

    public OrderDto cancelOrder(Long orderId) {

        Reservation reservation = reservationRepository.findById(orderId)

                .orElseThrow(() -> new BusinessException("订单不存在"));

        if ("cancelled".equals(reservation.getStatus()) || "completed".equals(reservation.getStatus())) {

            throw new BusinessException("该订单无法取消");

        }

        reservation.setStatus("cancelled");

        reservation.setCheckInDeadline(null);

        reservationRepository.save(reservation);

        notificationService.onOrderCancelled(reservation, "管理员已取消您的预约");

        StudyRoom room = studyRoomRepository.findById(reservation.getRoomId()).orElse(null);

        return OrderDto.builder()

                .id(reservation.getId())

                .roomId(reservation.getRoomId())

                .roomName(resolveRoomName(room, reservation.getRoomId()))

                .roomLocation(formatRoomLocation(room))

                .seatNumber(reservation.getSeatNumber())

                .date(reservation.getReservationDate().toString())

                .timeSlot(reservation.getTimeSlot())

                .status(reservation.getStatus())

                .checkInTime(reservation.getCheckInTime())

                .duration(reservation.getDuration())

                .checkInDeadline(reservation.getCheckInDeadline())

                .extendNote(reservation.getExtendNote())

                .build();

    }



    /** 批量取消，无法取消的订单跳过。 */
    @Transactional
    public int batchCancelOrders(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            throw new BusinessException("请选择要取消的订单");
        }
        int count = 0;
        for (Long orderId : orderIds) {
            try {
                cancelOrder(orderId);
                count++;
            } catch (BusinessException ignored) {
                // skip orders that cannot be cancelled
            }
        }
        return count;
    }

    /** 各自习室今日预约数、进行中占用与利用率。 */
    public List<RoomUtilizationDto> getRoomUtilization() {
        LocalDate today = TimeUtils.parseDate(TimeUtils.todayDateString());
        List<String> activeStatuses = List.of("pending", "ongoing");
        return studyRoomRepository.findAll().stream()
                .map(room -> {
                    long todayOrders = reservationRepository.countByRoomIdAndReservationDateAndStatusIn(
                            room.getId(), today, List.of("pending", "ongoing", "completed"));
                    List<Reservation> ongoingToday = reservationRepository
                            .findByRoomIdAndReservationDateAndStatusIn(
                                    room.getId(), today, List.of("ongoing"));
                    int ongoingSeats = SeatUtils.countDistinctOccupiedSeats(ongoingToday);
                    int util = room.getTotalSeats() > 0
                            ? (int) Math.min(100, ongoingSeats * 100 / room.getTotalSeats())
                            : 0;
                    return new RoomUtilizationDto(
                            room.getId(),
                            resolveRoomName(room),
                            room.getTotalSeats(),
                            todayOrders,
                            ongoingSeats,
                            util,
                            Boolean.TRUE.equals(room.getIsHot())
                    );
                })
                .toList();
    }



    /** 违规记录列表（委托 ViolationService）。 */
    public List<AdminViolationDto> listViolations() {

        return violationService.listAll();

    }



    /** 全站站内消息列表。 */
    public List<AdminMessageDto> listMessages() {

        Map<Long, String> accounts = userRepository.findAll().stream()

                .collect(Collectors.toMap(User::getId, User::getAccount));

        return messageRepository.findAllByOrderByIdDesc().stream()

                .map(m -> toMessageDto(m, accounts.getOrDefault(m.getUserId(), "—")))

                .toList();

    }



    /** 向指定用户或全部 USER 角色用户发送站内消息。 */
    @Transactional

    public int publishMessage(PublishMessageRequest request) {

        String type = request.getType().trim().toLowerCase();

        if (!MESSAGE_TYPES.contains(type)) {

            throw new BusinessException("消息类型无效，可选：info、warning、success");

        }

        String title = request.getTitle().trim();

        String content = request.getContent().trim();

        if (title.isBlank() || content.isBlank()) {

            throw new BusinessException("标题和内容不能为空");

        }

        String timeLabel = "刚刚";

        Long targetUserId = request.getUserId();

        if (targetUserId != null && targetUserId > 0) {

            User user = userRepository.findById(targetUserId)

                    .orElseThrow(() -> new BusinessException("目标用户不存在"));

            saveMessage(user.getId(), type, title, content, timeLabel);

            return 1;

        }

        List<User> users = userRepository.findAll().stream()

                .filter(u -> u.getRole() == UserRole.USER)

                .toList();

        if (users.isEmpty()) {

            throw new BusinessException("暂无普通用户可接收消息");

        }

        for (User user : users) {

            saveMessage(user.getId(), type, title, content, timeLabel);

        }

        return users.size();

    }



    /** 删除单条站内消息。 */
    @Transactional

    public void deleteMessage(Long id) {

        if (!messageRepository.existsById(id)) {

            throw new BusinessException("消息不存在");

        }

        messageRepository.deleteById(id);

    }



    /** 将更新请求中非空字段合并到自习室实体。 */
    private void applyRoomUpdates(StudyRoom room, UpdateStudyRoomRequest request) {

        if (request.getName() != null && !request.getName().isBlank()) {

            room.setName(request.getName().trim());

        }

        if (request.getBuilding() != null && !request.getBuilding().isBlank()) {

            room.setBuilding(request.getBuilding().trim());

        }

        if (request.getFloor() != null && !request.getFloor().isBlank()) {

            room.setFloor(request.getFloor().trim());

        }

        if (request.getLocation() != null && !request.getLocation().isBlank()) {

            room.setLocation(request.getLocation().trim());

        }

        if (request.getDescription() != null) {

            room.setDescription(trimOrNull(request.getDescription()));

        }

        if (request.getCoverImageUrl() != null) {

            room.setCoverImageUrl(trimOrNull(request.getCoverImageUrl()));

        }

        if (request.getTotalSeats() != null) {

            room.setTotalSeats(request.getTotalSeats());

        }

        if (request.getHasSocket() != null) {

            room.setHasSocket(request.getHasSocket());

        }

        if (request.getIsSilent() != null) {

            room.setIsSilent(request.getIsSilent());

        }

        if (request.getIsOpen() != null) {

            room.setIsOpen(request.getIsOpen());

        }

        if (request.getOpenTime() != null && !request.getOpenTime().isBlank()) {

            room.setOpenTime(request.getOpenTime().trim());

        }

        if (request.getIsHot() != null) {

            room.setIsHot(request.getIsHot());

        }

    }



    /** 持久化一条站内消息（未读、相对时间标签）。 */
    private void saveMessage(Long userId, String type, String title, String content, String timeLabel) {

        Message message = new Message();

        message.setUserId(userId);

        message.setType(type);

        message.setTitle(title);

        message.setContent(content);

        message.setTimeLabel(timeLabel);

        message.setIsRead(false);

        messageRepository.save(message);

    }



    /** 解析角色字符串，缺省为 USER。 */
    private static UserRole parseRole(String role) {

        if (role == null || role.isBlank()) {

            return UserRole.USER;

        }

        try {

            return UserRole.valueOf(role.trim().toUpperCase());

        } catch (IllegalArgumentException ex) {

            throw new BusinessException("角色无效，可选：USER、ADMIN");

        }

    }



    /** 校验手机号或学号格式。 */
    private static void validateAccount(String account) {

        if (account.matches("\\d+")) {

            if (!account.matches("1\\d{10}")) {

                throw new BusinessException("手机号须为11位数字，且以1开头");

            }

        } else if (account.length() < 6) {

            throw new BusinessException("学号至少6位");

        } else if (account.length() > 64) {

            throw new BusinessException("账号最多64位");

        }

    }



    /** 去空白后为空则返回 null。 */
    private static String trimOrNull(String value) {

        if (value == null) {

            return null;

        }

        String trimmed = value.trim();

        return trimmed.isEmpty() ? null : trimmed;

    }



    /** 用户实体 → 管理端列表 DTO。 */
    private AdminUserDto toUserDto(User user) {

        String displayName = user.getDisplayName();

        if (displayName == null || displayName.isBlank()) {

            displayName = user.getAccount();

        }

        return new AdminUserDto(

                user.getId(),

                user.getAccount(),

                displayName,

                user.getRole().name(),

                INSTANT_FMT.format(user.getCreatedAt())

        );

    }



    /** 预约实体 → 管理端订单 DTO。 */
    private AdminOrderDto toOrderDto(Reservation reservation, String account, String roomName) {

        return new AdminOrderDto(

                reservation.getId(),

                reservation.getUserId(),

                account,

                reservation.getRoomId(),

                roomName != null ? roomName : RoomCatalog.roomName(reservation.getRoomId()),

                reservation.getSeatNumber(),

                reservation.getReservationDate().toString(),

                reservation.getTimeSlot(),

                reservation.getStatus(),

                reservation.getCheckInTime(),

                reservation.getCheckInDeadline(),

                reservation.getDuration(),

                reservation.getExtendNote(),

                INSTANT_FMT.format(reservation.getCreatedAt())

        );

    }



    /** 自习室显示名（实体名优先，否则 RoomCatalog）。 */
    private String resolveRoomName(StudyRoom room) {

        return resolveRoomName(room, room.getId());

    }



    /** 按 roomId 解析自习室显示名。 */
    private String resolveRoomName(StudyRoom room, Long roomId) {

        if (room != null && room.getName() != null && !room.getName().isBlank()) {

            return room.getName();

        }

        return RoomCatalog.roomName(roomId);

    }



    /** 拼接位置 · 楼栋 · 楼层展示串。 */
    private static String formatRoomLocation(StudyRoom room) {

        if (room == null || room.getLocation() == null || room.getBuilding() == null || room.getFloor() == null) {

            return null;

        }

        return room.getLocation() + " · " + room.getBuilding() + " · " + room.getFloor();

    }



    /** 违规实体 → 管理端 DTO。 */
    private AdminViolationDto toViolationDto(Violation violation, String account) {

        return new AdminViolationDto(

                violation.getId(),

                violation.getUserId(),

                account,

                violation.getType(),

                violation.getDescription(),

                violation.getViolationDate().toString(),

                violation.getViolationTime(),

                violation.getPenalty(),

                violation.getStatus()

        );

    }



    /** 站内消息 → 管理端 DTO（含用户账号）。 */
    private AdminMessageDto toMessageDto(Message message, String account) {

        return new AdminMessageDto(

                message.getId(),

                message.getUserId(),

                account,

                message.getType(),

                message.getTitle(),

                message.getContent(),

                message.getTimeLabel(),

                message.getIsRead()

        );

    }

}

