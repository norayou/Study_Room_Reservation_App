package com.studyroom.app.service;

import com.studyroom.app.entity.User;
import com.studyroom.app.entity.Violation;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.repository.ViolationRepository;
import com.studyroom.app.util.TimeUtils;
import com.studyroom.app.util.ViolationBanUtils;
import com.studyroom.app.util.ViolationBanUtils.BanStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** 累计违规满 3 次禁约 1 天的校验与通知。 */
@Service
public class ViolationBanService {

    private final ViolationRepository violationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ViolationBanService(
            ViolationRepository violationRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.violationRepository = violationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    /** 创建预约前校验；禁约中抛出 VIOLATION_BAN_ACTIVE:截止时间。 */
    public void assertCanBook(Long userId) {
        BanStatus status = getBanStatus(userId);
        if (status.active()) {
            throw new BusinessException("VIOLATION_BAN_ACTIVE:" + status.banUntilLabel());
        }
    }

    public BanStatus getBanStatus(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return BanStatus.none();
        }
        LocalDateTime registeredAt = user.getCreatedAt().atZone(TimeUtils.ZONE).toLocalDateTime();
        List<Violation> violations = violationRepository.findByUserIdOrderByViolationDateDesc(userId);
        return ViolationBanUtils.computeBanStatus(violations, registeredAt);
    }

    /** 新增违规后：当前周期满 3 次时推送禁约通知。 */
    public void onViolationRecorded(Long userId, int cycleViolationCount) {
        if (cycleViolationCount != ViolationBanUtils.VIOLATIONS_PER_BAN) {
            return;
        }
        BanStatus status = getBanStatus(userId);
        if (status.active()) {
            notificationService.onViolationBookingBan(userId, status.banUntilLabel());
        }
    }

    /** 历史有效违规总条数（信用分扣分等仍按总量计算）。 */
    public int countEffectiveViolations(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return 0;
        }
        LocalDateTime registeredAt = user.getCreatedAt().atZone(TimeUtils.ZONE).toLocalDateTime();
        List<Violation> violations = violationRepository.findByUserIdOrderByViolationDateDesc(userId);
        return ViolationBanUtils.sortedValidViolations(violations, registeredAt).size();
    }

    /** 当前禁约周期内的违规次数（禁约期结束后归零，显示为 x/3）。 */
    public int countCycleViolations(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return 0;
        }
        LocalDateTime registeredAt = user.getCreatedAt().atZone(TimeUtils.ZONE).toLocalDateTime();
        List<Violation> violations = violationRepository.findByUserIdOrderByViolationDateDesc(userId);
        return ViolationBanUtils.countCurrentCycleViolations(violations, registeredAt);
    }
}
