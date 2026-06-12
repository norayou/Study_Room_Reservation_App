# Flyway 迁移目录

## 默认开发环境

- **Flyway 开启**：`baseline-on-migrate=true`，主库已有表时只打 baseline，不重复建表
- **JPA**：`ddl-auto: validate`（只校验，不改表）
- 库：`study_room`，端口 8080

## Flyway 测试库（独立）

独立库 `study_room_flyway_test`，不影响开发库：

1. `sql/00_create_flyway_test_db.sql` — 建测试库
2. `application-flyway-test.yml` — Flyway 开启 + `ddl-auto: validate`
3. `run-flyway-test.bat` — 一键验证

验证通过表示：`V1__baseline.sql` 与 Entity 定义一致。

## 生产启用（待做）

1. 备份 `study_room`
2. 在测试库完整跑通后再切换主库
3. 设置 `spring.flyway.enabled=true`、`spring.jpa.hibernate.ddl-auto=validate`
