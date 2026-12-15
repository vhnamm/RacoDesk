-- =====================================================================
-- RacoDesk (Đề 15) — Cấu trúc CSDL (12 bảng) + dữ liệu mẫu
-- MySQL 8.0.16+ (cần CHECK constraint và generated column)
-- Mật khẩu của MỌI tài khoản mẫu: 12345678  (BCrypt $2a$, cost 10)
--   Học viên demo : minhanh@gmail.com  (HV202801 - Nguyễn Minh Anh)
--   Nhân viên demo: staff1@gmail.com   (NV202604 - Lê Hoàng Bảo)
-- "Hôm nay" của bộ dữ liệu: 14/12/2026
-- =====================================================================

CREATE DATABASE IF NOT EXISTS racodesk
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE racodesk;

SET NAMES utf8mb4;
SET time_zone = '+07:00';
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notifications, registrations, class_schedules, classes,
                     courses, levels, languages, rooms, teachers,
                     token_blacklist, refresh_tokens, users;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 1. users — tài khoản học viên & nhân viên (RBAC theo cột role)
-- ---------------------------------------------------------------------
CREATE TABLE users (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  code           VARCHAR(20)  NOT NULL COMMENT 'HV202801 / NV202604',
  full_name      VARCHAR(100) NOT NULL,
  email          VARCHAR(150) NOT NULL,
  phone          VARCHAR(10)  NOT NULL,
  password_hash  VARCHAR(100) NOT NULL COMMENT 'BCrypt',
  role           ENUM('STUDENT','STAFF') NOT NULL,
  date_of_birth  DATE         NULL,
  is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_code  (code),
  UNIQUE KEY uk_users_email (email),
  UNIQUE KEY uk_users_phone (phone),
  KEY idx_users_role (role),
  CONSTRAINT chk_users_phone CHECK (phone REGEXP '^[0-9]{10}$')
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. refresh_tokens — chỉ lưu hash SHA-256, xoay vòng mỗi lần refresh
-- ---------------------------------------------------------------------
CREATE TABLE refresh_tokens (
  id              BIGINT   NOT NULL AUTO_INCREMENT,
  user_id         BIGINT   NOT NULL,
  token_hash      CHAR(64) NOT NULL,
  expires_at      DATETIME NOT NULL,
  revoked_at      DATETIME NULL,
  replaced_by_id  BIGINT   NULL COMMENT 'Token mới thay thế (phát hiện dùng lại token cũ)',
  created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_refresh_hash (token_hash),
  KEY idx_refresh_user (user_id),
  CONSTRAINT fk_refresh_user     FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_refresh_replaced FOREIGN KEY (replaced_by_id) REFERENCES refresh_tokens(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. token_blacklist — access token (JWT) đã bị thu hồi trước khi hết hạn
--    JWT mang claim jti (UUID). Logout -> thêm jti vào đây với expires_at = exp của token.
--    Mỗi request: filter kiểm tra jti có trong bảng không -> có thì trả 401.
--    Dòng quá expires_at thì token đã tự hết hạn -> xóa được (job / EVENT bên dưới).
-- ---------------------------------------------------------------------
CREATE TABLE token_blacklist (
  jti         CHAR(36)    NOT NULL COMMENT 'JWT ID (UUID) của access token',
  user_id     BIGINT      NOT NULL,
  expires_at  DATETIME    NOT NULL COMMENT 'Bằng claim exp của access token',
  reason      ENUM('LOGOUT','PASSWORD_CHANGED','ACCOUNT_LOCKED') NOT NULL DEFAULT 'LOGOUT',
  revoked_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (jti),
  KEY idx_blacklist_expires (expires_at),
  KEY idx_blacklist_user (user_id),
  CONSTRAINT fk_blacklist_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. languages / 5. levels — trình độ phụ thuộc ngôn ngữ (1 - n)
-- ---------------------------------------------------------------------
CREATE TABLE languages (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  code        VARCHAR(5)  NOT NULL COMMENT 'EN, JA, KO, ZH, DE — FE dùng để chọn linh vật',
  name        VARCHAR(50) NOT NULL,
  sort_order  INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_languages_code (code)
) ENGINE=InnoDB;

CREATE TABLE levels (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  language_id  BIGINT      NOT NULL,
  name         VARCHAR(50) NOT NULL,
  sort_order   INT         NOT NULL DEFAULT 0 COMMENT 'Thứ tự từ dễ đến khó',
  PRIMARY KEY (id),
  UNIQUE KEY uk_levels_lang_name (language_id, name),
  CONSTRAINT fk_levels_language FOREIGN KEY (language_id) REFERENCES languages(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. teachers / 7. rooms
-- ---------------------------------------------------------------------
CREATE TABLE teachers (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  full_name  VARCHAR(100) NOT NULL COMMENT 'Kèm học vị: ThS., Cô, Thầy',
  email      VARCHAR(150) NULL,
  phone      VARCHAR(10)  NULL,
  is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_teachers_email (email)
) ENGINE=InnoDB;

CREATE TABLE rooms (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  name       VARCHAR(50) NOT NULL,
  capacity   INT         NOT NULL,
  is_online  BOOLEAN     NOT NULL DEFAULT FALSE COMMENT 'Phòng online bỏ qua kiểm tra trùng phòng',
  PRIMARY KEY (id),
  UNIQUE KEY uk_rooms_name (name),
  CONSTRAINT chk_rooms_capacity CHECK (capacity > 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. courses — ngôn ngữ suy ra qua levels.language_id
-- ---------------------------------------------------------------------
CREATE TABLE courses (
  id                    BIGINT        NOT NULL AUTO_INCREMENT,
  code                  VARCHAR(20)   NOT NULL,
  name                  VARCHAR(200)  NOT NULL,
  level_id              BIGINT        NOT NULL,
  total_sessions        INT           NOT NULL,
  duration_months       INT           NOT NULL COMMENT '2 / 3 / 4 / 6',
  format                ENUM('OFFLINE','ONLINE','HYBRID') NOT NULL DEFAULT 'OFFLINE',
  default_max_students  INT           NOT NULL DEFAULT 25,
  fee                   DECIMAL(12,0) NOT NULL,
  description           TEXT          NULL,
  is_deleted            BOOLEAN       NOT NULL DEFAULT FALSE,
  created_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_courses_code (code),
  KEY idx_courses_level (level_id),
  KEY idx_courses_fee (fee),
  CONSTRAINT fk_courses_level FOREIGN KEY (level_id) REFERENCES levels(id),
  CONSTRAINT chk_courses_sessions CHECK (total_sessions > 0),
  CONSTRAINT chk_courses_months   CHECK (duration_months IN (2, 3, 4, 6)),
  CONSTRAINT chk_courses_fee      CHECK (fee >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. classes — confirmed_count là "cột tồn kho", version cho @Version
-- ---------------------------------------------------------------------
CREATE TABLE classes (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  code             VARCHAR(20) NOT NULL,
  course_id        BIGINT      NOT NULL,
  teacher_id       BIGINT      NOT NULL,
  room_id          BIGINT      NOT NULL,
  start_date       DATE        NOT NULL,
  end_date         DATE        NOT NULL COMMENT 'Ngày buổi học cuối, tính từ start_date + số buổi + lịch',
  max_students     INT         NOT NULL,
  confirmed_count  INT         NOT NULL DEFAULT 0 COMMENT 'Số HV CONFIRMED + COMPLETED',
  is_open          BOOLEAN     NOT NULL DEFAULT TRUE COMMENT 'Có nhận đăng ký hay không',
  version          BIGINT      NOT NULL DEFAULT 0,
  created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_classes_code (code),
  KEY idx_classes_course (course_id),
  KEY idx_classes_teacher_dates (teacher_id, start_date, end_date),
  KEY idx_classes_room_dates (room_id, start_date, end_date),
  KEY idx_classes_start (start_date),
  CONSTRAINT fk_classes_course  FOREIGN KEY (course_id)  REFERENCES courses(id),
  CONSTRAINT fk_classes_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(id),
  CONSTRAINT fk_classes_room    FOREIGN KEY (room_id)    REFERENCES rooms(id),
  CONSTRAINT chk_classes_dates  CHECK (end_date >= start_date),
  CONSTRAINT chk_classes_max    CHECK (max_students > 0),
  -- Lưới an toàn cuối cùng: dù code có lỗi, DB không bao giờ cho vượt sĩ số
  CONSTRAINT chk_classes_count  CHECK (confirmed_count BETWEEN 0 AND max_students)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. class_schedules — 1 dòng = 1 thứ trong tuần (2 = T2 ... 8 = CN)
-- ---------------------------------------------------------------------
CREATE TABLE class_schedules (
  id           BIGINT  NOT NULL AUTO_INCREMENT,
  class_id     BIGINT  NOT NULL,
  day_of_week  INT     NOT NULL,
  start_time   TIME    NOT NULL,
  end_time     TIME    NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_schedule_class_day (class_id, day_of_week),
  KEY idx_schedule_day_time (day_of_week, start_time, end_time),
  CONSTRAINT fk_schedule_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE,
  CONSTRAINT chk_schedule_day  CHECK (day_of_week BETWEEN 2 AND 8),
  CONSTRAINT chk_schedule_time CHECK (end_time > start_time)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 11. registrations — mã DK-YYYYMMDD-XXXXX (5 ký tự ngẫu nhiên)
--     active_class_id + UNIQUE => mỗi HV chỉ 1 đơn PENDING/CONFIRMED cho 1 lớp
-- ---------------------------------------------------------------------
CREATE TABLE registrations (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  code             VARCHAR(20)  NOT NULL,
  student_id       BIGINT       NOT NULL,
  class_id         BIGINT       NOT NULL,
  status           ENUM('PENDING','CONFIRMED','REJECTED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'PENDING',
  reject_reason    VARCHAR(255) NULL,
  registered_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  processed_by     BIGINT       NULL COMMENT 'Nhân viên duyệt / từ chối',
  processed_at     DATETIME     NULL,
  cancelled_at     DATETIME     NULL,
  version          BIGINT       NOT NULL DEFAULT 0,
  active_class_id  BIGINT GENERATED ALWAYS AS
                   (CASE WHEN status IN ('PENDING','CONFIRMED') THEN class_id ELSE NULL END) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uk_registrations_code (code),
  UNIQUE KEY uk_registrations_active (student_id, active_class_id),
  KEY idx_registrations_class_status (class_id, status),
  KEY idx_registrations_status_time (status, registered_at),
  CONSTRAINT fk_registrations_student   FOREIGN KEY (student_id)   REFERENCES users(id),
  CONSTRAINT fk_registrations_class     FOREIGN KEY (class_id)     REFERENCES classes(id),
  CONSTRAINT fk_registrations_processor FOREIGN KEY (processed_by) REFERENCES users(id),
  CONSTRAINT chk_registrations_reject CHECK (status <> 'REJECTED' OR reject_reason IS NOT NULL)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 12. notifications — thông báo ở Trang chủ học viên
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  title         VARCHAR(255) NOT NULL,
  content       TEXT         NULL,
  published_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by    BIGINT       NULL,
  PRIMARY KEY (id),
  KEY idx_notifications_published (published_at),
  CONSTRAINT fk_notifications_user FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- =====================================================================
-- DỮ LIỆU MẪU
-- =====================================================================

INSERT INTO languages (id, code, name, sort_order) VALUES
(1, 'EN', 'Tiếng Anh', 1),
(2, 'JA', 'Tiếng Nhật', 2),
(3, 'KO', 'Tiếng Hàn', 3),
(4, 'ZH', 'Tiếng Trung', 4),
(5, 'DE', 'Tiếng Đức', 5);

INSERT INTO levels (id, language_id, name, sort_order) VALUES
(1, 1, 'Giao tiếp cơ bản', 1),
(2, 1, 'TOEIC 650+', 2),
(3, 1, 'IELTS 6.5', 3),
(4, 2, 'N5', 1),
(5, 2, 'N4', 2),
(6, 2, 'N3', 3),
(7, 2, 'N2', 4),
(8, 3, 'TOPIK I', 1),
(9, 3, 'TOPIK II', 2),
(10, 4, 'HSK 2', 1),
(11, 4, 'HSK 3', 2),
(12, 4, 'HSK 4', 3),
(13, 5, 'A1', 1),
(14, 5, 'A2', 2),
(15, 5, 'B1', 3);

INSERT INTO teachers (id, full_name, email, phone) VALUES
(1, 'ThS. Nguyễn Hoàng Nam', 'nam.nh@lingocenter.vn', '0912345601'),
(2, 'Cô Phạm Thu Thảo', 'thao.pt@lingocenter.vn', '0912345602'),
(3, 'ThS. Đặng Minh Tuấn', 'tuan.dm@lingocenter.vn', '0912345603'),
(4, 'ThS. Trần Quốc Huy', 'huy.tq@lingocenter.vn', '0912345604'),
(5, 'Cô Tanaka Yui', 'yui.tanaka@lingocenter.vn', '0912345605'),
(6, 'Thầy Kim Min-jun', 'minjun.kim@lingocenter.vn', '0912345606'),
(7, 'Cô Lưu Mỹ Linh', 'linh.lm@lingocenter.vn', '0912345607'),
(8, 'Thầy Lukas Weber', 'lukas.weber@lingocenter.vn', '0912345608');

INSERT INTO rooms (id, name, capacity, is_online) VALUES
(1, 'Phòng 302', 25, 0),
(2, 'Phòng 201', 20, 0),
(3, 'Phòng 204', 25, 0),
(4, 'Phòng 105', 25, 0),
(5, 'Phòng Lab 401', 20, 0),
(6, 'Online (Zoom)', 100, 1);

-- Mật khẩu: 12345678
INSERT INTO users (id, code, full_name, email, phone, password_hash, role, date_of_birth, is_active) VALUES
(1, 'HV202801', 'Nguyễn Minh Anh', 'minhanh@gmail.com', '0987650001', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1999-02-08', 1),
(2, 'HV202802', 'Trần Gia Bảo', 'hv202802@example.com', '0987650002', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2000-03-15', 1),
(3, 'HV202803', 'Lê Thu Hà', 'hv202803@example.com', '0987650003', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2001-04-22', 1),
(4, 'HV202804', 'Phạm Đức Huy', 'hv202804@example.com', '0987650004', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2002-05-01', 1),
(5, 'HV202805', 'Hoàng Ngọc Lan', 'hv202805@example.com', '0987650005', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2003-06-08', 1),
(6, 'HV202806', 'Vũ Quang Minh', 'hv202806@example.com', '0987650006', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2004-07-15', 1),
(7, 'HV202807', 'Đỗ Khánh Linh', 'hv202807@example.com', '0987650007', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2005-08-22', 1),
(8, 'HV202808', 'Bùi Tuấn Kiệt', 'hv202808@example.com', '0987650008', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1998-09-01', 1),
(9, 'HV202809', 'Ngô Phương Thảo', 'hv202809@example.com', '0987650009', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1999-10-08', 1),
(10, 'HV202810', 'Dương Hoàng Long', 'hv202810@example.com', '0987650010', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2000-11-15', 1),
(11, 'HV202811', 'Lý Bảo Ngọc', 'hv202811@example.com', '0987650011', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2001-12-22', 1),
(12, 'HV202812', 'Trịnh Văn Nam', 'hv202812@example.com', '0987650012', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2002-01-01', 1),
(13, 'HV202813', 'Đinh Thị Mai', 'hv202813@example.com', '0987650013', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2003-02-08', 1),
(14, 'HV202814', 'Phan Anh Tú', 'hv202814@example.com', '0987650014', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2004-03-15', 1),
(15, 'HV202815', 'Hồ Diệu Linh', 'hv202815@example.com', '0987650015', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2005-04-22', 1),
(16, 'HV202816', 'Tạ Minh Khôi', 'hv202816@example.com', '0987650016', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1998-05-01', 1),
(17, 'HV202817', 'Chu Hải Yến', 'hv202817@example.com', '0987650017', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1999-06-08', 1),
(18, 'HV202818', 'Lương Thành Đạt', 'hv202818@example.com', '0987650018', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2000-07-15', 1),
(19, 'HV202819', 'Mai Thanh Trúc', 'hv202819@example.com', '0987650019', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2001-08-22', 1),
(20, 'HV202820', 'Cao Nhật Minh', 'hv202820@example.com', '0987650020', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2002-09-01', 1),
(21, 'HV202821', 'Kiều Thu Trang', 'hv202821@example.com', '0987650021', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2003-10-08', 1),
(22, 'HV202822', 'Tô Đức Anh', 'hv202822@example.com', '0987650022', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2004-11-15', 1),
(23, 'HV202823', 'La Bích Phương', 'hv202823@example.com', '0987650023', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2005-12-22', 1),
(24, 'HV202824', 'Văn Quốc Bảo', 'hv202824@example.com', '0987650024', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1998-01-01', 1),
(25, 'HV202825', 'Đoàn Mỹ Duyên', 'hv202825@example.com', '0987650025', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1999-02-08', 1),
(26, 'HV202826', 'Lâm Gia Huy', 'hv202826@example.com', '0987650026', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2000-03-15', 1),
(27, 'HV202827', 'Quách Thùy Dung', 'hv202827@example.com', '0987650027', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2001-04-22', 1),
(28, 'HV202828', 'Hà Trung Kiên', 'hv202828@example.com', '0987650028', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2002-05-01', 1),
(29, 'HV202829', 'Thái Ngọc Hân', 'hv202829@example.com', '0987650029', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2003-06-08', 1),
(30, 'HV202830', 'Nghiêm Văn Hùng', 'hv202830@example.com', '0987650030', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2004-07-15', 1),
(31, 'HV202831', 'Âu Minh Châu', 'hv202831@example.com', '0987650031', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2005-08-22', 1),
(32, 'HV202832', 'Triệu Hoàng Phúc', 'hv202832@example.com', '0987650032', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1998-09-01', 1),
(33, 'HV202833', 'Giang Thảo My', 'hv202833@example.com', '0987650033', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '1999-10-08', 1),
(34, 'HV202834', 'Khúc Đình Phong', 'hv202834@example.com', '0987650034', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2000-11-15', 1),
(35, 'HV202835', 'Lục Thanh Tâm', 'hv202835@example.com', '0987650035', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STUDENT', '2001-12-22', 1),
(36, 'NV202604', 'Lê Hoàng Bảo', 'staff1@gmail.com', '0901234604', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STAFF', NULL, 1),
(37, 'NV202605', 'Phạm Thị Hương', 'huong.pt@lingocenter.vn', '0901234605', '$2a$10$p8n4Wt/xzkVURI/pOsMSE.P2JJLmIogVw7IAWGXOvzrKivou2SbHW', 'STAFF', NULL, 1);

INSERT INTO courses (id, code, name, level_id, total_sessions, duration_months, format, default_max_students, fee, description) VALUES
(1, 'ENG-IELTS-65', 'Luyện thi IELTS Intensive 6.5', 3, 24, 2, 'OFFLINE', 25, 4500000, 'Lộ trình 24 buổi tập trung 4 kỹ năng, chữa bài Writing và Speaking 1-1 hằng tuần. Cam kết đầu ra IELTS 6.5, học lại miễn phí nếu không đạt.'),
(2, 'ENG-TOEIC-650', 'Luyện thi TOEIC 650+', 2, 30, 4, 'HYBRID', 25, 3200000, 'Luyện đề Listening & Reading theo format mới, 4 bài thi thử có chấm điểm. Phù hợp sinh viên cần chuẩn đầu ra.'),
(3, 'ENG-COMM-01', 'Tiếng Anh Giao tiếp Công sở & Thuyết trình', 1, 20, 3, 'ONLINE', 20, 2800000, 'Tình huống email, họp, thuyết trình và phỏng vấn bằng tiếng Anh; lớp nhỏ, tăng thời lượng nói.'),
(4, 'JPN-N4', 'Tiếng Nhật N4 Nền tảng', 5, 36, 3, 'OFFLINE', 20, 3600000, 'Củng cố ngữ pháp, 300 Kanji và nghe hiểu cơ bản, chuẩn bị thi JLPT N4.'),
(5, 'JPN-N3', 'Luyện thi JLPT N3 Chuyên sâu', 6, 36, 3, 'OFFLINE', 20, 4200000, 'Hệ thống ngữ pháp và từ vựng N3, luyện đọc hiểu đoạn dài và 3 đề thi thử JLPT.'),
(6, 'KOR-TOPIK2', 'Luyện thi TOPIK II', 9, 40, 3, 'HYBRID', 20, 4800000, 'Luyện viết câu 51-54, đọc và nghe TOPIK II; yêu cầu đầu vào đã đạt TOPIK I.'),
(7, 'CHN-HSK3', 'Tiếng Trung HSK 3', 11, 30, 4, 'OFFLINE', 18, 3500000, '600 từ vựng HSK 3, luyện phát âm chuẩn và hội thoại theo chủ đề đời sống.'),
(8, 'GER-A2', 'Tiếng Đức A2 (Goethe)', 14, 48, 4, 'OFFLINE', 15, 6500000, 'Chương trình theo khung Goethe-Zertifikat A2, phù hợp học viên chuẩn bị du học nghề Đức.'),
(9, 'JPN-N2', 'Luyện thi JLPT N2', 7, 40, 4, 'ONLINE', 15, 5200000, 'Đọc hiểu văn bản dài, ngữ pháp N2 nâng cao và chiến thuật làm bài thi JLPT N2.');

-- Ghi chú các lớp:
--   IELTS-K13-02, JLPT-N3-K08 : đang học (đã qua khai giảng -> không được hủy)
--   IELTS-K14-02              : 24/25 + 2 đơn chờ  -> test duyệt đơn 1 OK, đơn 2 bị chặn
--   IELTS-K14-03              : 25/25 đã đầy, học T7 - CN
--   COMM-K05-01               : 12/20 còn nhiều chỗ, phòng Online
--   TOEIC-K10-01              : đã kết thúc (đơn COMPLETED)
--   JLPT-N2-K06-01            : ngừng nhận đăng ký (khóa JPN-N2 "Tạm hết lớp")
-- Dữ liệu mẫu KHÔNG có lớp trùng lịch. Để test cảnh báo trùng lịch, thử tạo lớp mới:
--   ThS. Nguyễn Hoàng Nam, T2-T4-T6 18:30-20:30, khai giảng 21/12/2026 -> trùng giảng viên với IELTS-K14-01
--   Phòng 302, T4 19:00-21:00, khai giảng 21/12/2026                  -> trùng phòng với IELTS-K14-01
INSERT INTO classes (id, code, course_id, teacher_id, room_id, start_date, end_date, max_students, confirmed_count, is_open, version) VALUES
(1, 'IELTS-K13-02', 1, 3, 3, '2026-11-16', '2027-01-08', 25, 0, 0, 0),
(2, 'IELTS-K14-01', 1, 1, 1, '2026-12-16', '2027-02-08', 25, 0, 1, 0),
(3, 'IELTS-K14-02', 1, 2, 3, '2026-12-19', '2027-02-11', 25, 0, 1, 0),
(4, 'IELTS-K14-03', 1, 3, 4, '2026-12-19', '2027-03-07', 25, 0, 1, 0),
(5, 'TOEIC-K10-01', 2, 4, 2, '2026-08-04', '2026-11-12', 25, 0, 0, 0),
(6, 'TOEIC-K11-01', 2, 4, 5, '2027-01-05', '2027-04-15', 25, 0, 1, 0),
(7, 'COMM-K05-01', 3, 2, 6, '2026-12-21', '2027-02-24', 20, 0, 1, 0),
(8, 'JLPT-N3-K08', 5, 5, 2, '2026-12-01', '2027-02-20', 20, 0, 0, 0),
(9, 'JLPT-N4-K12', 4, 5, 2, '2027-01-04', '2027-03-26', 20, 0, 1, 0),
(10, 'TOPIK2-K05-01', 6, 6, 4, '2026-12-21', '2027-03-22', 20, 0, 1, 0),
(11, 'HSK3-K03-01', 7, 7, 3, '2026-12-26', '2027-04-04', 18, 0, 1, 0),
(12, 'GER-A2-K02-01', 8, 8, 5, '2027-01-11', '2027-04-30', 15, 0, 1, 0),
(13, 'JLPT-N2-K06-01', 9, 5, 6, '2026-12-19', '2027-05-02', 15, 0, 0, 0);

INSERT INTO class_schedules (id, class_id, day_of_week, start_time, end_time) VALUES
(1, 1, 2, '18:30:00', '20:30:00'),
(2, 1, 4, '18:30:00', '20:30:00'),
(3, 1, 6, '18:30:00', '20:30:00'),
(4, 2, 2, '18:30:00', '20:30:00'),
(5, 2, 4, '18:30:00', '20:30:00'),
(6, 2, 6, '18:30:00', '20:30:00'),
(7, 3, 3, '19:00:00', '21:00:00'),
(8, 3, 5, '19:00:00', '21:00:00'),
(9, 3, 7, '19:00:00', '21:00:00'),
(10, 4, 7, '08:30:00', '11:30:00'),
(11, 4, 8, '08:30:00', '11:30:00'),
(12, 5, 3, '18:30:00', '20:30:00'),
(13, 5, 5, '18:30:00', '20:30:00'),
(14, 6, 3, '18:30:00', '20:30:00'),
(15, 6, 5, '18:30:00', '20:30:00'),
(16, 7, 2, '20:00:00', '21:30:00'),
(17, 7, 4, '20:00:00', '21:30:00'),
(18, 8, 3, '19:00:00', '21:00:00'),
(19, 8, 5, '19:00:00', '21:00:00'),
(20, 8, 7, '19:00:00', '21:00:00'),
(21, 9, 2, '18:00:00', '20:00:00'),
(22, 9, 4, '18:00:00', '20:00:00'),
(23, 9, 6, '18:00:00', '20:00:00'),
(24, 10, 2, '19:00:00', '21:00:00'),
(25, 10, 4, '19:00:00', '21:00:00'),
(26, 10, 6, '19:00:00', '21:00:00'),
(27, 11, 7, '14:00:00', '16:30:00'),
(28, 11, 8, '14:00:00', '16:30:00'),
(29, 12, 2, '18:30:00', '20:30:00'),
(30, 12, 4, '18:30:00', '20:30:00'),
(31, 12, 6, '18:30:00', '20:30:00'),
(32, 13, 7, '09:00:00', '11:00:00'),
(33, 13, 8, '09:00:00', '11:00:00');

INSERT INTO registrations (id, code, student_id, class_id, status, reject_reason, registered_at, processed_by, processed_at, cancelled_at, version) VALUES
(1, 'DK-20261108-CLRBD', 1, 1, 'CONFIRMED', NULL, '2026-11-08 08:33:00', 36, '2026-11-09 09:33:00', NULL, 0),
(2, 'DK-20261125-RHX7Y', 1, 8, 'CONFIRMED', NULL, '2026-11-25 21:44:00', 36, '2026-11-26 10:44:00', NULL, 0),
(3, 'DK-20261204-QPYWQ', 1, 12, 'CONFIRMED', NULL, '2026-12-04 14:16:00', 36, '2026-12-05 03:16:00', NULL, 0),
(4, 'DK-20261203-4Q749', 1, 11, 'PENDING', NULL, '2026-12-03 22:46:00', NULL, NULL, NULL, 0),
(5, 'DK-20260731-Z6W63', 1, 5, 'COMPLETED', NULL, '2026-07-31 15:36:00', 36, '2026-08-01 18:36:00', NULL, 0),
(6, 'DK-20261210-BNJMB', 1, 7, 'CANCELLED', NULL, '2026-12-10 15:53:00', NULL, NULL, '2026-12-11 15:53:00', 0),
(7, 'DK-20261203-GH3DE', 1, 10, 'REJECTED', 'Chưa đạt yêu cầu đầu vào TOPIK I', '2026-12-03 16:31:00', 36, '2026-12-03 22:31:00', NULL, 0),
(8, 'DK-20261031-U3QMY', 2, 1, 'CONFIRMED', NULL, '2026-10-31 19:53:00', 36, '2026-11-01 14:53:00', NULL, 0),
(9, 'DK-20261112-LW28X', 3, 1, 'CONFIRMED', NULL, '2026-11-12 11:19:00', 37, '2026-11-12 22:19:00', NULL, 0),
(10, 'DK-20261031-T8KH9', 4, 1, 'CONFIRMED', NULL, '2026-10-31 20:04:00', 36, '2026-11-01 22:04:00', NULL, 0),
(11, 'DK-20261102-SFUEC', 5, 1, 'CONFIRMED', NULL, '2026-11-02 14:00:00', 37, '2026-11-03 18:00:00', NULL, 0),
(12, 'DK-20261031-L989C', 6, 1, 'CONFIRMED', NULL, '2026-10-31 22:03:00', 36, '2026-11-01 08:03:00', NULL, 0),
(13, 'DK-20261029-F7Q6S', 7, 1, 'CONFIRMED', NULL, '2026-10-29 08:30:00', 37, '2026-10-30 12:30:00', NULL, 0),
(14, 'DK-20261112-X25YD', 8, 1, 'CONFIRMED', NULL, '2026-11-12 17:00:00', 36, '2026-11-12 20:00:00', NULL, 0),
(15, 'DK-20261026-6VB52', 9, 1, 'CONFIRMED', NULL, '2026-10-26 22:45:00', 37, '2026-10-27 09:45:00', NULL, 0),
(16, 'DK-20261114-2AKSR', 10, 1, 'CONFIRMED', NULL, '2026-11-14 22:42:00', 36, '2026-11-15 11:42:00', NULL, 0),
(17, 'DK-20261030-RW9WA', 11, 1, 'CONFIRMED', NULL, '2026-10-30 16:21:00', 37, '2026-10-31 04:21:00', NULL, 0),
(18, 'DK-20261026-XDMG3', 12, 1, 'CONFIRMED', NULL, '2026-10-26 13:44:00', 36, '2026-10-26 22:44:00', NULL, 0),
(19, 'DK-20261104-JXGWX', 13, 1, 'CONFIRMED', NULL, '2026-11-04 21:57:00', 37, '2026-11-06 02:57:00', NULL, 0),
(20, 'DK-20261031-8H3AG', 14, 1, 'CONFIRMED', NULL, '2026-10-31 19:39:00', 36, '2026-11-01 14:39:00', NULL, 0),
(21, 'DK-20261110-LNWZ3', 15, 1, 'CONFIRMED', NULL, '2026-11-10 19:41:00', 37, '2026-11-11 11:41:00', NULL, 0),
(22, 'DK-20261107-H7LX7', 16, 1, 'CONFIRMED', NULL, '2026-11-07 16:41:00', 36, '2026-11-08 10:41:00', NULL, 0),
(23, 'DK-20261026-BTXJT', 17, 1, 'CONFIRMED', NULL, '2026-10-26 17:42:00', 37, '2026-10-27 08:42:00', NULL, 0),
(24, 'DK-20261103-PGESP', 18, 1, 'CONFIRMED', NULL, '2026-11-03 10:03:00', 36, '2026-11-04 02:03:00', NULL, 0),
(25, 'DK-20261210-6LQWL', 9, 2, 'CONFIRMED', NULL, '2026-12-10 20:56:00', 37, '2026-12-11 21:56:00', NULL, 0),
(26, 'DK-20261123-Z4Q4L', 10, 2, 'CONFIRMED', NULL, '2026-11-23 21:56:00', 36, '2026-11-24 00:56:00', NULL, 0),
(27, 'DK-20261201-M8877', 11, 2, 'CONFIRMED', NULL, '2026-12-01 20:36:00', 37, '2026-12-02 02:36:00', NULL, 0),
(28, 'DK-20261123-5T6RB', 12, 2, 'CONFIRMED', NULL, '2026-11-23 10:27:00', 36, '2026-11-23 14:27:00', NULL, 0),
(29, 'DK-20261128-LCA76', 13, 2, 'CONFIRMED', NULL, '2026-11-28 13:25:00', 37, '2026-11-29 19:25:00', NULL, 0),
(30, 'DK-20261212-7S276', 14, 2, 'CONFIRMED', NULL, '2026-12-12 13:28:00', 36, '2026-12-13 19:28:00', NULL, 0),
(31, 'DK-20261130-HLW68', 15, 2, 'CONFIRMED', NULL, '2026-11-30 19:40:00', 37, '2026-12-01 13:40:00', NULL, 0),
(32, 'DK-20261202-FPQL3', 16, 2, 'CONFIRMED', NULL, '2026-12-02 19:36:00', 36, '2026-12-03 11:36:00', NULL, 0),
(33, 'DK-20261209-XW6SM', 17, 2, 'CONFIRMED', NULL, '2026-12-09 19:25:00', 37, '2026-12-10 18:25:00', NULL, 0),
(34, 'DK-20261204-VQTLS', 18, 2, 'CONFIRMED', NULL, '2026-12-04 22:26:00', 36, '2026-12-05 03:26:00', NULL, 0),
(35, 'DK-20261203-RK8HR', 19, 2, 'CONFIRMED', NULL, '2026-12-03 10:28:00', 37, '2026-12-04 09:28:00', NULL, 0),
(36, 'DK-20261206-U4838', 20, 2, 'CONFIRMED', NULL, '2026-12-06 14:27:00', 36, '2026-12-06 23:27:00', NULL, 0),
(37, 'DK-20261205-YX2XX', 21, 2, 'CONFIRMED', NULL, '2026-12-05 13:51:00', 37, '2026-12-06 03:51:00', NULL, 0),
(38, 'DK-20261209-QQEMV', 22, 2, 'CONFIRMED', NULL, '2026-12-09 20:08:00', 36, '2026-12-10 13:08:00', NULL, 0),
(39, 'DK-20261204-S9MR9', 23, 2, 'CONFIRMED', NULL, '2026-12-04 11:15:00', 37, '2026-12-05 04:15:00', NULL, 0),
(40, 'DK-20261201-PXHCS', 24, 2, 'CONFIRMED', NULL, '2026-12-01 10:56:00', 36, '2026-12-02 04:56:00', NULL, 0),
(41, 'DK-20261211-3XUWW', 25, 2, 'CONFIRMED', NULL, '2026-12-11 11:02:00', 37, '2026-12-12 00:02:00', NULL, 0),
(42, 'DK-20261201-2A8Q4', 26, 2, 'CONFIRMED', NULL, '2026-12-01 14:41:00', 36, '2026-12-02 09:41:00', NULL, 0),
(43, 'DK-20261210-5JHDF', 27, 2, 'CONFIRMED', NULL, '2026-12-10 18:58:00', 37, '2026-12-11 01:58:00', NULL, 0),
(44, 'DK-20261211-5YKNY', 28, 2, 'CONFIRMED', NULL, '2026-12-11 18:24:00', 36, '2026-12-12 19:24:00', NULL, 0),
(45, 'DK-20261210-YSD6B', 29, 2, 'PENDING', NULL, '2026-12-10 10:03:00', NULL, NULL, NULL, 0),
(46, 'DK-20261208-68QKL', 30, 2, 'PENDING', NULL, '2026-12-08 08:37:00', NULL, NULL, NULL, 0),
(47, 'DK-20261126-Q5X9D', 16, 3, 'CONFIRMED', NULL, '2026-11-26 17:24:00', 36, '2026-11-27 02:24:00', NULL, 0),
(48, 'DK-20261209-M3UWG', 17, 3, 'CONFIRMED', NULL, '2026-12-09 20:51:00', 37, '2026-12-10 15:51:00', NULL, 0),
(49, 'DK-20261204-RS6K3', 18, 3, 'CONFIRMED', NULL, '2026-12-04 10:33:00', 36, '2026-12-04 12:33:00', NULL, 0),
(50, 'DK-20261203-2QD9Y', 19, 3, 'CONFIRMED', NULL, '2026-12-03 18:04:00', 37, '2026-12-04 15:04:00', NULL, 0),
(51, 'DK-20261207-HGUZM', 20, 3, 'CONFIRMED', NULL, '2026-12-07 10:58:00', 36, '2026-12-07 18:58:00', NULL, 0),
(52, 'DK-20261205-U5J8R', 21, 3, 'CONFIRMED', NULL, '2026-12-05 10:56:00', 37, '2026-12-06 06:56:00', NULL, 0),
(53, 'DK-20261212-CZ5F8', 22, 3, 'CONFIRMED', NULL, '2026-12-12 10:33:00', 36, '2026-12-13 08:33:00', NULL, 0),
(54, 'DK-20261202-ZD7D9', 23, 3, 'CONFIRMED', NULL, '2026-12-02 17:10:00', 37, '2026-12-03 15:10:00', NULL, 0),
(55, 'DK-20261202-R3Z63', 24, 3, 'CONFIRMED', NULL, '2026-12-02 17:38:00', 36, '2026-12-03 00:38:00', NULL, 0),
(56, 'DK-20261201-TRHGE', 25, 3, 'CONFIRMED', NULL, '2026-12-01 14:04:00', 37, '2026-12-01 20:04:00', NULL, 0),
(57, 'DK-20261206-E5YPC', 26, 3, 'CONFIRMED', NULL, '2026-12-06 14:13:00', 36, '2026-12-07 02:13:00', NULL, 0),
(58, 'DK-20261130-4BBAK', 27, 3, 'CONFIRMED', NULL, '2026-11-30 19:12:00', 37, '2026-12-01 10:12:00', NULL, 0),
(59, 'DK-20261210-M47CH', 28, 3, 'CONFIRMED', NULL, '2026-12-10 09:30:00', 36, '2026-12-10 21:30:00', NULL, 0),
(60, 'DK-20261209-BJ9UV', 29, 3, 'CONFIRMED', NULL, '2026-12-09 14:09:00', 37, '2026-12-10 17:09:00', NULL, 0),
(61, 'DK-20261125-7REKV', 30, 3, 'CONFIRMED', NULL, '2026-11-25 12:20:00', 36, '2026-11-26 01:20:00', NULL, 0),
(62, 'DK-20261130-95TMV', 31, 3, 'CONFIRMED', NULL, '2026-11-30 13:34:00', 37, '2026-12-01 18:34:00', NULL, 0),
(63, 'DK-20261128-Z2Q3Z', 32, 3, 'CONFIRMED', NULL, '2026-11-28 12:14:00', 36, '2026-11-28 14:14:00', NULL, 0),
(64, 'DK-20261204-EZCVQ', 33, 3, 'CONFIRMED', NULL, '2026-12-04 09:00:00', 37, '2026-12-04 17:00:00', NULL, 0),
(65, 'DK-20261203-KJDWN', 34, 3, 'CONFIRMED', NULL, '2026-12-03 08:00:00', 36, '2026-12-03 15:00:00', NULL, 0),
(66, 'DK-20261202-KDQBM', 35, 3, 'CONFIRMED', NULL, '2026-12-02 09:43:00', 37, '2026-12-02 19:43:00', NULL, 0),
(67, 'DK-20261209-PN5UJ', 2, 3, 'CONFIRMED', NULL, '2026-12-09 17:16:00', 36, '2026-12-10 23:16:00', NULL, 0),
(68, 'DK-20261126-AWDJA', 3, 3, 'CONFIRMED', NULL, '2026-11-26 11:09:00', 37, '2026-11-27 08:09:00', NULL, 0),
(69, 'DK-20261125-FWJPZ', 4, 3, 'CONFIRMED', NULL, '2026-11-25 12:09:00', 36, '2026-11-26 17:09:00', NULL, 0),
(70, 'DK-20261209-EDLRT', 5, 3, 'CONFIRMED', NULL, '2026-12-09 14:10:00', 37, '2026-12-10 20:10:00', NULL, 0),
(71, 'DK-20261124-NWLDD', 6, 3, 'PENDING', NULL, '2026-11-24 16:11:00', NULL, NULL, NULL, 0),
(72, 'DK-20261129-M29E7', 7, 3, 'PENDING', NULL, '2026-11-29 09:51:00', NULL, NULL, NULL, 0),
(73, 'DK-20261205-QQ2JV', 23, 4, 'CONFIRMED', NULL, '2026-12-05 19:30:00', 37, '2026-12-06 07:30:00', NULL, 0),
(74, 'DK-20261204-TR9Z9', 24, 4, 'CONFIRMED', NULL, '2026-12-04 17:07:00', 36, '2026-12-05 04:07:00', NULL, 0),
(75, 'DK-20261201-8796N', 25, 4, 'CONFIRMED', NULL, '2026-12-01 22:27:00', 37, '2026-12-03 02:27:00', NULL, 0),
(76, 'DK-20261206-6YSUX', 26, 4, 'CONFIRMED', NULL, '2026-12-06 16:21:00', 36, '2026-12-07 13:21:00', NULL, 0),
(77, 'DK-20261210-7SK7E', 27, 4, 'CONFIRMED', NULL, '2026-12-10 13:27:00', 37, '2026-12-11 04:27:00', NULL, 0),
(78, 'DK-20261208-C6QS8', 28, 4, 'CONFIRMED', NULL, '2026-12-08 08:25:00', 36, '2026-12-08 21:25:00', NULL, 0),
(79, 'DK-20261129-7WQRF', 29, 4, 'CONFIRMED', NULL, '2026-11-29 21:12:00', 37, '2026-12-01 02:12:00', NULL, 0),
(80, 'DK-20261208-PWX3C', 30, 4, 'CONFIRMED', NULL, '2026-12-08 18:47:00', 36, '2026-12-09 21:47:00', NULL, 0),
(81, 'DK-20261207-G8WM7', 31, 4, 'CONFIRMED', NULL, '2026-12-07 16:59:00', 37, '2026-12-08 09:59:00', NULL, 0),
(82, 'DK-20261212-QJT4R', 32, 4, 'CONFIRMED', NULL, '2026-12-12 18:55:00', 36, '2026-12-12 20:55:00', NULL, 0),
(83, 'DK-20261123-SEMJ4', 33, 4, 'CONFIRMED', NULL, '2026-11-23 10:42:00', 37, '2026-11-24 15:42:00', NULL, 0),
(84, 'DK-20261208-B2WRB', 34, 4, 'CONFIRMED', NULL, '2026-12-08 09:57:00', 36, '2026-12-09 04:57:00', NULL, 0),
(85, 'DK-20261212-DC57J', 35, 4, 'CONFIRMED', NULL, '2026-12-12 15:53:00', 37, '2026-12-13 09:53:00', NULL, 0),
(86, 'DK-20261127-TVTEE', 2, 4, 'CONFIRMED', NULL, '2026-11-27 13:43:00', 36, '2026-11-28 09:43:00', NULL, 0),
(87, 'DK-20261211-RECTE', 3, 4, 'CONFIRMED', NULL, '2026-12-11 12:38:00', 37, '2026-12-11 16:38:00', NULL, 0),
(88, 'DK-20261212-MQ8TL', 4, 4, 'CONFIRMED', NULL, '2026-12-12 12:28:00', 36, '2026-12-13 14:28:00', NULL, 0),
(89, 'DK-20261201-2JQQM', 5, 4, 'CONFIRMED', NULL, '2026-12-01 17:05:00', 37, '2026-12-02 23:05:00', NULL, 0),
(90, 'DK-20261204-G39VT', 6, 4, 'CONFIRMED', NULL, '2026-12-04 13:25:00', 36, '2026-12-04 23:25:00', NULL, 0),
(91, 'DK-20261210-55MP3', 7, 4, 'CONFIRMED', NULL, '2026-12-10 13:16:00', 37, '2026-12-10 18:16:00', NULL, 0),
(92, 'DK-20261124-JUX5V', 8, 4, 'CONFIRMED', NULL, '2026-11-24 10:13:00', 36, '2026-11-25 13:13:00', NULL, 0),
(93, 'DK-20261126-3QTB7', 9, 4, 'CONFIRMED', NULL, '2026-11-26 08:50:00', 37, '2026-11-27 00:50:00', NULL, 0),
(94, 'DK-20261126-AA74E', 10, 4, 'CONFIRMED', NULL, '2026-11-26 17:34:00', 36, '2026-11-27 16:34:00', NULL, 0),
(95, 'DK-20261127-MDK67', 11, 4, 'CONFIRMED', NULL, '2026-11-27 11:49:00', 37, '2026-11-27 13:49:00', NULL, 0),
(96, 'DK-20261206-ZB8NP', 12, 4, 'CONFIRMED', NULL, '2026-12-06 21:07:00', 36, '2026-12-07 16:07:00', NULL, 0),
(97, 'DK-20261211-5NDDQ', 13, 4, 'CONFIRMED', NULL, '2026-12-11 13:13:00', 37, '2026-12-12 15:13:00', NULL, 0),
(98, 'DK-20260720-5NTR6', 30, 5, 'COMPLETED', NULL, '2026-07-20 10:08:00', 36, '2026-07-20 18:08:00', NULL, 0),
(99, 'DK-20260717-2ACSU', 31, 5, 'COMPLETED', NULL, '2026-07-17 10:05:00', 37, '2026-07-17 12:05:00', NULL, 0),
(100, 'DK-20260716-F9XJ5', 32, 5, 'COMPLETED', NULL, '2026-07-16 11:32:00', 36, '2026-07-16 16:32:00', NULL, 0),
(101, 'DK-20260716-CH92Q', 33, 5, 'COMPLETED', NULL, '2026-07-16 16:58:00', 37, '2026-07-17 05:58:00', NULL, 0),
(102, 'DK-20260728-9FQK9', 34, 5, 'COMPLETED', NULL, '2026-07-28 15:29:00', 36, '2026-07-29 09:29:00', NULL, 0),
(103, 'DK-20260719-YJMWG', 35, 5, 'COMPLETED', NULL, '2026-07-19 16:15:00', 37, '2026-07-20 00:15:00', NULL, 0),
(104, 'DK-20260718-7Q238', 2, 5, 'COMPLETED', NULL, '2026-07-18 15:48:00', 36, '2026-07-19 14:48:00', NULL, 0),
(105, 'DK-20260730-2HXX3', 3, 5, 'COMPLETED', NULL, '2026-07-30 15:18:00', 37, '2026-07-30 17:18:00', NULL, 0),
(106, 'DK-20260721-GDCAV', 4, 5, 'COMPLETED', NULL, '2026-07-21 20:49:00', 36, '2026-07-22 20:49:00', NULL, 0),
(107, 'DK-20260725-4MNSC', 5, 5, 'COMPLETED', NULL, '2026-07-25 20:41:00', 37, '2026-07-26 22:41:00', NULL, 0),
(108, 'DK-20260726-F6UBJ', 6, 5, 'COMPLETED', NULL, '2026-07-26 22:30:00', 36, '2026-07-27 11:30:00', NULL, 0),
(109, 'DK-20260726-FXVPN', 7, 5, 'COMPLETED', NULL, '2026-07-26 12:08:00', 37, '2026-07-27 01:08:00', NULL, 0),
(110, 'DK-20260721-TBCQE', 8, 5, 'COMPLETED', NULL, '2026-07-21 10:28:00', 36, '2026-07-22 14:28:00', NULL, 0),
(111, 'DK-20260725-5DV6M', 9, 5, 'COMPLETED', NULL, '2026-07-25 13:44:00', 37, '2026-07-25 18:44:00', NULL, 0),
(112, 'DK-20260725-YHTSQ', 10, 5, 'COMPLETED', NULL, '2026-07-25 11:14:00', 36, '2026-07-26 12:14:00', NULL, 0),
(113, 'DK-20260717-5XEVN', 11, 5, 'COMPLETED', NULL, '2026-07-17 13:38:00', 37, '2026-07-18 03:38:00', NULL, 0),
(114, 'DK-20260801-GAWJM', 12, 5, 'COMPLETED', NULL, '2026-08-01 13:56:00', 36, '2026-08-01 23:56:00', NULL, 0),
(115, 'DK-20260722-ATFJH', 13, 5, 'COMPLETED', NULL, '2026-07-22 19:08:00', 37, '2026-07-23 01:08:00', NULL, 0),
(116, 'DK-20260723-5UF94', 14, 5, 'COMPLETED', NULL, '2026-07-23 20:09:00', 36, '2026-07-24 15:09:00', NULL, 0),
(117, 'DK-20260718-CCJSK', 15, 5, 'COMPLETED', NULL, '2026-07-18 19:34:00', 37, '2026-07-19 14:34:00', NULL, 0),
(118, 'DK-20260724-68M9Y', 16, 5, 'COMPLETED', NULL, '2026-07-24 10:35:00', 36, '2026-07-25 06:35:00', NULL, 0),
(119, 'DK-20261126-HP9JQ', 3, 6, 'CONFIRMED', NULL, '2026-11-26 16:22:00', 37, '2026-11-27 07:22:00', NULL, 0),
(120, 'DK-20261208-DH5JW', 4, 6, 'CONFIRMED', NULL, '2026-12-08 20:35:00', 36, '2026-12-09 04:35:00', NULL, 0),
(121, 'DK-20261202-KBNUL', 5, 6, 'CONFIRMED', NULL, '2026-12-02 17:14:00', 37, '2026-12-03 04:14:00', NULL, 0),
(122, 'DK-20261206-F886C', 6, 6, 'CONFIRMED', NULL, '2026-12-06 10:14:00', 36, '2026-12-06 19:14:00', NULL, 0),
(123, 'DK-20261201-TVQWC', 7, 6, 'CONFIRMED', NULL, '2026-12-01 10:52:00', 37, '2026-12-01 12:52:00', NULL, 0),
(124, 'DK-20261206-7J2TS', 8, 6, 'CONFIRMED', NULL, '2026-12-06 18:21:00', 36, '2026-12-07 10:21:00', NULL, 0),
(125, 'DK-20261212-KLTA6', 9, 6, 'PENDING', NULL, '2026-12-12 13:04:00', NULL, NULL, NULL, 0),
(126, 'DK-20261130-9FFAW', 10, 7, 'CONFIRMED', NULL, '2026-11-30 21:04:00', 36, '2026-12-01 02:04:00', NULL, 0),
(127, 'DK-20261205-SSH53', 11, 7, 'CONFIRMED', NULL, '2026-12-05 09:17:00', 37, '2026-12-05 14:17:00', NULL, 0),
(128, 'DK-20261125-SC8MY', 12, 7, 'CONFIRMED', NULL, '2026-11-25 19:03:00', 36, '2026-11-26 02:03:00', NULL, 0),
(129, 'DK-20261201-984G8', 13, 7, 'CONFIRMED', NULL, '2026-12-01 14:17:00', 37, '2026-12-02 18:17:00', NULL, 0),
(130, 'DK-20261126-HAL8C', 14, 7, 'CONFIRMED', NULL, '2026-11-26 11:48:00', 36, '2026-11-27 05:48:00', NULL, 0),
(131, 'DK-20261204-NS83T', 15, 7, 'CONFIRMED', NULL, '2026-12-04 20:46:00', 37, '2026-12-05 21:46:00', NULL, 0),
(132, 'DK-20261123-8QQP7', 16, 7, 'CONFIRMED', NULL, '2026-11-23 11:26:00', 36, '2026-11-23 22:26:00', NULL, 0),
(133, 'DK-20261204-NTPKU', 17, 7, 'CONFIRMED', NULL, '2026-12-04 08:41:00', 37, '2026-12-05 06:41:00', NULL, 0),
(134, 'DK-20261209-NSUSN', 18, 7, 'CONFIRMED', NULL, '2026-12-09 14:41:00', 36, '2026-12-10 19:41:00', NULL, 0),
(135, 'DK-20261202-MZZNT', 19, 7, 'CONFIRMED', NULL, '2026-12-02 16:05:00', 37, '2026-12-03 13:05:00', NULL, 0),
(136, 'DK-20261126-MVA7Q', 20, 7, 'CONFIRMED', NULL, '2026-11-26 09:33:00', 36, '2026-11-27 00:33:00', NULL, 0),
(137, 'DK-20261202-Y6RTK', 21, 7, 'CONFIRMED', NULL, '2026-12-02 11:26:00', 37, '2026-12-02 20:26:00', NULL, 0),
(138, 'DK-20261210-DZZP2', 22, 7, 'PENDING', NULL, '2026-12-10 20:04:00', NULL, NULL, NULL, 0),
(139, 'DK-20261113-SWCG8', 17, 8, 'CONFIRMED', NULL, '2026-11-13 12:59:00', 37, '2026-11-13 21:59:00', NULL, 0),
(140, 'DK-20261129-SNLVH', 18, 8, 'CONFIRMED', NULL, '2026-11-29 20:37:00', 36, '2026-11-30 04:37:00', NULL, 0),
(141, 'DK-20261114-9EDLC', 19, 8, 'CONFIRMED', NULL, '2026-11-14 13:27:00', 37, '2026-11-14 21:27:00', NULL, 0),
(142, 'DK-20261122-66ZD7', 20, 8, 'CONFIRMED', NULL, '2026-11-22 08:02:00', 36, '2026-11-22 23:02:00', NULL, 0),
(143, 'DK-20261118-3G8ST', 21, 8, 'CONFIRMED', NULL, '2026-11-18 15:00:00', 37, '2026-11-19 20:00:00', NULL, 0),
(144, 'DK-20261118-YWFRE', 22, 8, 'CONFIRMED', NULL, '2026-11-18 11:52:00', 36, '2026-11-19 08:52:00', NULL, 0),
(145, 'DK-20261124-SNV3S', 23, 8, 'CONFIRMED', NULL, '2026-11-24 12:56:00', 37, '2026-11-25 16:56:00', NULL, 0),
(146, 'DK-20261122-AXB4E', 24, 8, 'CONFIRMED', NULL, '2026-11-22 18:14:00', 36, '2026-11-24 00:14:00', NULL, 0),
(147, 'DK-20261118-YTFCT', 25, 8, 'CONFIRMED', NULL, '2026-11-18 12:02:00', 37, '2026-11-18 20:02:00', NULL, 0),
(148, 'DK-20261124-37V5C', 26, 8, 'CONFIRMED', NULL, '2026-11-24 22:28:00', 36, '2026-11-26 04:28:00', NULL, 0),
(149, 'DK-20261116-TG7WK', 27, 8, 'CONFIRMED', NULL, '2026-11-16 20:16:00', 37, '2026-11-17 14:16:00', NULL, 0),
(150, 'DK-20261127-4A6GR', 28, 8, 'CONFIRMED', NULL, '2026-11-27 14:56:00', 36, '2026-11-27 21:56:00', NULL, 0),
(151, 'DK-20261118-AJ37V', 29, 8, 'CONFIRMED', NULL, '2026-11-18 22:25:00', 37, '2026-11-19 01:25:00', NULL, 0),
(152, 'DK-20261128-AK75X', 30, 8, 'CONFIRMED', NULL, '2026-11-28 22:17:00', 36, '2026-11-29 20:17:00', NULL, 0),
(153, 'DK-20261202-A7DJ5', 24, 9, 'CONFIRMED', NULL, '2026-12-02 13:21:00', 36, '2026-12-02 17:21:00', NULL, 0),
(154, 'DK-20261206-83VAY', 25, 9, 'CONFIRMED', NULL, '2026-12-06 15:22:00', 37, '2026-12-07 12:22:00', NULL, 0),
(155, 'DK-20261211-WA53Y', 26, 9, 'CONFIRMED', NULL, '2026-12-11 16:36:00', 36, '2026-12-12 15:36:00', NULL, 0),
(156, 'DK-20261210-HH3ZK', 27, 9, 'PENDING', NULL, '2026-12-10 13:00:00', NULL, NULL, NULL, 0),
(157, 'DK-20261123-U9PME', 31, 10, 'CONFIRMED', NULL, '2026-11-23 12:03:00', 37, '2026-11-23 14:03:00', NULL, 0),
(158, 'DK-20261130-MSRH2', 32, 10, 'CONFIRMED', NULL, '2026-11-30 21:10:00', 36, '2026-12-01 01:10:00', NULL, 0),
(159, 'DK-20261201-4BT3Y', 33, 10, 'CONFIRMED', NULL, '2026-12-01 22:18:00', 37, '2026-12-02 23:18:00', NULL, 0),
(160, 'DK-20261128-V4AGD', 34, 10, 'CONFIRMED', NULL, '2026-11-28 11:07:00', 36, '2026-11-28 19:07:00', NULL, 0),
(161, 'DK-20261207-PT6JX', 35, 10, 'CONFIRMED', NULL, '2026-12-07 19:46:00', 37, '2026-12-08 00:46:00', NULL, 0),
(162, 'DK-20261211-362G9', 2, 10, 'CONFIRMED', NULL, '2026-12-11 12:39:00', 36, '2026-12-11 18:39:00', NULL, 0),
(163, 'DK-20261129-WE748', 3, 10, 'CONFIRMED', NULL, '2026-11-29 20:08:00', 37, '2026-11-30 13:08:00', NULL, 0),
(164, 'DK-20261209-TX844', 4, 10, 'CONFIRMED', NULL, '2026-12-09 22:10:00', 36, '2026-12-10 07:10:00', NULL, 0),
(165, 'DK-20261210-FQY74', 5, 10, 'PENDING', NULL, '2026-12-10 10:45:00', NULL, NULL, NULL, 0),
(166, 'DK-20261212-8Q7AL', 4, 11, 'CONFIRMED', NULL, '2026-12-12 12:15:00', 36, '2026-12-13 00:15:00', NULL, 0),
(167, 'DK-20261130-RFXNM', 5, 11, 'CONFIRMED', NULL, '2026-11-30 22:32:00', 37, '2026-12-01 21:32:00', NULL, 0),
(168, 'DK-20261123-KYR2G', 6, 11, 'CONFIRMED', NULL, '2026-11-23 10:51:00', 36, '2026-11-24 13:51:00', NULL, 0),
(169, 'DK-20261123-43F7S', 7, 11, 'CONFIRMED', NULL, '2026-11-23 16:09:00', 37, '2026-11-24 07:09:00', NULL, 0),
(170, 'DK-20261209-M422K', 8, 11, 'CONFIRMED', NULL, '2026-12-09 22:59:00', 36, '2026-12-11 02:59:00', NULL, 0),
(171, 'DK-20261202-69LT9', 11, 12, 'CONFIRMED', NULL, '2026-12-02 11:23:00', 37, '2026-12-03 16:23:00', NULL, 0),
(172, 'DK-20261207-9KAVG', 18, 13, 'CONFIRMED', NULL, '2026-12-07 18:14:00', 36, '2026-12-08 05:14:00', NULL, 0),
(173, 'DK-20261126-TMB2J', 19, 13, 'CONFIRMED', NULL, '2026-11-26 11:51:00', 37, '2026-11-27 01:51:00', NULL, 0),
(174, 'DK-20261129-HUR7R', 20, 13, 'CONFIRMED', NULL, '2026-11-29 11:49:00', 36, '2026-11-30 15:49:00', NULL, 0),
(175, 'DK-20261127-KEFET', 21, 13, 'CONFIRMED', NULL, '2026-11-27 09:11:00', 37, '2026-11-28 07:11:00', NULL, 0),
(176, 'DK-20261207-5AND9', 22, 13, 'CONFIRMED', NULL, '2026-12-07 10:56:00', 36, '2026-12-08 00:56:00', NULL, 0),
(177, 'DK-20261130-4GF2K', 23, 13, 'CONFIRMED', NULL, '2026-11-30 21:17:00', 37, '2026-12-01 11:17:00', NULL, 0),
(178, 'DK-20261201-JQ9H4', 24, 13, 'CONFIRMED', NULL, '2026-12-01 16:14:00', 36, '2026-12-02 15:14:00', NULL, 0),
(179, 'DK-20261211-3QM79', 25, 13, 'CONFIRMED', NULL, '2026-12-11 17:26:00', 37, '2026-12-12 15:26:00', NULL, 0),
(180, 'DK-20261203-X256A', 26, 13, 'CONFIRMED', NULL, '2026-12-03 11:02:00', 36, '2026-12-04 09:02:00', NULL, 0),
(181, 'DK-20261126-UMNB2', 5, 4, 'REJECTED', 'Lớp đã đủ sĩ số', '2026-11-26 14:38:00', 36, '2026-11-26 23:38:00', NULL, 0),
(182, 'DK-20261126-56ZWE', 9, 9, 'CANCELLED', NULL, '2026-11-26 12:47:00', NULL, NULL, '2026-11-27 12:47:00', 0);

-- Đồng bộ confirmed_count với dữ liệu đăng ký thật (CONFIRMED + COMPLETED)
UPDATE classes c
SET c.confirmed_count = (
  SELECT COUNT(*) FROM registrations r
  WHERE r.class_id = c.id AND r.status IN ('CONFIRMED','COMPLETED')
);

INSERT INTO notifications (id, title, content, published_at, created_by) VALUES
(1, 'Lịch nghỉ Tết Dương lịch và lịch học bù các lớp buổi tối', 'Trung tâm nghỉ ngày 01/01/2027. Các lớp có buổi học trùng ngày nghỉ sẽ được giảng viên thông báo lịch học bù.', '2026-12-13 09:00:00', 36),
(2, 'Mở đăng ký khóa Tiếng Đức A2 khai giảng tháng 01/2027', 'Lớp GER-A2-K02-01 khai giảng 11/01/2027, học T2 - T4 - T6 tại Phòng Lab 401. Số chỗ có hạn.', '2026-12-10 14:30:00', 36),
(3, 'Thi thử IELTS miễn phí cho học viên đang theo học', 'Đăng ký tại quầy lễ tân trước ngày 20/12/2026. Kết quả được gửi qua email trong 5 ngày làm việc.', '2026-12-02 08:00:00', 36);

-- =====================================================================
-- DỌN token_blacklist: xóa các jti đã quá hạn mỗi giờ
-- Cần bật: SET GLOBAL event_scheduler = ON;  (hoặc dùng @Scheduled trong Spring thay cho EVENT)
-- =====================================================================
DROP EVENT IF EXISTS ev_cleanup_token_blacklist;
CREATE EVENT ev_cleanup_token_blacklist
  ON SCHEDULE EVERY 1 HOUR
  DO DELETE FROM token_blacklist WHERE expires_at < NOW();

-- =====================================================================
-- TRUY VẤN KIỂM TRA NHANH
-- =====================================================================
-- Sĩ số & tỷ lệ lấp đầy từng lớp (trang Thống kê):
-- SELECT cl.code, co.name, lg.name AS language, lv.name AS level, cl.start_date,
--        SUM(r.status = 'PENDING') AS pending, cl.confirmed_count, cl.max_students,
--        ROUND(cl.confirmed_count * 100 / cl.max_students, 1) AS fill_rate
-- FROM classes cl
-- JOIN courses co ON co.id = cl.course_id
-- JOIN levels lv ON lv.id = co.level_id
-- JOIN languages lg ON lg.id = lv.language_id
-- LEFT JOIN registrations r ON r.class_id = cl.id
-- GROUP BY cl.id ORDER BY fill_rate DESC;
