-- 可选：手动初始化数据库（JPA 会自动建表，此脚本仅供参考）
CREATE DATABASE IF NOT EXISTS study_room
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE study_room;

-- 表结构由 Spring Boot JPA (ddl-auto: update) 自动维护
-- 自习室种子数据由 DataInitializer 在首次启动时写入
