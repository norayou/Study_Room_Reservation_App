package com.studyroom.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 用户违规记录。 */
@Entity
@Table(name = "violations")
@Getter
@Setter
public class Violation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @Column(nullable = false, length = 64)
    private String type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "violation_date", nullable = false)
    private LocalDate violationDate;

    @Column(name = "violation_time", nullable = false, length = 8)
    private String violationTime;

    @Column(nullable = false, length = 128)
    private String penalty;

    @Column(nullable = false, length = 16)
    private String status;

    /** 违规类型 key，供客户端多语言渲染（如 missed_check_in）。 */
    @Column(name = "type_key", length = 32)
    private String typeKey;

    /** JSON 参数（如 seatNumber）。 */
    @Column(columnDefinition = "TEXT")
    private String payload;
}
