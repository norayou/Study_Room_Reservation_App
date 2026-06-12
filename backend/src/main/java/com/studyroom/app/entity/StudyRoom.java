package com.studyroom.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** 自习室基础信息与容量配置。 */
@Entity
@Table(name = "study_rooms")
@Getter
@Setter
public class StudyRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "total_seats", nullable = false)
    private Integer totalSeats;

    @Column(name = "has_socket", nullable = false)
    private Boolean hasSocket = true;

    @Column(name = "is_silent", nullable = false)
    private Boolean isSilent = true;

    @Column(name = "is_open", nullable = false)
    private Boolean isOpen = true;

    @Column(name = "today_heat", nullable = false)
    private Integer todayHeat = 0;

    @Column(name = "open_time", length = 32)
    private String openTime = "08:00 - 22:00";

    @Column(length = 64)
    private String name;

    @Column(length = 64)
    private String building;

    @Column(length = 32)
    private String floor;

    @Column(length = 64)
    private String location;

    @Column(length = 512)
    private String description;

    @Column(name = "cover_image_url", length = 512)
    private String coverImageUrl;

    @Column(name = "is_hot", nullable = false)
    private Boolean isHot = false;
}
