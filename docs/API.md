# API.md — Tham chiếu API RacoDesk (JSON thật của backend)

Tài liệu này liệt kê **chính xác tên trường** mà backend trả/nhận. FE dùng thẳng các tên này (không có lớp chuyển đổi). Nghiệp vụ đằng sau từng API nằm ở [`BACKEND.md`](BACKEND.md); khi lệch nhau, **code (DTO trong `*/dto`) là sự thật**.

Base URL: `http://localhost:8080/api`. Mọi request có body dùng `Content-Type: application/json`.

## 1. Quy ước chung

### Xác thực
`Authorization: Bearer <accessToken>`. Access token lấy từ `POST /auth/login`, sống 15 phút. Refresh token nằm trong cookie HttpOnly `refreshToken` (path `/api/auth`), nên mọi request tới `/api/auth/*` cần `withCredentials`.

| Nhóm đường dẫn | Ai gọi được |
|---|---|
| `/api/auth/**`, `/api/languages/**`, `/api/courses/**` | Công khai (có token học viên thì `/courses/{id}/classes` trả thêm `myRegistrationStatus`) |
| `/api/student/**` | Chỉ `STUDENT` |
| `/api/admin/**` | Chỉ `STAFF` |
| `/api/notifications` | Đã đăng nhập |

### Định dạng response

```jsonc
// Thành công
{ "success": true, "data": { /* … */ }, "warnings": [] }

// Lỗi
{ "success": false, "code": "CLASS_FULL", "message": "Lớp đã đạt sĩ số tối đa",
  "fieldErrors": [ { "field": "email", "message": "Nhập email dạng ten@domain.com" } ],
  "details": null, "timestamp": "2026-12-14T08:00:00+07:00" }
```

`fieldErrors` chỉ có khi `code = VALIDATION_ERROR` (HTTP 400). `details` dùng khi cần thêm dữ liệu (VD danh sách xung đột lịch). Bảng mã lỗi đầy đủ: [`BACKEND.md` mục 4.2](BACKEND.md).

### Phân trang
Danh sách phân trang nhận `page` (từ **0**), `size` (mặc định 20, **tối đa 100**), `sort=<trường>,<asc|desc>` (chỉ trường trong whitelist của từng API, trường lạ → 400). Trả:

```json
{ "success": true, "data": { "content": [ … ],
  "page": { "size": 20, "number": 0, "totalElements": 128, "totalPages": 7 } }, "warnings": [] }
```

Các danh sách **không phân trang** (trả mảng): `/languages`, `/admin/teachers/options`, `/admin/rooms`, `/courses/{id}/classes`, `/student/registrations/recent`, `/student/home/classes`, `/student/home/schedule`, `/admin/classes/{id}/students`.

### Kiểu dữ liệu
- Ngày `yyyy-MM-dd`; giờ gửi lên `HH:mm`, trả về `HH:mm:ss`; thời điểm ISO-8601 (`2026-12-14T08:00:00`).
- Tiền `BigDecimal` (số nguyên đồng), VD `4500000`.
- `dayOfWeek`: 2..7 = Thứ 2..Thứ 7, **8 = Chủ nhật**; `dayLabel`: `T2`…`T7`, `CN`.
- Enum: `CourseFormat` = `OFFLINE|ONLINE|HYBRID`; `ClassStatus` = `UPCOMING|ONGOING|ENDED`; `RegistrationStatus` = `PENDING|CONFIRMED|REJECTED|CANCELLED|COMPLETED`; `Role` = `STUDENT|STAFF`; `TimeOfDay` = sáng/chiều/tối.

## 2. Xác thực — `/auth`

| Method | Đường dẫn | Body | Trả `data` |
|---|---|---|---|
| POST | `/auth/login` | `{ identifier, password }` (identifier = email **hoặc** SĐT) | `{ accessToken }` + đặt cookie `refreshToken` |
| POST | `/auth/register` | `{ fullName, email, phone, password }` | `UserResponse` (201). Chỉ tạo `STUDENT` |
| POST | `/auth/refresh-token` | — (cookie) | `{ accessToken }` |
| POST | `/auth/logout` | — | 200 (luôn thành công); thu hồi access + refresh token, xóa cookie |
| GET | `/auth/me` | — | `UserResponse` |
| PUT | `/student/password` | `{ oldPassword, newPassword }` | 200; thu hồi mọi phiên → phải đăng nhập lại |

`UserResponse`: `{ id, code, fullName, email, phone, role }`.

Ràng buộc đăng ký: họ tên ≤ 100; email hợp lệ ≤ 150 (lưu chữ thường); SĐT đúng 10 chữ số bắt đầu bằng `0`; mật khẩu ≥ 8 ký tự. Lỗi thường gặp: `EMAIL_EXISTS`, `PHONE_EXISTS` (409), `INVALID_CREDENTIALS` (401), `ACCOUNT_LOCKED` (403), `TOKEN_INVALID`/`TOKEN_EXPIRED` (401 khi refresh).

## 3. Dùng chung / công khai

| Method | Đường dẫn | Ghi chú |
|---|---|---|
| GET | `/languages` | `[LanguageDto]` |
| GET | `/notifications?page&size` | Page `NotificationDto`, mới nhất trước |
| GET | `/courses` | Page `CourseDto`. Tham số: `keyword, languageId, levelId, durationMonths, format, feeMin, feeMax, hasOpenClass, page, size, sort` (sort: `name, code, fee, durationMonths, totalSessions`; mặc định `name`) |
| GET | `/courses/{id}` | `CourseDto` (404 nếu không có hoặc đã xóa) |
| GET | `/courses/{courseId}/classes` | `[ClassDto]` — chỉ các lớp **đang nhận đăng ký**; có `myRegistrationStatus` nếu đã đăng nhập học viên |

```jsonc
LanguageDto      { id, code, name, levels: [ { id, name, sortOrder } ] }
NotificationDto  { id, title, content, publishedAt, isNew }     // isNew = đăng trong 7 ngày gần đây
CourseDto        { id, code, name, languageId, languageName, levelId, levelName,
                   durationMonths, totalSessions, format, defaultMaxStudents, fee, description,
                   openClassCount }                              // số lớp đang nhận đăng ký
```

`feeMin > feeMax` → 400. `levelId` không thuộc `languageId` → `LEVEL_LANGUAGE_MISMATCH`.

## 4. Học viên — `/student` (chỉ `STUDENT`)

### Đăng ký lớp

| Method | Đường dẫn | Mô tả |
|---|---|---|
| GET | `/student/classes/{classId}/eligibility` | `EligibilityDto` — kiểm tra trước khi mở hộp xác nhận |
| POST | `/student/registrations` `{ classId }` | Tạo đơn `PENDING` → 201 `CreateRegistrationResult` |
| GET | `/student/registrations?tab=CURRENT\|HISTORY&page&size` | Page `RegistrationDto`. `CURRENT` = `PENDING`+`CONFIRMED`; `HISTORY` = `REJECTED`+`CANCELLED`+`COMPLETED` |
| GET | `/student/registrations/recent?limit=4` | `[RegistrationDto]` mọi trạng thái, mới nhất trước (`limit` 1..20) |
| POST | `/student/registrations/{id}/cancel` | Hủy đơn của chính mình → `RegistrationDto` (đơn người khác → 404) |

```jsonc
EligibilityDto            { canRegister, reasonCode, message, warnings: [ WarningDto ] }
                          // canRegister=false: reasonCode là tên ErrorCode (CLASS_NOT_OPEN, CLASS_ALREADY_STARTED,
                          // CLASS_FULL, ALREADY_REGISTERED, STUDENT_SCHEDULE_CONFLICT, SAME_COURSE_REGISTERED)
WarningDto                { code, message, classCode }           // hiện chưa có trường hợp nào sinh cảnh báo
CreateRegistrationResult  { id, code, status, warnings }
RegistrationDto           { id, code, status, registeredAt, processedAt, cancelledAt, rejectReason, canCancel,
                            classId, classCode, courseId, courseName, languageName, levelName,
                            teacherName, roomName, startDate, endDate, schedules: [ ScheduleDto ] }
ScheduleDto               { dayOfWeek, dayLabel, startTime, endTime }
```

Học viên **không** đăng ký được (409) khi: lớp ngừng nhận (`CLASS_NOT_OPEN`), đã khai giảng (`CLASS_ALREADY_STARTED`), đã đầy (`CLASS_FULL`), đã có đơn hiệu lực cho lớp này (`ALREADY_REGISTERED`), **trùng lịch** (`STUDENT_SCHEDULE_CONFLICT`), **cùng khóa** với một đơn hiệu lực khác (`SAME_COURSE_REGISTERED`). Hủy: `CANCEL_DEADLINE_PASSED` nếu `hôm nay ≥ ngày khai giảng`; `INVALID_REGISTRATION_STATE` nếu đơn không còn hiệu lực.

### Trang chủ — `/student/home`

| Method | Đường dẫn | Trả |
|---|---|---|
| GET | `/student/home/summary` | `SummaryDto` |
| GET | `/student/home/classes?tab=ONGOING\|COMPLETED` | `[StudentClassDto]` (mặc định `ONGOING`) |
| GET | `/student/home/schedule?month=yyyy-MM` | `[DayScheduleDto]` (chỉ nhận tháng trong ±12 tháng so với hôm nay) |

```jsonc
SummaryDto       { fullName, sessionsThisWeek, activeClasses, nextSession: SessionDto | null }
SessionDto       { date, startTime, endTime, classCode, courseName, roomName }
DayScheduleDto   { date, sessions: [ SessionDto ] }
StudentClassDto  { registrationId, classId, classCode, courseName, languageName, levelName, teacherName,
                   roomName, startDate, endDate, status, schedules, completedSessions, totalSessions }
```

### Hồ sơ

| Method | Đường dẫn | Body / trả |
|---|---|---|
| GET | `/student/profile` | `ProfileDto` |
| PUT | `/student/profile` | `{ fullName, email, phone, dateOfBirth }` → `ProfileDto` |

```jsonc
ProfileDto { id, code, fullName, email, phone, dateOfBirth, activeClasses, completedRegistrations }
```

`dateOfBirth` là quá khứ và tuổi 6..100 (hoặc `null`). Không đổi được `code`, `role`.

## 5. Nhân viên — `/admin` (chỉ `STAFF`)

### Thống kê

| Method | Đường dẫn | Trả |
|---|---|---|
| GET | `/admin/statistics/overview?languageId&levelId&startFrom&startTo` | `OverviewDto` |
| GET | `/admin/statistics/classes?…cùng bộ lọc&page&size&sort` | Page `ClassStatDto` (sort: `fillRate` (mặc định giảm dần), `startDate, pending, confirmed, maxStudents, courseName, classCode`) |

```jsonc
OverviewDto  { confirmedStudents, pendingRegistrations, acceptingClasses, fillRate, totalClasses }
             // fillRate: % có trọng số = Σ confirmed / Σ max, làm tròn 1 chữ số; bộ lọc rỗng → 0
ClassStatDto { classId, courseName, classCode, languageName, levelName, startDate,
               pending, confirmed, maxStudents, fillRate }
```
`startFrom > startTo` → 400 `VALIDATION_ERROR`.

### Khóa học

| Method | Đường dẫn | Ghi chú |
|---|---|---|
| GET | `/admin/courses` | Page `AdminCourseDto`, cùng tham số như `/courses` (không có `hasOpenClass`) |
| GET | `/admin/courses/{id}` | `AdminCourseDto` |
| POST | `/admin/courses` | `CourseRequest` → 201 |
| PUT | `/admin/courses/{id}` | `CourseRequest` |
| DELETE | `/admin/courses/{id}` | Xóa mềm; còn lớp → 409 `COURSE_HAS_CLASSES` |

```jsonc
AdminCourseDto { …như CourseDto, nhưng thay openClassCount bằng classCount (tổng số lớp) }
CourseRequest  { code, name, languageId?, levelId, durationMonths, totalSessions, format,
                 defaultMaxStudents, fee, description }
```
Ràng buộc: `code` khớp `^[A-Z0-9-]{3,20}$` (tự trim + chữ hoa); `name` ≤ 200; `durationMonths` 1..60 (DB chỉ nhận 2/3/4/6); `totalSessions` 1..200; `defaultMaxStudents` 1..100; `fee` 0..100.000.000 và **bội số của 1.000**. Khóa đã có lớp thì không đổi được `totalSessions`/`levelId` (`COURSE_LOCKED_FIELDS`).

### Giảng viên

| Method | Đường dẫn | Ghi chú |
|---|---|---|
| GET | `/admin/teachers?keyword&active&page&size&sort` | Page `AdminTeacherDto` (sort: `fullName` mặc định, `email`) |
| GET | `/admin/teachers/options` | `[TeacherDto]` — chỉ người đang làm việc (dropdown) |
| GET | `/admin/teachers/{id}` | `AdminTeacherDto` |
| POST | `/admin/teachers` | `TeacherRequest` → 201 |
| PUT | `/admin/teachers/{id}` | `TeacherRequest` |
| DELETE | `/admin/teachers/{id}` | Có lớp → 409 `TEACHER_HAS_CLASSES` (hãy đặt `active=false`) |

```jsonc
TeacherDto      { id, fullName, email, phone }
AdminTeacherDto { id, fullName, email, phone, active, classCount }
TeacherRequest  { fullName, email?, phone?, active? }   // email/phone rỗng = không nhập; active bỏ trống = true khi tạo
```
Email trùng → 409 `TEACHER_EMAIL_EXISTS`. Giảng viên đã nghỉ không gán được vào lớp (409 `TEACHER_INACTIVE`).

### Phòng học
`GET /admin/rooms` → `[RoomDto]`, `RoomDto { id, name, capacity, online }`.

### Lớp học

| Method | Đường dẫn | Ghi chú |
|---|---|---|
| GET | `/admin/classes` | Page `ClassDto`. Tham số: `keyword, courseId, teacherId, roomId, languageId, status, isOpen, daysOfWeek (lặp tham số), timeOfDay, page, size, sort` (sort: `code, startDate, endDate, maxStudents, confirmedCount, courseName, teacherName`) |
| GET | `/admin/classes/{id}` | `ClassDto` |
| POST | `/admin/classes` | `ClassRequest` → 201 |
| PUT | `/admin/classes/{id}` | `ClassRequest` (kèm `version` đã đọc) |
| DELETE | `/admin/classes/{id}` | Có đơn đăng ký → 409 `CLASS_HAS_REGISTRATIONS` |
| PATCH | `/admin/classes/{id}/open` | `{ isOpen }` — bật/tắt nhận đăng ký |
| POST | `/admin/classes/conflict-check` | `ConflictCheckRequest` → `[ConflictDto]` (không lưu, không khóa) |
| GET | `/admin/classes/{id}/students` | `[ClassStudentDto]` — Drawer "DS HV" |

```jsonc
ClassDto { id, code, courseId, courseCode, courseName, languageName, levelName,
           teacherId, teacherName, roomId, roomName, roomCapacity, roomOnline,
           startDate, endDate, schedules: [ScheduleDto], maxStudents, confirmedCount, remainingSeats,
           open,                 // cờ nhận đăng ký do nhân viên bật/tắt
           status,               // UPCOMING | ONGOING | ENDED (suy ra từ ngày, không lưu DB)
           acceptingRegistration,// open && chưa khai giảng && còn chỗ && khóa chưa xóa
           myRegistrationStatus, // chỉ có ở /courses/{id}/classes khi là học viên đã đăng nhập: PENDING|CONFIRMED|null
           version }
ClassRequest         { code, courseId, teacherId, roomId, startDate, maxStudents,
                       daysOfWeek: [2..8], startTime, endTime, version? }
ConflictCheckRequest { classId?, courseId, teacherId, roomId, startDate, daysOfWeek, startTime, endTime }
ConflictDto          { type: "TEACHER"|"ROOM", classId, classCode, dayOfWeek, dayLabel,
                       startTime, endTime, message }   // message là câu tiếng Việt dựng sẵn
ClassStudentDto      { registrationId, registrationCode, status, registeredAt,
                       studentId, studentCode, fullName, email, phone }
```
Mọi ngày học dùng **chung một khung giờ**. `endDate` do BE tính từ `startDate` + `totalSessions` của khóa. Lỗi thường gặp: `TEACHER_SCHEDULE_CONFLICT`, `ROOM_SCHEDULE_CONFLICT`, `CLASS_CODE_EXISTS`, `START_DATE_NOT_ON_SCHEDULE`, `MAX_EXCEEDS_ROOM`, `MAX_BELOW_CONFIRMED`, `CLASS_LOCKED_FIELDS`, `CONCURRENT_UPDATE` (409, `version` cũ).

### Duyệt đăng ký

| Method | Đường dẫn | Ghi chú |
|---|---|---|
| GET | `/admin/registrations?status&keyword&classId&page&size&sort` | Page `AdminRegistrationDto` (sort: `registeredAt` (mặc định giảm dần), `code, status, studentName, classCode`). `keyword` khớp mã đơn, mã lớp, mã/tên/email/SĐT học viên |
| GET | `/admin/registrations/counts` | `RegistrationCountsDto` |
| POST | `/admin/registrations/{id}/confirm` | → `AdminRegistrationDto`. Lỗi: `CLASS_FULL`, `CLASS_ALREADY_STARTED`, `INVALID_REGISTRATION_STATE`, `CONCURRENT_UPDATE` |
| POST | `/admin/registrations/{id}/reject` | `{ reason }` (bắt buộc, ≤ 255 ký tự) → `AdminRegistrationDto` |

```jsonc
AdminRegistrationDto   { id, code, status, registeredAt, processedAt, rejectReason,
                         studentId, studentCode, studentName, studentEmail, studentPhone,
                         classId, classCode, courseName, maxStudents, confirmedCount }
RegistrationCountsDto  { all, pending, confirmed, rejected, cancelled, completed }
```

### Học viên

| Method | Đường dẫn | Trả |
|---|---|---|
| GET | `/admin/students?keyword&page&size&sort` | Page `StudentListDto` (sort: `fullName` mặc định, `code, email, createdAt`) |
| GET | `/admin/students/{id}` | `StudentDetailDto` |

```jsonc
StudentListDto   { id, code, fullName, email, phone, dateOfBirth, active, createdAt,
                   totalRegistrations, activeClasses }
StudentDetailDto { profile: ProfileDto, active, registrations: [RegistrationDto] }   // mọi trạng thái, mới nhất trước
```
