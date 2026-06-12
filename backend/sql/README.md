# 数据库维护脚本

按顺序执行：

1. **备份**
   ```bat
   mysqldump -u root -p study_room > study_room_backup.sql
   ```
2. **只读排查**：`01_orphan_check.sql`（所有 `cnt` 应为 0 再执行下一步）
3. **清理孤儿**：`02_orphan_cleanup.sql`
4. 再次执行 `01_orphan_check.sql` 确认全部为 0
5. **（可选）** `03_favorite_rooms_fk.sql` — 为收藏表补 DB 外键
6. **参考 schema**：`schema-reference.sql` — 新环境初始化或文档对照
7. **Flyway 测试库**：`00_create_flyway_test_db.sql` + `run-flyway-test.bat`（端口 8081）

设计说明见 `docs/database-design.md`，Flyway 验证记录见 `docs/flyway-test-record.md`。

代码侧已保留 `user_id` / `room_id` 逻辑外键；清理完成后可安全使用 JPA 只读关联。
