# 主库 Flyway 切换说明

## 策略（低风险）

主库 `study_room` **已有数据与表结构**，采用：

- `flyway.baseline-on-migrate=true` + `baseline-version=1`
- **不会**再执行 `V1__baseline.sql` 建表（避免重复 CREATE）
- `ddl-auto: validate` — Hibernate 只校验，不改表

## 切换前

```bat
cd backend
backup-main-db.bat
```

## 回滚（若启动失败）

1. 恢复备份：
   ```bat
   mysql -u root -p study_room < backup\study_room_YYYYMMDD_HHMMSS.sql
   ```
2. 将 `application.yml` 改回：
   ```yaml
   spring.flyway.enabled: false
   spring.jpa.hibernate.ddl-auto: update
   ```

## 验证

- 启动：`run.bat`
- 检查：`http://localhost:8080/api/health`
- 检查：`SELECT * FROM flyway_schema_history;` 应有 **baseline** 记录 version=1（不会重复执行 V1 建表）

## 已切换（2026-06-08）

主库 `study_room` 已启用 Flyway + `ddl-auto: validate`。  
切换前备份：`backend/backup/study_room_pre_flyway.sql`
