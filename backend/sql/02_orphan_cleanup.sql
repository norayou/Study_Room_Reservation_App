-- 步骤 2：清理孤儿数据（请先执行 01_orphan_check.sql 并备份数据库）
-- 仅删除引用不存在用户/自习室的记录，不影响正常业务数据。
USE study_room;

DELETE r FROM reservations r
LEFT JOIN users u ON r.user_id = u.id
WHERE u.id IS NULL;

DELETE r FROM reservations r
LEFT JOIN study_rooms s ON r.room_id = s.id
WHERE s.id IS NULL;

DELETE v FROM violations v
LEFT JOIN users u ON v.user_id = u.id
WHERE u.id IS NULL;

DELETE m FROM messages m
LEFT JOIN users u ON m.user_id = u.id
WHERE u.id IS NULL;

DELETE f FROM favorite_rooms f
LEFT JOIN users u ON f.user_id = u.id
WHERE u.id IS NULL;

DELETE f FROM favorite_rooms f
LEFT JOIN study_rooms s ON f.room_id = s.id
WHERE s.id IS NULL;
