package com.studyroom.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/** 预约记录实体，对应 reservations 表。 */
@Entity
@Table(name = "reservations")
@Getter
@Setter
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", insertable = false, updatable = false)
    private StudyRoom room;

    @Column(name = "seat_number", nullable = false)
    private Integer seatNumber;

    @Column(name = "reservation_date", nullable = false)
    private LocalDate reservationDate;

    @Column(name = "time_slot", nullable = false, length = 32)
    private String timeSlot;

    /** pending / ongoing / completed / cancelled */
    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "check_in_time", length = 8)
    private String checkInTime;

    @Column(length = 64)
    private String duration;

    /** 待签到截止时刻（HH:mm）；签到成功后置 null。 */
    @Column(name = "check_in_deadline", length = 8)
    private String checkInDeadline;

    @Column(name = "extend_note", length = 255)
    private String extendNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
