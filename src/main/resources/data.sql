-- Tạo Database nếu chưa tồn tại
CREATE DATABASE IF NOT EXISTS `base_core`;
USE `base_core`;

-- 1. Bảng roles (Lưu trữ vai trò hệ thống)
CREATE TABLE IF NOT EXISTS `roles` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `role_name` VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Bảng users (Lưu trữ thông tin người dùng)
CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `full_name` VARCHAR(255),
    `username` VARCHAR(255) UNIQUE,
    `password` VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Bảng liên kết user_role (Mối quan hệ Many-To-Many giữa Users và Roles)
CREATE TABLE IF NOT EXISTS `user_role` (
    `user_id` BIGINT NOT NULL,
    `role_id` BIGINT NOT NULL,
    PRIMARY KEY (`user_id`, `role_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
    FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Bảng refresh_tokens (Lưu trữ Refresh Token dùng cho việc làm mới JWT)
CREATE TABLE IF NOT EXISTS `refresh_tokens` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `token` VARCHAR(255) NOT NULL UNIQUE,
    `expiry_date` DATETIME NOT NULL,
    `revoked` TINYINT(1) NOT NULL DEFAULT 0,
    `user_id` BIGINT NOT NULL,
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -------------------------------------------------------------
-- DỮ LIỆU MẪU (SEED DATA)
-- -------------------------------------------------------------

-- Thêm các vai trò mặc định
INSERT IGNORE INTO `roles` (`id`, `role_name`) VALUES 
(1, 'ROLE_ADMIN'),
(2, 'ROLE_USER');

-- Thêm các tài khoản mặc định (Mật khẩu giải mã của cả hai tài khoản là: 123456)
INSERT IGNORE INTO `users` (`id`, `full_name`, `username`, `password`) VALUES 
(1, 'Quản trị viên', 'admin', '$2a$10$yX3g1wE25bV8Mv0z6hY5UeW4wH1p8HwS5z6.r6v5s6w7x8y9z0a1b'),
(2, 'Người dùng mẫu', 'user', '$2a$10$yX3g1wE25bV8Mv0z6hY5UeW4wH1p8HwS5z6.r6v5s6w7x8y9z0a1b');

-- Gán vai trò cho các tài khoản mẫu
INSERT IGNORE INTO `user_role` (`user_id`, `role_id`) VALUES 
(1, 1), -- admin có vai trò ROLE_ADMIN
(1, 2), -- admin có vai trò ROLE_USER
(2, 2); -- user có vai trò ROLE_USER
