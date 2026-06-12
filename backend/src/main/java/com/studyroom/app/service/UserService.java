package com.studyroom.app.service;

import com.studyroom.app.dto.NotificationSettingsDto;
import com.studyroom.app.dto.UpdateNotificationSettingsRequest;
import com.studyroom.app.dto.UserProfileDto;
import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.User;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.ReservationRepository;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.security.AuthUtils;
import com.studyroom.app.util.CreditScoreUtils.CreditScoreResult;
import com.studyroom.app.util.ProfileStatsUtils;
import com.studyroom.app.util.TimeUtils;
import com.studyroom.app.util.ViolationBanUtils.BanStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 当前用户资料查询与密码修改。 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserDataService userDataService;
    private final ReservationRepository reservationRepository;
    private final ViolationBanService violationBanService;
    private final CreditScoreService creditScoreService;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            UserDataService userDataService,
            ReservationRepository reservationRepository,
            ViolationBanService violationBanService,
            CreditScoreService creditScoreService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userDataService = userDataService;
        this.reservationRepository = reservationRepository;
        this.violationBanService = violationBanService;
        this.creditScoreService = creditScoreService;
        this.passwordEncoder = passwordEncoder;
    }

    /** 查询当前登录用户资料（含违规、信用分与学习统计）。 */
    public UserProfileDto getCurrentProfile() {
        Long userId = AuthUtils.currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        int violationCount = violationBanService.countCycleViolations(userId);
        CreditScoreResult credit = creditScoreService.computeForUser(userId);
        List<Reservation> reservations = reservationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        String monthPrefix = TimeUtils.todayDateString().substring(0, 7);
        int monthlyBookings = ProfileStatsUtils.countMonthlyBookings(reservations, monthPrefix);
        int totalStudyMinutes = ProfileStatsUtils.totalStudyMinutes(reservations);
        BanStatus banStatus = violationBanService.getBanStatus(userId);
        return toProfile(user, violationCount, credit, monthlyBookings, totalStudyMinutes, banStatus);
    }

    /** 读取当前用户通知偏好。 */
    public NotificationSettingsDto getNotificationSettings() {
        User user = requireCurrentUser();
        return toNotificationSettings(user);
    }

    /** 同步 App 通知开关到服务端。 */
    @Transactional
    public NotificationSettingsDto updateNotificationSettings(UpdateNotificationSettingsRequest request) {
        User user = requireCurrentUser();
        user.setNotificationsEnabled(request.getNotifications());
        user.setReminder15Min(request.getReminder15Min());
        user.setReminderStart(request.getReminderStart());
        userRepository.save(user);
        return toNotificationSettings(user);
    }

    private User requireCurrentUser() {
        Long userId = AuthUtils.currentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
    }

    private static NotificationSettingsDto toNotificationSettings(User user) {
        return new NotificationSettingsDto(
                user.isNotificationsEnabled(),
                user.isReminder15Min(),
                user.isReminderStart());
    }

    /** 校验原密码后更新为新密码（BCrypt 存储）。 */
    @Transactional
    public void changePassword(String oldPassword, String newPassword) {
        Long userId = AuthUtils.currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException("原密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    private UserProfileDto toProfile(
            User user,
            int violationCount,
            CreditScoreResult credit,
            int monthlyBookings,
            int totalStudyMinutes,
            BanStatus banStatus
    ) {
        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isBlank()) {
            displayName = user.getAccount();
        }
        return new UserProfileDto(
                user.getId(),
                user.getAccount(),
                displayName,
                user.getRole().name(),
                violationCount,
                credit.score(),
                credit.violationPenalty(),
                credit.consecutiveBonus(),
                credit.cleanStreakBonus(),
                credit.bonuses(),
                monthlyBookings,
                totalStudyMinutes,
                banStatus.active(),
                banStatus.banUntilLabel(),
                user.isNotificationsEnabled(),
                user.isReminder15Min(),
                user.isReminderStart()
        );
    }
}
