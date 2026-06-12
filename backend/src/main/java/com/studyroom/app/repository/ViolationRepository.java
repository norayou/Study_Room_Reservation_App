package com.studyroom.app.repository;

import com.studyroom.app.entity.Violation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 违规记录数据访问层。 */
public interface ViolationRepository extends JpaRepository<Violation, Long> {
    List<Violation> findByUserIdOrderByViolationDateDesc(Long userId);

    List<Violation> findAllByOrderByViolationDateDesc();

    void deleteByUserId(Long userId);

    boolean existsByUserIdAndTypeKeyAndPayloadContaining(
            Long userId, String typeKey, String payloadFragment);
}
