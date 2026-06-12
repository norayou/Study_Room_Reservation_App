package com.studyroom.app.repository;

import com.studyroom.app.entity.User;
import com.studyroom.app.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** 用户数据访问层。 */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByAccount(String account);
    boolean existsByAccount(String account);

    long countByRole(UserRole role);
}
