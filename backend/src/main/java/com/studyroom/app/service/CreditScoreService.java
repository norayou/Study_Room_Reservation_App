package com.studyroom.app.service;

import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.User;
import com.studyroom.app.entity.Violation;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.ReservationRepository;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.repository.ViolationRepository;
import com.studyroom.app.util.CreditScoreUtils;
import com.studyroom.app.util.CreditScoreUtils.CreditScoreResult;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/** 信用分计算与预约资格校验。 */
@Service
public class CreditScoreService {

    private final UserRepository userRepository;
    private final ViolationRepository violationRepository;
    private final ReservationRepository reservationRepository;
    private final ViolationBanService violationBanService;

    public CreditScoreService(
            UserRepository userRepository,
            ViolationRepository violationRepository,
            ReservationRepository reservationRepository,
            ViolationBanService violationBanService
    ) {
        this.userRepository = userRepository;
        this.violationRepository = violationRepository;
        this.reservationRepository = reservationRepository;
        this.violationBanService = violationBanService;
    }

    public CreditScoreResult computeForUser(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return new CreditScoreResult(CreditScoreUtils.BASE_SCORE, 0, 0, 0, Collections.emptyList());
        }
        LocalDateTime registeredAt = user.getCreatedAt().atZone(TimeUtils.ZONE).toLocalDateTime();
        List<Violation> violations = violationRepository.findByUserIdOrderByViolationDateDesc(userId);
        List<Reservation> reservations = reservationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return CreditScoreUtils.compute(
                violations,
                reservations,
                registeredAt,
                violationBanService.getBanStatus(userId));
    }

    public int getScore(Long userId) {
        return computeForUser(userId).score();
    }

    /** 校验禁约期与信用分下限（<60 不可预约）。 */
    public void assertCanBook(Long userId) {
        violationBanService.assertCanBook(userId);
        int score = getScore(userId);
        if (score < CreditScoreUtils.MIN_BOOKING_SCORE) {
            throw new BusinessException("CREDIT_SCORE_TOO_LOW:" + score);
        }
    }
}
