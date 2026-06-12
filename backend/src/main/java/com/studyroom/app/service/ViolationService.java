package com.studyroom.app.service;

import com.studyroom.app.dto.AdminViolationDto;
import com.studyroom.app.dto.CreateViolationRequest;
import com.studyroom.app.dto.UpdateViolationRequest;
import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.Violation;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.repository.ViolationRepository;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 违规记录 CRUD；签到超时自动写入违规并通知用户。 */
@Service
public class ViolationService {

    private final ViolationRepository violationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ViolationBanService violationBanService;

    public ViolationService(
            ViolationRepository violationRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ViolationBanService violationBanService
    ) {
        this.violationRepository = violationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.violationBanService = violationBanService;
    }

    /** 管理端：全部违规记录（含用户账号）。 */
    public List<AdminViolationDto> listAll() {
        Map<Long, String> accounts = userRepository.findAll().stream()
                .collect(Collectors.toMap(u -> u.getId(), u -> u.getAccount()));
        return violationRepository.findAllByOrderByViolationDateDesc().stream()
                .map(v -> toDto(v, accounts.getOrDefault(v.getUserId(), "—")))
                .toList();
    }

    /** 管理端：单条违规详情。 */
    public AdminViolationDto get(Long id) {
        Violation violation = violationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("违规记录不存在"));
        String account = userRepository.findById(violation.getUserId())
                .map(u -> u.getAccount()).orElse("—");
        return toDto(violation, account);
    }

    /** 管理端：手动创建违规并推送通知。 */
    @Transactional
    public AdminViolationDto create(CreateViolationRequest request) {
        if (!userRepository.existsById(request.getUserId())) {
            throw new BusinessException("用户不存在");
        }
        Violation violation = new Violation();
        violation.setUserId(request.getUserId());
        violation.setType(request.getType().trim());
        violation.setDescription(request.getDescription().trim());
        violation.setViolationDate(TimeUtils.parseDate(request.getDate()));
        violation.setViolationTime(request.getTime().trim());
        violation.setPenalty(request.getPenalty().trim());
        violation.setStatus(request.getStatus() != null ? request.getStatus().trim() : "pending");
        violationRepository.save(violation);
        notificationService.send(request.getUserId(), "warning", "violation_notice", "违规通知",
                request.getType() + "：" + request.getDescription(), "{}");
        int count = violationBanService.countCycleViolations(request.getUserId());
        violationBanService.onViolationRecorded(request.getUserId(), count);
        return get(violation.getId());
    }

    /** 管理端：更新违规记录字段。 */
    @Transactional
    public AdminViolationDto update(Long id, UpdateViolationRequest request) {
        Violation violation = violationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("违规记录不存在"));
        if (request.getType() != null && !request.getType().isBlank()) {
            violation.setType(request.getType().trim());
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            violation.setDescription(request.getDescription().trim());
        }
        if (request.getDate() != null && !request.getDate().isBlank()) {
            violation.setViolationDate(TimeUtils.parseDate(request.getDate()));
        }
        if (request.getTime() != null && !request.getTime().isBlank()) {
            violation.setViolationTime(request.getTime().trim());
        }
        if (request.getPenalty() != null && !request.getPenalty().isBlank()) {
            violation.setPenalty(request.getPenalty().trim());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            violation.setStatus(request.getStatus().trim());
        }
        violationRepository.save(violation);
        return get(id);
    }

    /** 管理端：删除违规记录。 */
    @Transactional
    public void delete(Long id) {
        if (!violationRepository.existsById(id)) {
            throw new BusinessException("违规记录不存在");
        }
        violationRepository.deleteById(id);
    }

    /** 时段结束未释放座位时写入「未及时释放座位」违规并通知用户。 */
    @Transactional
    public void recordFromUnreleasedReservation(Reservation reservation) {
        String orderMarker = "\"orderId\":" + reservation.getId();
        if (violationRepository.existsByUserIdAndTypeKeyAndPayloadContaining(
                reservation.getUserId(), "no_release", orderMarker)) {
            return;
        }
        Violation violation = new Violation();
        violation.setUserId(reservation.getUserId());
        violation.setType("未及时释放座位");
        violation.setTypeKey("no_release");
        violation.setDescription("预约座位 " + reservation.getSeatNumber() + " 号，时段结束后未及时释放");
        violation.setPayload("{\"seatNumber\":" + reservation.getSeatNumber()
                + ",\"orderId\":" + reservation.getId() + "}");
        violation.setViolationDate(reservation.getReservationDate());
        violation.setViolationTime(TimeUtils.currentTimeHHmm());
        violation.setPenalty("记录1次违规");
        violation.setStatus("pending");
        violationRepository.save(violation);
        notificationService.onOrderAutoCompletedNoRelease(reservation);
        int count = violationBanService.countCycleViolations(reservation.getUserId());
        violationBanService.onViolationRecorded(reservation.getUserId(), count);
    }

    /** 待签到超时自动取消时写入「未按时签到」违规并通知用户。 */
    @Transactional
    public void recordFromExpiredReservation(Reservation reservation) {
        String orderMarker = "\"orderId\":" + reservation.getId();
        if (violationRepository.existsByUserIdAndTypeKeyAndPayloadContaining(
                reservation.getUserId(), "missed_check_in", orderMarker)) {
            return;
        }
        Violation violation = new Violation();
        violation.setUserId(reservation.getUserId());
        violation.setType("未按时签到");
        violation.setTypeKey("missed_check_in");
        violation.setDescription("预约座位 " + reservation.getSeatNumber() + " 号，未在规定时间内签到");
        violation.setPayload("{\"seatNumber\":" + reservation.getSeatNumber()
                + ",\"orderId\":" + reservation.getId() + "}");
        violation.setViolationDate(reservation.getReservationDate());
        violation.setViolationTime(TimeUtils.currentTimeHHmm());
        violation.setPenalty("记录1次违规");
        violation.setStatus("pending");
        violationRepository.save(violation);
        notificationService.onOrderExpired(reservation);
        int count = violationBanService.countCycleViolations(reservation.getUserId());
        violationBanService.onViolationRecorded(reservation.getUserId(), count);
    }

    /** Violation 实体转管理端 DTO。 */
    private AdminViolationDto toDto(Violation violation, String account) {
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
}
