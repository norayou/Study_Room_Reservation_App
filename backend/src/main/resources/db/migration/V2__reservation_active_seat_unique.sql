-- 清理重复的有效预约（保留 id 最小的一条），再为 pending/ongoing 座位加唯一约束防并发双订

DELETE r1 FROM reservations r1
INNER JOIN reservations r2
    ON r1.room_id = r2.room_id
   AND r1.reservation_date = r2.reservation_date
   AND r1.time_slot = r2.time_slot
   AND r1.seat_number = r2.seat_number
   AND r1.status IN ('pending', 'ongoing')
   AND r2.status IN ('pending', 'ongoing')
   AND r1.id > r2.id;

ALTER TABLE reservations
    ADD COLUMN active_seat_key VARCHAR(128) GENERATED ALWAYS AS (
        IF(status IN ('pending', 'ongoing'),
           CONCAT(room_id, '-', reservation_date, '-', time_slot, '-', seat_number),
           NULL)
    ) STORED;

CREATE UNIQUE INDEX uk_reservations_active_seat ON reservations (active_seat_key);
