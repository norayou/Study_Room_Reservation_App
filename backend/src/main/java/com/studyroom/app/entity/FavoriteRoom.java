package com.studyroom.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/** 用户收藏的自习室（user_id + room_id 联合主键）。 */
@Entity
@Table(name = "favorite_rooms")
@IdClass(FavoriteRoom.FavoriteRoomId.class)
@Getter
@Setter
public class FavoriteRoom {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    @Id
    @Column(name = "room_id")
    private Long roomId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", insertable = false, updatable = false)
    private StudyRoom room;

    @Getter
    @Setter
    public static class FavoriteRoomId implements Serializable {
        private Long userId;
        private Long roomId;

        public FavoriteRoomId() {
        }

        public FavoriteRoomId(Long userId, Long roomId) {
            this.userId = userId;
            this.roomId = roomId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof FavoriteRoomId that)) {
                return false;
            }
            return userId.equals(that.userId) && roomId.equals(that.roomId);
        }

        @Override
        public int hashCode() {
            return 31 * userId.hashCode() + roomId.hashCode();
        }
    }
}
