-- 步骤 1：只读排查（不修改数据）
-- 执行前请先备份：mysqldump -u root -p study_room > study_room_backup.sql
USE study_room;

SELECT 'orphan_reservations_missing_user' AS check_name, COUNT(*) AS cnt
FROM reservations r
LEFT JOIN users u ON r.user_id = u.id
WHERE u.id IS NULL;

SELECT 'orphan_reservations_missing_room' AS check_name, COUNT(*) AS cnt
FROM reservations r
LEFT JOIN study_rooms s ON r.room_id = s.id
WHERE s.id IS NULL;

SELECT 'orphan_violations_missing_user' AS check_name, COUNT(*) AS cnt
FROM violations v
LEFT JOIN users u ON v.user_id = u.id
WHERE u.id IS NULL;

SELECT 'orphan_messages_missing_user' AS check_name, COUNT(*) AS cnt
FROM messages m
LEFT JOIN users u ON m.user_id = u.id
WHERE u.id IS NULL;

SELECT 'orphan_favorites_missing_user' AS check_name, COUNT(*) AS cnt
FROM favorite_rooms f
LEFT JOIN users u ON f.user_id = u.id
WHERE u.id IS NULL;

SELECT 'orphan_favorites_missing_room' AS check_name, COUNT(*) AS cnt
FROM favorite_rooms f
LEFT JOIN study_rooms s ON f.room_id = s.id
WHERE s.id IS NULL;

SELECT 'duplicate_favorite_pairs' AS check_name, COUNT(*) AS cnt
FROM (
    SELECT user_id, room_id
    FROM favorite_rooms
    GROUP BY user_id, room_id
    HAVING COUNT(*) > 1
) t;
