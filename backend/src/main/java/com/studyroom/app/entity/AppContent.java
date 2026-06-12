package com.studyroom.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** 帮助 FAQ、预约规则等可配置静态内容实体。 */
@Entity
@Table(name = "app_contents")
@Getter
@Setter
public class AppContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** help / help_header / rules / rules_header */
    @Column(nullable = false, length = 16)
    private String category;

    @Column(name = "section_title", length = 64)
    private String sectionTitle;

    @Column(length = 128)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    /** rules 区块样式：blue/orange/red/green */
    @Column(name = "style_key", length = 16)
    private String styleKey;
}
