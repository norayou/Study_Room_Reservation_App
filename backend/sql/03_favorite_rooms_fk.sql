-- 步骤 3（可选）：为 favorite_rooms 补 DB 外键
-- 先执行 01_orphan_check.sql，确认 favorite 相关 cnt 均为 0
USE study_room;

ALTER TABLE favorite_rooms
    ADD CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE favorite_rooms
    ADD CONSTRAINT fk_favorites_room FOREIGN KEY (room_id) REFERENCES study_rooms (id);
