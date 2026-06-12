package com.studyroom.app.repository;

import com.studyroom.app.entity.StudyRoom;
import org.springframework.data.jpa.repository.JpaRepository;

/** 自习室数据访问层。 */
public interface StudyRoomRepository extends JpaRepository<StudyRoom, Long> {
}
