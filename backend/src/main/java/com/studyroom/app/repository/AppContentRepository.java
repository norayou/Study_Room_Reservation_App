package com.studyroom.app.repository;

import com.studyroom.app.entity.AppContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 帮助/规则等静态内容数据访问层。 */
public interface AppContentRepository extends JpaRepository<AppContent, Long> {
    List<AppContent> findByCategoryOrderBySortOrderAscIdAsc(String category);

    long countByCategory(String category);
}
