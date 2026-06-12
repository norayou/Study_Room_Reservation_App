# Flyway 测试库验证记录

**日期**：2026-06-08  
**环境**：MySQL 8.0，Profile `flyway-test`，库 `study_room_flyway_test`，端口 **8081**

## 步骤

1. 重建空库 `study_room_flyway_test`
2. 启动：`mvn spring-boot:run -Dspring-boot.run.profiles=flyway-test`
3. Flyway 执行 `V1__baseline.sql`
4. Hibernate `ddl-auto: validate` 校验 Entity 与表结构

## 结果

| 检查项 | 结果 |
|--------|------|
| Flyway 迁移 | Successfully applied 1 migration → **v1** |
| 表数量 | 8 张业务表 + `flyway_schema_history` |
| 应用启动 | `Started StudyRoomApplication` |
| `/api/health` (8081) | **200 ok** |
| admin 登录 | **成功**（DataInitializer 种子数据写入） |

## 结论

`V1__baseline.sql` 与 JPA Entity **一致**，可在后续生产环境按相同流程启用 Flyway。

**注意**：默认开发库 `study_room` 仍使用 `ddl-auto: update`，Flyway **未启用**，互不影响。
