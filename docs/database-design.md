# 数据库设计说明

## ER 关系图

```mermaid
erDiagram
    users ||--o{ reservations : "user_id"
    study_rooms ||--o{ reservations : "room_id"
    users ||--o{ messages : "user_id"
    users ||--o{ violations : "user_id"
    users ||--o{ favorite_rooms : "user_id"
    study_rooms ||--o{ favorite_rooms : "room_id"
    app_contents ||..|| users : "独立内容表"

    users {
        bigint id PK
        varchar account UK
        varchar display_name
        varchar password_hash
        enum role
        datetime created_at
    }

    study_rooms {
        bigint id PK
        varchar name
        int total_seats
        bit is_open
        bit is_hot
    }

    reservations {
        bigint id PK
        bigint user_id FK
        bigint room_id FK
        int seat_number
        date reservation_date
        varchar time_slot
        varchar status
    }

    messages {
        bigint id PK
        bigint user_id FK
        varchar type
        varchar title
        text content
    }

    violations {
        bigint id PK
        bigint user_id FK
        varchar type
        varchar status
    }

    favorite_rooms {
        bigint user_id PK,FK
        bigint room_id PK,FK
    }

    app_contents {
        bigint id PK
        varchar category
        text body
    }
```

## 字段约束摘要

| 表 | 关键约束 | 业务规则（Service 层） |
|----|----------|------------------------|
| users | account UNIQUE NOT NULL | 登录唯一；密码 BCrypt |
| study_rooms | total_seats NOT NULL | 座位号 1..total_seats |
| reservations | user_id, room_id FK；status NOT NULL | 同座同日期同时段不可重复 pending/ongoing；状态机 |
| messages | user_id FK | 按 user_id 查询 |
| violations | user_id FK | 管理员创建 / 用户只读 |
| favorite_rooms | (user_id, room_id) 联合主键 | 重复收藏忽略 |
| app_contents | category NOT NULL | help / rules 静态内容 |

## 存储与迁移策略

| 环境 | 策略 |
|------|------|
| 开发（默认） | Flyway **开启** + `baseline-on-migrate` + `ddl-auto: validate`，库 `study_room` |
| Flyway 测试 | Profile `flyway-test`，库 `study_room_flyway_test`，Flyway **开启** + `validate` |
| 参考脚本 | `backend/sql/schema-reference.sql` |
| Flyway 基准 | `db/migration/V1__baseline.sql` |

### Flyway 测试库启动

```bat
cd backend
run-flyway-test.bat
```

服务端口 **8081**，与开发环境 8080 互不干扰。

## JPA 与 DB 关联

- 写入仍使用 `userId` / `roomId` 等 Long 字段
- `Reservation` / `Message` / `Violation` / `FavoriteRoom` 提供只读 `@ManyToOne` 便于 ORM 导航
- `reservations`、`messages`、`violations` 已由 Hibernate 同步 DB 外键；`favorite_rooms` 可用 `03_favorite_rooms_fk.sql` 补齐
