package com.studyroom.app.repository;

import com.studyroom.app.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 用户消息数据访问层。 */
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByUserIdOrderByIdDesc(Long userId);

    List<Message> findAllByOrderByIdDesc();

    void deleteByUserId(Long userId);

    long countByUserIdAndIsReadFalse(Long userId);

    java.util.Optional<Message> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndEventKeyAndPayloadContaining(Long userId, String eventKey, String payloadFragment);
}
