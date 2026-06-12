-- 用户通知偏好（与 App 设置页同步）
ALTER TABLE users
    ADD COLUMN notifications_enabled BIT(1) NOT NULL DEFAULT 1,
    ADD COLUMN reminder_15min BIT(1) NOT NULL DEFAULT 1,
    ADD COLUMN reminder_start BIT(1) NOT NULL DEFAULT 1;
