package com.studyroom.app.repository;

import com.studyroom.app.entity.FavoriteRoom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 用户收藏自习室数据访问层。 */
public interface FavoriteRoomRepository extends JpaRepository<FavoriteRoom, FavoriteRoom.FavoriteRoomId> {
    List<FavoriteRoom> findByUserId(Long userId);
    boolean existsByUserIdAndRoomId(Long userId, Long roomId);
    void deleteByUserIdAndRoomId(Long userId, Long roomId);
    void deleteByUserId(Long userId);

    void deleteByRoomId(Long roomId);
}
