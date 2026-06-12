package com.studyroom.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** 用户站内消息（预约、签到、违规等通知）。 */
@Entity
@Table(name = "messages")
@Getter
@Setter
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @Column(nullable = false, length = 16)
    private String type;

    @Column(nullable = false, length = 128)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "time_label", nullable = false, length = 32)
    private String timeLabel;

    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    /** 业务事件类型，供客户端按语言渲染（如 booking_created）。 */
    @Column(name = "event_key", length = 32)
    private String eventKey;

    /** JSON 结构化参数（roomId、seatNumber、date 等）。 */
    @Column(columnDefinition = "TEXT")
    private String payload;
}
