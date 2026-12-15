# DATABASE.md — Cơ sở dữ liệu RacoDesk

MySQL 8.0.16+ (cần `CHECK` constraint và generated column). Schema `racodesk`, charset `utf8mb4`.
**Nguồn sự thật của schema và dữ liệu mẫu là [`database/racodesk.sql`](../database/racodesk.sql)** — không có Flyway/Liquibase. Hibernate chạy `ddl-auto: validate`: nó chỉ đối chiếu entity với DB, **không tạo/sửa bảng**. Entity và SQL phải khớp kiểu cột (xem "Lưu ý kiểu cột").

## Dựng / đặt lại DB

```bash
mysql -u root -p < database/racodesk.sql
```

Script `DROP` rồi tạo lại 12 bảng, nạp dữ liệu mẫu, tạo EVENT dọn token. **Mất toàn bộ dữ liệu hiện có trong schema `racodesk`** (kể cả giảng viên/lớp/khóa bạn đã tự thêm). Đặt `time_zone = '+07:00'` cho phiên chạy script.

Muốn EVENT dọn `token_blacklist` chạy: `SET GLOBAL event_scheduler = ON;` (không bật thì bảng chỉ phình dần, không ảnh hưởng đúng/sai).

## 12 bảng

| Bảng | Ý nghĩa | Khóa/ràng buộc đáng chú ý |
|---|---|---|
| `users` | Học viên và nhân viên (`role` = `STUDENT`/`STAFF`) | UNIQUE `code`, `email`, `phone`; `chk_users_phone` = 10 chữ số. Mã `HV` + 6 số (học viên), `NV` + 6 số (nhân viên) |
| `refresh_tokens` | Refresh token, **chỉ lưu SHA-256 hash**; logout xóa dòng | UNIQUE `token_hash`; `user_id` ON DELETE CASCADE; cột `revoked_at`, `replaced_by_id` **chưa dùng** (dành cho xoay vòng) |
| `token_blacklist` | `jti` của access token bị thu hồi (logout, đổi mật khẩu) | PK `jti`; `reason` = `LOGOUT`/`PASSWORD_CHANGED`/`ACCOUNT_LOCKED`; `expires_at` = `exp` của token |
| `languages` | Ngôn ngữ (`EN, JA, KO, ZH, DE`) | UNIQUE `code`; FE dùng để chọn linh vật |
| `levels` | Trình độ thuộc một ngôn ngữ | UNIQUE (`language_id`, `name`) |
| `teachers` | Giảng viên | UNIQUE `email` (cho phép NULL); `is_active=false` = đã nghỉ |
| `rooms` | Phòng học | UNIQUE `name`; `chk_rooms_capacity` > 0; `is_online` = bỏ qua kiểm tra trùng phòng |
| `courses` | Khóa học (ngôn ngữ suy ra qua `levels.language_id`) | UNIQUE `code` (kể cả khóa đã xóa mềm); `is_deleted` xóa mềm; check: số buổi > 0, `duration_months IN (2,3,4,6)`, `fee >= 0` |
| `classes` | Lớp học thuộc khóa, có giảng viên + phòng | UNIQUE `code`; `version` (`@Version`); `confirmed_count` = "cột tồn kho"; check `end_date >= start_date`, `max_students > 0`, **`chk_classes_count`: `confirmed_count BETWEEN 0 AND max_students`** |
| `class_schedules` | Mỗi dòng = một thứ trong tuần của một lớp | UNIQUE (`class_id`, `day_of_week`); `day_of_week` 2..8 (**8 = Chủ nhật**); `end_time > start_time`; ON DELETE CASCADE |
| `registrations` | Đơn đăng ký của học viên cho một lớp | UNIQUE `code` (`DK-YYYYMMDD-XXXXX`); `version`; **`active_class_id`** (cột sinh, xem dưới); check: `REJECTED` bắt buộc có `reject_reason` |
| `notifications` | Thông báo ở Trang chủ học viên | index theo `published_at` |

### Cột sinh `registrations.active_class_id`

```sql
active_class_id BIGINT GENERATED ALWAYS AS
  (CASE WHEN status IN ('PENDING','CONFIRMED') THEN class_id ELSE NULL END) STORED
UNIQUE KEY uk_registrations_active (student_id, active_class_id)
```

Mỗi học viên chỉ có **một đơn còn hiệu lực** (`PENDING`/`CONFIRMED`) cho một lớp, còn đơn đã hủy/từ chối/hoàn thành thì `NULL` nên đăng ký lại được. Đây là thứ **chặn thật** việc đặt trùng lớp khi bấm đúp hay mở 2 tab; kiểm tra trong service chỉ để báo lỗi đẹp. Entity **không map** cột này.

### Ràng buộc quan trọng và mã lỗi tương ứng

| Constraint | Khi vi phạm BE trả |
|---|---|
| `uk_users_email` / `uk_users_phone` | `EMAIL_EXISTS` / `PHONE_EXISTS` |
| `uk_teachers_email` | `TEACHER_EMAIL_EXISTS` |
| `uk_courses_code` / `uk_classes_code` | `COURSE_CODE_EXISTS` / `CLASS_CODE_EXISTS` |
| `uk_registrations_active` | `ALREADY_REGISTERED` |
| `chk_classes_count` | `CLASS_FULL` (lưới an toàn cuối nếu code vượt sĩ số) |
| `fk_registrations_class` | `CLASS_HAS_REGISTRATIONS` |
| `fk_classes_course` | `COURSE_HAS_CLASSES` |
| `fk_classes_teacher` | `TEACHER_HAS_CLASSES` |
| `uk_registrations_code` | chưa ánh xạ → 500 `INTERNAL_ERROR` (xác suất trùng mã ngẫu nhiên cực thấp) |

Ánh xạ nằm ở `common/exception/ConstraintNames` + `GlobalExceptionHandler`.

## Lưu ý kiểu cột

- Cột số nguyên khai báo **`INT`** (VD `class_schedules.day_of_week`, `courses.duration_months`) để khớp `int`/`Integer` trong entity. Nếu đổi thành `TINYINT`, Hibernate báo `Schema validation: wrong column type ... found [tinyint], but expecting [integer]` và BE không khởi động.
- `is_*` là `BOOLEAN` (`TINYINT(1)`), map vào `boolean` — không sao.
- Cột `TIME` (`class_schedules.start_time/end_time`) **không** đặt `hibernate.jdbc.time_zone`; đặt sẽ lệch 1 giờ.
- `fee` là `DECIMAL(12,0)` → `BigDecimal`.

## Dữ liệu mẫu ("hôm nay" = 14/12/2026)

| Bảng | Số dòng | Ghi chú |
|---|---|---|
| `languages` / `levels` | 5 / 15 | EN, JA, KO, ZH, DE |
| `teachers` | 8 | |
| `rooms` | 6 | 5 phòng thật + `Online (Zoom)` (`is_online`, sức chứa 100) |
| `users` | 37 | 35 học viên (`HV202801`–`HV202835`) + 2 nhân viên (`NV202604`, `NV202605`) |
| `courses` | 9 | |
| `classes` / `class_schedules` | 13 / 33 | Không có hai lớp nào trùng lịch (để test tạo lớp trùng) |
| `registrations` | 182 | Đủ 5 trạng thái |
| `notifications` | 3 | |

**Tài khoản:** mọi tài khoản mẫu dùng mật khẩu `12345678` (BCrypt `$2a$`, cost 10). Học viên demo `minhanh@gmail.com` (HV202801), nhân viên demo `staff1@gmail.com` (NV202604).

### Các lớp mẫu phục vụ kịch bản test

| Lớp | Tình trạng | Dùng để |
|---|---|---|
| `IELTS-K13-02`, `JLPT-N3-K08` | Đang học (đã qua ngày khai giảng) | Chặn hủy đăng ký sau khai giảng |
| `IELTS-K14-02` | `24/25` + 2 đơn chờ | Duyệt đơn 1 được, đơn 2 bị chặn (slot cuối) |
| `IELTS-K14-03` | `25/25` đã đầy, học T7–CN | Báo hết chỗ |
| `COMM-K05-01` | `12/20`, phòng Online | Còn nhiều chỗ |
| `TOEIC-K10-01` | Đã kết thúc | Đơn `COMPLETED` |
| `JLPT-N2-K06-01` | Ngừng nhận đăng ký | Khóa `JPN-N2` hiện "Tạm hết lớp" |

Thử trùng lịch khi tạo lớp: giảng viên **ThS. Nguyễn Hoàng Nam**, T2-T4-T6 18:30–20:30, khai giảng 21/12/2026 → trùng giảng viên với `IELTS-K14-01`; **Phòng 302**, T4 19:00–21:00 cùng ngày → trùng phòng.

`classes.confirmed_count` được đồng bộ ở cuối script bằng số đơn `CONFIRMED` + `COMPLETED`. Nếu sửa tay dữ liệu đăng ký, nhớ cập nhật lại cột này.

## Truy vấn kiểm tra nhanh

Sĩ số và tỷ lệ lấp đầy từng lớp (khớp trang Thống kê) nằm ở cuối `database/racodesk.sql`.
