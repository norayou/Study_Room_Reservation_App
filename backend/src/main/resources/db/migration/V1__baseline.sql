-- Flyway V1 基准（与 schema-reference.sql 一致，启用 Flyway 时使用）
-- spring.flyway.enabled=true 且 ddl-auto=validate 前请在测试库验证

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS users (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    account      VARCHAR(64)  NOT NULL,
    display_name VARCHAR(32)  NULL,
    password_hash VARCHAR(255) NOT NULL,
    role         ENUM('USER','ADMIN') NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_account (account)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS study_rooms (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(64)  NULL,
    building    VARCHAR(64)  NULL,
    floor       VARCHAR(32)  NULL,
    location    VARCHAR(64)  NULL,
    description VARCHAR(512) NULL,
    total_seats INT          NOT NULL,
    has_socket  BIT(1)       NOT NULL,
    is_silent   BIT(1)       NOT NULL,
    is_open     BIT(1)       NOT NULL,
    is_hot      BIT(1)       NOT NULL,
    today_heat  INT          NOT NULL,
    open_time   VARCHAR(32)  NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS reservations (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    user_id            BIGINT       NOT NULL,
    room_id            BIGINT       NOT NULL,
    seat_number        INT          NOT NULL,
    reservation_date   DATE         NOT NULL,
    time_slot          VARCHAR(32)  NOT NULL,
    status             VARCHAR(16)  NOT NULL,
    check_in_time      VARCHAR(8)   NULL,
    check_in_deadline  VARCHAR(8)   NULL,
    duration           VARCHAR(64)  NULL,
    extend_note        VARCHAR(255) NULL,
    created_at         DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_reservations_user (user_id),
    KEY idx_reservations_room (room_id),
    CONSTRAINT fk_reservations_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_reservations_room FOREIGN KEY (room_id) REFERENCES study_rooms (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS messages (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(16)  NOT NULL,
    title      VARCHAR(128) NOT NULL,
    content    TEXT         NOT NULL,
    time_label VARCHAR(32)  NOT NULL,
    is_read    BIT(1)       NOT NULL,
    event_key  VARCHAR(32)  NULL,
    payload    TEXT         NULL,
    PRIMARY KEY (id),
    KEY idx_messages_user (user_id),
    CONSTRAINT fk_messages_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS violations (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    type            VARCHAR(64)  NOT NULL,
    type_key        VARCHAR(32)  NULL,
    description     TEXT         NOT NULL,
    violation_date  DATE         NOT NULL,
    violation_time  VARCHAR(8)   NOT NULL,
    penalty         VARCHAR(128) NOT NULL,
    status          VARCHAR(16)  NOT NULL,
    payload         TEXT         NULL,
    PRIMARY KEY (id),
    KEY idx_violations_user (user_id),
    CONSTRAINT fk_violations_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS favorite_rooms (
    user_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, room_id),
    KEY idx_favorites_room (room_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_favorites_room FOREIGN KEY (room_id) REFERENCES study_rooms (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS app_contents (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    category      VARCHAR(16)  NOT NULL,
    section_title VARCHAR(64)  NULL,
    title         VARCHAR(128) NULL,
    body          TEXT         NOT NULL,
    sort_order    INT          NOT NULL,
    style_key     VARCHAR(16)  NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET FOREIGN_KEY_CHECKS = 1;
