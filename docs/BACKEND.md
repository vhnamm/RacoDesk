# BACKEND.md — Phân tích & Thiết kế Backend RacoDesk (Đề 15)

> Đi kèm: `lingocenter.sql` (12 bảng + dữ liệu mẫu) và `FRONTEND.md` (11 màn hình).
> Tài liệu này là đặc tả để AI Agent / lập trình viên code theo. Khi có mâu thuẫn với code cũ, làm theo tài liệu này.

---

## 0. Các quyết định nghiệp vụ đã chốt

Đề bài để mở một số chỗ. Toàn bộ backend dựa trên các quyết định dưới đây; muốn đổi thì sửa ở đây trước.

| # | Câu hỏi | Quyết định |
|---|---|---|
| D1 | "Còn chỗ" tính thế nào? | `chỗ còn lại = max_students − confirmed_count`. Đơn `PENDING` **không giữ chỗ**. Sĩ số được kiểm tra lại khi nhân viên bấm Xác nhận. |
| D2 | `confirmed_count` gồm những gì? | Số đơn `CONFIRMED` + `COMPLETED`. Là "cột tồn kho" của lớp, mọi thay đổi đi qua entity `ClassEntity` có `@Version`. |
| D3 | Đóng tiền ở đâu? | Học viên đăng ký online, nhận mã, lên quầy đóng tiền. "Xác nhận" = đã thu tiền. Thứ tự ở quầy: **bấm Xác nhận trước, thành công mới thu tiền**. Không lưu thông tin thanh toán. |
| D4 | Học viên đăng ký lớp trùng lịch với lớp mình đang học? | **Cảnh báo, không chặn.** |
| D5 | Học viên đăng ký 2 lớp khác nhau của cùng một khóa? | **Cảnh báo, không chặn** (đề chỉ cấm trùng cùng một lớp). |
| D6 | Lớp đầy thì đơn chờ còn lại xử lý sao? | Không tự từ chối. Nhân viên từ chối thủ công với lý do "Lớp đã đủ sĩ số"; nếu không ai xử lý, đến ngày khai giảng job tự hủy. |
| D7 | Đến ngày khai giảng mà đơn vẫn `PENDING`? | Job hằng ngày chuyển sang `CANCELLED`. |
| D8 | Hạn hủy đăng ký | Được hủy khi `hôm nay < start_date` (ngày khai giảng là không được hủy). |
| D9 | Hạn đăng ký / xác nhận | Đăng ký khi `hôm nay < start_date`. Nhân viên xác nhận khi `hôm nay <= start_date`. |
| D10 | Tỷ lệ lấp đầy trung bình | Có trọng số: `Σ confirmed_count / Σ max_students` của các lớp trong bộ lọc. |
| D11 | Mã đăng ký | `DK-YYYYMMDD-XXXXX`, 5 ký tự ngẫu nhiên từ `ABCDEFGHJKLMNPQRSTUVWXYZ23456789` (bỏ `0 O 1 I`), UNIQUE + thử lại. |
| D12 | Thu hồi access token | Bảng `token_blacklist` theo `jti`. Access token sống 15 phút, refresh token 7 ngày, xoay vòng. |
| D13 | Múi giờ | Mọi phép so sánh ngày dùng `Asia/Ho_Chi_Minh` qua một bean `Clock` (để test và demo cố định ngày 14/12/2026). |

---

## 1. Tech stack

- **Java 21**, **Spring Boot 3.3+**: `spring-boot-starter-web`, `-data-jpa`, `-security`, `-validation`.
- **MySQL 8.0.16+** (`mysql-connector-j`). Schema quản lý bằng **Flyway**: `src/main/resources/db/migration/V1__init.sql` = phần `CREATE TABLE` của `lingocenter.sql`, `V2__seed.sql` = phần `INSERT` (chỉ chạy ở profile `dev`).
- **JWT:** `io.jsonwebtoken:jjwt-api/impl/jackson` 0.12.x, thuật toán HS256.
- **Lombok**, **MapStruct** (map entity ↔ DTO), **springdoc-openapi** (Swagger UI).
- **Test:** JUnit 5, Spring Boot Test, Testcontainers MySQL (test đồng thời phải chạy trên MySQL thật, không dùng H2).

`application.yml` quan trọng:
```yaml
spring:
  jpa:
    open-in-view: false            # bắt buộc: tránh lazy-load ngoài transaction, lộ N+1
    hibernate.ddl-auto: validate   # schema do Flyway quản, Hibernate chỉ kiểm tra
    properties.hibernate:
      jdbc.time_zone: Asia/Ho_Chi_Minh
      default_batch_fetch_size: 50
app:
  zone: Asia/Ho_Chi_Minh
  fixed-date: 2026-12-14           # chỉ ở profile dev/test; prod để trống → Clock hệ thống
  jwt:
    secret: ${JWT_SECRET}          # ≥ 32 byte, lấy từ biến môi trường, không commit
    access-ttl: 15m
    refresh-ttl: 7d
    clock-skew: 30s
  cors.allowed-origins: http://localhost:5173
```

---

## 2. Kiến trúc: Package by Feature + 3-tier trong mỗi feature

Mỗi feature là một package độc lập, bên trong chia đúng 3 tầng:

| Tầng | Package con | Trách nhiệm | Được gọi |
|---|---|---|---|
| Presentation | `controller` | Nhận HTTP, validate DTO (`@Valid`), lấy user hiện tại, trả `ApiResponse` | Chỉ gọi `service` |
| Business | `service` | Toàn bộ nghiệp vụ, transaction, kiểm tra quyền sở hữu, gọi checker/validator | Gọi `repository` của feature mình và **service** (không phải repository) của feature khác |
| Data access | `repository` (+ `specification`) | Spring Data JPA, JPQL, Specification, projection | Chỉ truy cập DB |

Kèm theo trong mỗi feature: `entity`, `dto` (`request` / `response`), `mapper`.

**Quy tắc:**
- Controller **không** chứa logic và **không** gọi repository.
- Entity **không bao giờ** trả thẳng ra API; luôn map sang DTO.
- Feature A cần dữ liệu của feature B thì gọi `BService` (hoặc một interface `BQueryService`), không inject `BRepository`.
- `@Transactional` đặt ở service; truy vấn đọc dùng `@Transactional(readOnly = true)`.

```text
com.hnv.racodesk
├── RacodeskApplication.java
├── common/
│   ├── config/        # SecurityConfig, JpaConfig, ClockConfig, CorsConfig, OpenApiConfig, SchedulingConfig
│   ├── security/      # JwtService, JwtAuthenticationFilter, CurrentUser, AuthPrincipal,
│   │                  # RestAuthenticationEntryPoint, RestAccessDeniedHandler
│   ├── exception/     # ErrorCode, BusinessException, GlobalExceptionHandler, ConstraintNames
│   ├── response/      # ApiResponse<T>, PageResponse<T>, ErrorResponse
│   ├── specification/ # SpecUtils (like escape, and/or helper)
│   └── util/          # CodeGenerator, ScheduleCalculator, DayOfWeekVn, TimeRange
├── auth/              # đăng nhập, đăng ký, refresh, logout, blacklist
│   ├── controller/ AuthController
│   ├── service/    AuthService, RefreshTokenService, TokenBlacklistService
│   ├── repository/ RefreshTokenRepository, TokenBlacklistRepository
│   ├── entity/     RefreshToken, TokenBlacklist
│   └── dto/        LoginRequest, RegisterRequest, TokenResponse
├── user/              # hồ sơ học viên + danh sách học viên cho admin
│   ├── controller/ StudentProfileController, AdminStudentController
│   ├── service/    UserService, StudentQueryService
│   ├── repository/ UserRepository
│   ├── specification/ StudentSpecification
│   ├── entity/     User, Role
│   ├── dto/  mapper/
├── catalog/           # languages + levels (tra cứu dùng chung)
│   ├── controller/ LanguageController
│   ├── service/    LanguageService
│   ├── repository/ LanguageRepository, LevelRepository
│   ├── entity/     Language, Level
│   └── dto/
├── teacher/           # controller, service, repository, entity, dto
├── room/              # controller, service, repository, entity, dto
├── course/
│   ├── controller/ CourseController (public/student), AdminCourseController
│   ├── service/    CourseService
│   ├── repository/ CourseRepository
│   ├── specification/ CourseSpecification
│   ├── entity/     Course, CourseFormat
│   ├── dto/  mapper/
├── clazz/             # "class" là từ khóa Java → đặt tên clazz
│   ├── controller/ ClassController (student), AdminClassController
│   ├── service/    ClassService, ScheduleConflictChecker, ClassStatusResolver
│   ├── repository/ ClassRepository, ClassScheduleRepository
│   ├── specification/ ClassSpecification
│   ├── entity/     ClassEntity, ClassSchedule
│   ├── dto/  mapper/
├── registration/
│   ├── controller/ StudentRegistrationController, AdminRegistrationController
│   ├── service/    RegistrationService, RegistrationApprovalService,
│   │               RegistrationCodeService, RegistrationEligibilityChecker
│   ├── repository/ RegistrationRepository
│   ├── specification/ RegistrationSpecification
│   ├── entity/     Registration, RegistrationStatus
│   ├── dto/  mapper/
│   └── job/        RegistrationLifecycleJob
├── statistics/        # controller, service, repository (JPQL aggregate), dto
├── studenthome/       # tổng hợp Trang chủ học viên: buổi tiếp theo, lịch tháng, tiến độ
│   ├── controller/ StudentHomeController
│   ├── service/    StudentHomeService
│   └── dto/
└── notification/      # controller, service, repository, entity, dto
```

`studenthome` không có repository riêng: nó là feature tổng hợp, chỉ gọi `RegistrationService`, `ClassService`, `NotificationService`.

---

## 3. Ánh xạ Entity ↔ Bảng (12 bảng)

| Feature | Entity | Bảng | Ghi chú mapping |
|---|---|---|---|
| user | `User` | `users` | `@Enumerated(STRING) Role role` (`STUDENT`, `STAFF`) |
| auth | `RefreshToken` | `refresh_tokens` | Chỉ lưu `tokenHash` (SHA-256 hex) |
| auth | `TokenBlacklist` | `token_blacklist` | `@Id String jti` |
| catalog | `Language`, `Level` | `languages`, `levels` | `Level` `@ManyToOne(fetch = LAZY) Language` |
| teacher | `Teacher` | `teachers` | |
| room | `Room` | `rooms` | `boolean online` |
| course | `Course` | `courses` | `@ManyToOne Level level`; ngôn ngữ lấy qua `level.language`; `@SQLRestriction("is_deleted = false")` |
| clazz | `ClassEntity` | `classes` | `@Version Long version`; `@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true) List<ClassSchedule> schedules` |
| clazz | `ClassSchedule` | `class_schedules` | `dayOfWeek` lưu 2..8 (8 = CN); dùng enum `DayOfWeekVn` + `AttributeConverter` |
| registration | `Registration` | `registrations` | `@Version Long version`; **không map** cột sinh `active_class_id` (DB tự tính) |
| notification | `Notification` | `notifications` | |

- Mọi `@ManyToOne` để `fetch = LAZY`; lấy dữ liệu cho danh sách bằng `@EntityGraph` hoặc projection DTO để tránh N+1.
- `ClassEntity.confirmedCount` chỉ được sửa qua 2 phương thức của entity: `increaseConfirmed()` (ném `CLASS_FULL` nếu đã đầy) và `decreaseConfirmed()` (không cho âm). Không có setter public.

---

## 4. Hạ tầng dùng chung (`common`)

### 4.1. Định dạng response
```json
// Thành công
{ "success": true, "data": { ... }, "warnings": [] }
// Danh sách phân trang
{ "success": true, "data": { "items": [...], "page": 0, "size": 20, "totalItems": 128, "totalPages": 7 } }
// Lỗi
{ "success": false, "code": "CLASS_FULL", "message": "Lớp đã đạt sĩ số tối đa, không thể xác nhận thêm",
  "fieldErrors": [ { "field": "email", "message": "Nhập email dạng ten@domain.com" } ],
  "timestamp": "2026-12-14T15:30:00+07:00" }
```
`warnings` dùng cho các trường hợp D4, D5: vẫn thành công nhưng FE cần hiển thị cảnh báo.

### 4.2. Bảng mã lỗi (`ErrorCode`)

| Mã | HTTP | Thông điệp (hiển thị cho người dùng) |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Dữ liệu chưa hợp lệ (kèm `fieldErrors`) |
| `INVALID_CREDENTIALS` | 401 | Email/số điện thoại hoặc mật khẩu không đúng |
| `TOKEN_EXPIRED` | 401 | Phiên đăng nhập đã hết hạn |
| `TOKEN_INVALID` | 401 | Phiên đăng nhập không hợp lệ |
| `TOKEN_REVOKED` | 401 | Phiên đăng nhập đã kết thúc, vui lòng đăng nhập lại |
| `REFRESH_TOKEN_REUSED` | 401 | Phát hiện phiên đăng nhập bất thường, vui lòng đăng nhập lại |
| `ACCOUNT_LOCKED` | 403 | Tài khoản đã bị khóa |
| `FORBIDDEN` | 403 | Bạn không có quyền thực hiện thao tác này |
| `NOT_FOUND` | 404 | Không tìm thấy {đối tượng} |
| `EMAIL_EXISTS` / `PHONE_EXISTS` | 409 | Email / Số điện thoại đã được sử dụng |
| `COURSE_CODE_EXISTS` / `CLASS_CODE_EXISTS` | 409 | Mã khóa học / mã lớp đã tồn tại |
| `LEVEL_LANGUAGE_MISMATCH` | 400 | Trình độ không thuộc ngôn ngữ đã chọn |
| `COURSE_HAS_CLASSES` | 409 | Khóa học đang có {n} lớp, không thể xóa |
| `COURSE_LOCKED_FIELDS` | 409 | Không thể đổi số buổi/trình độ khi khóa học đã có lớp |
| `TEACHER_SCHEDULE_CONFLICT` | 409 | Trùng lịch giảng viên {tên} với lớp {mã} ({thứ}, {giờ}) |
| `ROOM_SCHEDULE_CONFLICT` | 409 | Trùng phòng {phòng} với lớp {mã} ({thứ}, {giờ}) |
| `START_DATE_NOT_ON_SCHEDULE` | 400 | Ngày khai giảng phải rơi vào một ngày học trong tuần |
| `MAX_BELOW_CONFIRMED` | 409 | Sĩ số tối đa không được nhỏ hơn số học viên đã xác nhận ({n}) |
| `MAX_EXCEEDS_ROOM` | 400 | Sĩ số tối đa vượt sức chứa phòng ({n}) |
| `CLASS_LOCKED_FIELDS` | 409 | Lớp đã có học viên, không thể đổi lịch học/ngày khai giảng/khóa học |
| `CLASS_HAS_REGISTRATIONS` | 409 | Lớp đã có đơn đăng ký, hãy ngừng nhận đăng ký thay vì xóa |
| `CLASS_NOT_OPEN` | 409 | Lớp đã ngừng nhận đăng ký |
| `CLASS_ALREADY_STARTED` | 409 | Lớp đã khai giảng |
| `CLASS_FULL` | 409 | Lớp đã đạt sĩ số tối đa |
| `ALREADY_REGISTERED` | 409 | Bạn đã có đăng ký còn hiệu lực cho lớp này |
| `INVALID_REGISTRATION_STATE` | 409 | Đơn đăng ký đang ở trạng thái {x}, không thể {hành động} |
| `CANCEL_DEADLINE_PASSED` | 409 | Không thể hủy sau ngày khai giảng |
| `CONCURRENT_UPDATE` | 409 | Dữ liệu vừa được người khác cập nhật, vui lòng tải lại |
| `INTERNAL_ERROR` | 500 | Hệ thống đang gặp sự cố, vui lòng thử lại |

### 4.3. `GlobalExceptionHandler` — các ánh xạ bắt buộc
- `BusinessException` → theo `ErrorCode`.
- `MethodArgumentNotValidException`, `ConstraintViolationException`, `HttpMessageNotReadableException` → 400 `VALIDATION_ERROR` + `fieldErrors`.
- `ObjectOptimisticLockingFailureException` → 409 `CONCURRENT_UPDATE` (nếu service đã hết lượt thử lại).
- `DataIntegrityViolationException` → đọc tên constraint (lớp `ConstraintNames`) để trả mã đúng thay vì 500:

| Constraint trong DB | Mã lỗi |
|---|---|
| `uk_users_email` / `uk_users_phone` | `EMAIL_EXISTS` / `PHONE_EXISTS` |
| `uk_courses_code` / `uk_classes_code` | `COURSE_CODE_EXISTS` / `CLASS_CODE_EXISTS` |
| `uk_registrations_active` | `ALREADY_REGISTERED` |
| `uk_registrations_code` | (service tự thử lại, không lộ ra ngoài) |
| `chk_classes_count` | `CLASS_FULL` (lưới an toàn cuối cùng) |
| `fk_*` khi xóa | `*_HAS_*` tương ứng |

- `Exception` còn lại → 500 `INTERNAL_ERROR`, log stack trace, **không** trả stack trace cho client.

### 4.4. Thời gian
- Bean `Clock clock = Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"))`; profile `dev`/`test` dùng `Clock.fixed(2026-12-14T08:00 +07:00)`.
- **Cấm** gọi `LocalDate.now()` không tham số. Luôn `LocalDate.now(clock)`.
- API nhận/trả ngày dạng `yyyy-MM-dd`, giờ `HH:mm`, thời điểm ISO-8601 có offset `+07:00`. FE tự đổi sang `DD/MM/YYYY`.

### 4.5. `ScheduleCalculator` (dùng ở clazz, registration, studenthome)
- `LocalDate computeEndDate(LocalDate start, Set<DayOfWeekVn> days, int totalSessions)`: đi từ `start`, đếm các ngày thuộc `days` đến đủ `totalSessions`.
- `List<Session> sessionsBetween(ClassEntity c, LocalDate from, LocalDate to)`: sinh danh sách buổi học cụ thể (ngày, giờ bắt đầu, giờ kết thúc, phòng).
- `int completedSessions(ClassEntity c, LocalDateTime now)`: số buổi có `ngày + giờ kết thúc <= now`, tối đa bằng `totalSessions`.
- `boolean overlaps(TimeRange a, TimeRange b)`: `a.start < b.end && b.start < a.end` (giáp ranh 18:30–20:30 và 20:30–22:00 **không** tính là trùng).

### 4.6. `CodeGenerator`
`registrationCode(LocalDate d)` → `"DK-" + yyyyMMdd + "-" + 5 ký tự` dùng `SecureRandom`. Không mang logic thử lại (xem 7.3).

---

## 5. Bảo mật: JWT + RBAC theo role

### 5.1. Token
| | Access token | Refresh token |
|---|---|---|
| Dạng | JWT HS256 | Chuỗi ngẫu nhiên 32 byte (Base64URL), **không phải JWT** |
| Hạn | 15 phút | 7 ngày |
| Claims | `sub` = userId, `role`, `jti` (UUID), `sid` = id dòng `refresh_tokens`, `iat`, `exp` | — |
| Lưu ở FE | Bộ nhớ (biến JS), **không** localStorage | Cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/auth` |
| Lưu ở DB | Không (chỉ `jti` khi bị thu hồi → `token_blacklist`) | `refresh_tokens.token_hash` = SHA-256 |

### 5.2. Luồng
- **`POST /api/auth/login`** (`identifier` = email hoặc SĐT, `password`):
  1. Chuẩn hóa: email `trim().toLowerCase()`, SĐT bỏ khoảng trắng.
  2. Không tìm thấy user **hoặc** sai mật khẩu → cùng một lỗi `INVALID_CREDENTIALS` (không tiết lộ tài khoản có tồn tại hay không). Vẫn chạy `passwordEncoder.matches` với một hash giả khi không tìm thấy user để thời gian phản hồi như nhau.
  3. `is_active = false` → `ACCOUNT_LOCKED` (kiểm tra **sau** khi mật khẩu đúng).
  4. Tạo dòng `refresh_tokens`, phát access token có `sid` = id dòng đó.
- **`POST /api/auth/refresh`** (đọc cookie):
  1. Tìm theo hash. Không thấy hoặc hết hạn → `TOKEN_INVALID`, xóa cookie.
  2. Dòng đã có `revoked_at` **và** `replaced_by_id`, bị dùng lại sau quá **10 giây** kể từ lúc xoay vòng → coi là bị đánh cắp: `REFRESH_TOKEN_REUSED`, thu hồi **toàn bộ** refresh token của user. (Trong 10 giây đầu chỉ trả `TOKEN_INVALID` để tránh đăng xuất oan khi 2 tab cùng refresh.)
  3. Hợp lệ → xoay vòng trong 1 transaction: tạo dòng mới, dòng cũ set `revoked_at` + `replaced_by_id`, phát access token mới (`sid` mới) + cookie mới.
  4. Kiểm tra lại `users.is_active`; bị khóa thì `ACCOUNT_LOCKED`.
- **`POST /api/auth/logout`**: được gọi kể cả khi access token đã hết hạn. Có access token hợp lệ → thêm `jti` vào `token_blacklist` (`expires_at` = `exp`, `reason = LOGOUT`). Có cookie refresh → set `revoked_at`. Luôn xóa cookie, luôn trả 200 (logout là idempotent).
- **`POST /api/auth/register`**: chỉ tạo `role = STUDENT`, sinh `code` dạng `HV` + 6 số tăng dần (xem edge case A8). Tài khoản STAFF chỉ có qua seed hoặc nhân viên tạo.
- **Đổi mật khẩu** (`PUT /api/student/password`): kiểm tra mật khẩu cũ, mật khẩu mới ≥ 8 ký tự và khác mật khẩu cũ → blacklist `jti` hiện tại (`PASSWORD_CHANGED`) + thu hồi mọi refresh token của user → FE phải đăng nhập lại.

### 5.3. `JwtAuthenticationFilter` (mỗi request)
1. Không có header `Authorization: Bearer` → đi tiếp (endpoint công khai), hoặc 401 nếu endpoint yêu cầu đăng nhập.
2. Parse + kiểm chữ ký + `exp` (cho phép lệch 30 giây). Hết hạn → `TOKEN_EXPIRED` (FE dựa vào mã này để gọi refresh); sai → `TOKEN_INVALID`.
3. `tokenBlacklistRepository.existsById(jti)` → `TOKEN_REVOKED`.
4. Đặt `AuthPrincipal(userId, role)` vào `SecurityContext` với authority `ROLE_STUDENT` / `ROLE_STAFF`.

### 5.4. Phân quyền
```java
http.authorizeHttpRequests(a -> a
    .requestMatchers("/api/auth/**", "/api/languages/**", "/api/courses/**",
                     "/v3/api-docs/**", "/swagger-ui/**").permitAll()
    .requestMatchers("/api/student/**").hasRole("STUDENT")
    .requestMatchers("/api/admin/**").hasRole("STAFF")
    .anyRequest().authenticated());
```
- Session `STATELESS`, tắt CSRF cho `/api/**` trừ `/api/auth/refresh` và `/api/auth/logout` (2 endpoint dùng cookie → bật kiểm tra header `X-Requested-With` hoặc double-submit token).
- **Chống IDOR:** mọi endpoint `/api/student/**` lấy `studentId` từ `@CurrentUser AuthPrincipal`, **không bao giờ** nhận `studentId` từ path/body. Thao tác trên một đơn cụ thể phải kiểm tra `registration.student.id == principal.userId`; không khớp thì trả **404** (không trả 403, để không lộ đơn của người khác có tồn tại).
- 401/403 trả về đúng định dạng JSON ở 4.1 qua `RestAuthenticationEntryPoint` và `RestAccessDeniedHandler`.

### 5.5. Job dọn `token_blacklist`
Dùng `@Scheduled(cron = "0 0 * * * *", zone = "Asia/Ho_Chi_Minh")` gọi `deleteByExpiresAtBefore(now)`, **hoặc** EVENT `ev_cleanup_token_blacklist` đã có trong `lingocenter.sql`. Chọn một, không dùng cả hai.

---

## 6. Danh sách API theo màn hình FE

Tiền tố chung `/api`. Danh sách đều hỗ trợ `page` (từ 0), `size` (mặc định 20, tối đa 100), `sort` (chỉ cho phép các trường trong whitelist của từng API).

### 6.1. Dùng chung
| Method | Endpoint | Màn hình FE | Ghi chú |
|---|---|---|---|
| GET | `/languages` | Mọi bộ lọc Ngôn ngữ/Trình độ | Trả ngôn ngữ kèm `levels[]` sắp theo `sort_order` |
| GET | `/notifications?page&size` | Trang chủ (card Thông báo) | `isNew = publishedAt >= hôm nay − 7 ngày` |

### 6.2. Học viên
| Method | Endpoint | Màn hình FE |
|---|---|---|
| GET | `/student/home/summary` | Trang chủ: lời chào, số buổi tuần này, buổi học tiếp theo |
| GET | `/student/home/classes?tab=ONGOING\|COMPLETED` | Trang chủ: card Lớp đang học (kèm tiến độ `x/y buổi`) |
| GET | `/student/home/schedule?month=2026-12` | Trang chủ: lịch tháng (danh sách buổi theo ngày) |
| GET | `/courses?keyword&languageId&levelId&durationMonths&format&feeMin&feeMax&page&size&sort` | Danh mục khóa học |
| GET | `/courses/{courseId}` | Chi tiết khóa học (tổng quan) |
| GET | `/courses/{courseId}/classes` | Drawer chọn lớp + bảng lớp ở trang Chi tiết |
| GET | `/student/classes/{classId}/eligibility` | Trước khi mở Modal xác nhận đăng ký: `{ canRegister, reasonCode, warnings[] }` |
| POST | `/student/registrations` `{ classId }` | Nút Đăng ký → 201 `{ code, status, warnings[] }` |
| GET | `/student/registrations?tab=CURRENT\|HISTORY&page&size` | Lớp đã đăng ký & Lịch sử; trả kèm `canCancel` cho từng dòng |
| GET | `/student/registrations/recent?limit=4` | Trang chủ: Đơn đăng ký gần đây |
| POST | `/student/registrations/{id}/cancel` | Nút Hủy đăng ký |
| GET / PUT | `/student/profile` | Hồ sơ học viên (kèm 2 chỉ số: số lớp đang học, số đơn đã hoàn tất) |
| PUT | `/student/password` | Đổi mật khẩu |

`GET /courses/**` để công khai (chưa đăng nhập vẫn xem được). Nếu request **có** access token của học viên thì mỗi lớp trả thêm `myRegistrationStatus` để FE đổi nút thành "Đã đăng ký".

### 6.3. Nhân viên
| Method | Endpoint | Màn hình FE |
|---|---|---|
| GET | `/admin/statistics/overview?languageId&levelId&startFrom&startTo` | Thống kê: 4 KPI |
| GET | `/admin/statistics/classes?…cùng bộ lọc&page&size&sort` | Thống kê: bảng sĩ số & tỷ lệ lấp đầy |
| GET / POST | `/admin/courses`, `/admin/courses` | Quản lý khóa học: danh sách / tạo |
| GET / PUT / DELETE | `/admin/courses/{id}` | Xem / sửa / xóa khóa |
| GET | `/admin/teachers/options`, `/admin/rooms` | Dropdown trong Modal lớp học (giảng viên chỉ gồm người đang làm việc) |
| GET | `/admin/teachers?keyword&active&page&size&sort` | Danh sách giảng viên có phân trang (kèm `classCount`) |
| GET | `/admin/teachers/{id}` | Chi tiết giảng viên |
| POST / PUT | `/admin/teachers`, `/admin/teachers/{id}` | Tạo / sửa `{fullName, email?, phone?, active?}`; email trùng → 409 `TEACHER_EMAIL_EXISTS` |
| DELETE | `/admin/teachers/{id}` | Chỉ xóa khi chưa có lớp (409 `TEACHER_HAS_CLASSES`); muốn giữ lịch sử thì đặt `active=false`. Giảng viên đã nghỉ không được gán vào lớp (409 `TEACHER_INACTIVE`) |
| GET / POST | `/admin/classes?courseId&teacherId&status&keyword`, `/admin/classes` | Quản lý lớp: danh sách / tạo |
| GET / PUT / DELETE | `/admin/classes/{id}` | Xem / sửa / xóa lớp |
| PATCH | `/admin/classes/{id}/open` `{ isOpen }` | Mở / ngừng nhận đăng ký |
| POST | `/admin/classes/conflict-check` | Modal lớp học: kiểm tra trùng lịch **trực tiếp** khi đổi giảng viên/phòng/thứ/giờ (không lưu) |
| GET | `/admin/classes/{id}/students` | Drawer "DS HV" |
| GET | `/admin/registrations?status&keyword&classId&page&size&sort` | Duyệt đăng ký: bảng |
| GET | `/admin/registrations/counts` | Số đếm trên các Tab + badge Sidebar |
| POST | `/admin/registrations/{id}/confirm` | Nút Xác nhận |
| POST | `/admin/registrations/{id}/reject` `{ reason }` | Modal Từ chối |
| GET | `/admin/students?keyword&page&size` | Danh sách học viên |
| GET | `/admin/students/{id}` | Drawer chi tiết học viên (hồ sơ + toàn bộ đơn) |

---

## 7. Nghiệp vụ chi tiết từng feature

### 7.1. `clazz` — Tạo / sửa lớp & kiểm tra trùng lịch

**Hai lớp A, B bị coi là trùng khi thỏa CẢ BA điều kiện:**
1. Khoảng ngày giao nhau: `A.startDate <= B.endDate && B.startDate <= A.endDate`.
2. Có ít nhất một thứ chung trong tuần.
3. Ở thứ chung đó, khung giờ giao nhau: `A.start < B.end && B.start < A.end`.

**Áp dụng cho:** cùng giảng viên, **hoặc** cùng phòng (bỏ qua nếu phòng `is_online = true`). Không so với chính lớp đang sửa.

**Truy vấn** (trong `ClassRepository`, chạy cho từng ngày học của lớp mới, tối đa 7 lần):
```java
@Query("""
  select distinct c from ClassEntity c join c.schedules s
  where c.id <> :excludeId
    and c.teacher.id = :teacherId
    and c.startDate <= :newEnd and c.endDate >= :newStart
    and s.dayOfWeek = :day
    and s.startTime < :endTime and s.endTime > :startTime
  """)
List<ClassEntity> findTeacherConflicts(Long excludeId, Long teacherId, LocalDate newStart, LocalDate newEnd,
                                       DayOfWeekVn day, LocalTime startTime, LocalTime endTime);
// findRoomConflicts tương tự với c.room.id = :roomId
```
Lớp mới có `excludeId = -1`. Kết quả gom thành danh sách `ConflictDto { type: TEACHER|ROOM, classCode, dayOfWeek, startTime, endTime }` để FE hiển thị trong Alert.

**Luồng `createClass` / `updateClass` (`@Transactional`):**
1. Validate DTO (xem bảng edge case B).
2. Tính `endDate = ScheduleCalculator.computeEndDate(startDate, days, course.totalSessions)`.
3. **Khóa bi quan** giảng viên và phòng theo thứ tự id tăng dần để tránh deadlock: `teacherRepository.findByIdForUpdate(id)` (`@Lock(PESSIMISTIC_WRITE)`), rồi `roomRepository.findByIdForUpdate(id)`. Nhờ vậy 2 nhân viên cùng tạo lớp cho một giảng viên sẽ phải xếp hàng, người sau thấy lớp của người trước.
4. Chạy `ScheduleConflictChecker`. Có trùng → ném `TEACHER_SCHEDULE_CONFLICT` / `ROOM_SCHEDULE_CONFLICT` kèm danh sách xung đột trong `details`.
5. Lưu lớp + lịch học.

`POST /admin/classes/conflict-check` dùng lại bước 2 và 4, **không** khóa và không lưu: chỉ để FE báo sớm. Khi lưu thật vẫn kiểm tra lại (bước 3–4), vì giữa lúc kiểm tra và lúc lưu có thể có người khác tạo lớp.

**Quy tắc sửa lớp khi đã có học viên** (`confirmedCount > 0` hoặc có đơn `PENDING`):
- **Không** được đổi: khóa học, ngày khai giảng, thứ học, khung giờ → `CLASS_LOCKED_FIELDS`.
- **Được** đổi: giảng viên, phòng (vẫn kiểm tra trùng lịch), sĩ số tối đa (`>= confirmedCount`, nếu không → `MAX_BELOW_CONFIRMED`), trạng thái mở/đóng.

**Xóa lớp:** chỉ khi chưa từng có đơn nào (kể cả đơn đã hủy/từ chối, vì có khóa ngoại) → nếu có thì `CLASS_HAS_REGISTRATIONS`, FE gợi ý "Ngừng nhận đăng ký".

**Trạng thái suy ra** (`ClassStatusResolver`, không lưu DB):
| Trạng thái | Điều kiện |
|---|---|
| `UPCOMING` | `today < startDate` |
| `ONGOING` | `startDate <= today <= endDate` |
| `ENDED` | `today > endDate` |
| `acceptingRegistration` | `isOpen && today < startDate && confirmedCount < maxStudents && !course.deleted` |

Bộ lọc "Trạng thái" ở trang Quản lý lớp lọc theo 3 trạng thái trên bằng Specification so sánh ngày.

### 7.2. `course` — Khóa học
- `code` chuẩn hóa `trim().toUpperCase()`, khớp `^[A-Z0-9-]{3,20}$`, duy nhất (kể cả với khóa đã xóa mềm, vì UNIQUE ở DB).
- `levelId` bắt buộc, tồn tại; nếu request gửi kèm `languageId` thì phải khớp `level.language.id` → `LEVEL_LANGUAGE_MISMATCH`.
- `durationMonths ∈ {2, 3, 4, 6}`, `totalSessions` 1..200, `fee` 0..100.000.000 (bội số của 1.000), `defaultMaxStudents` 1..100.
- **Khi khóa đã có lớp:** không cho đổi `totalSessions` (sẽ làm sai `end_date` các lớp) và `levelId` → `COURSE_LOCKED_FIELDS`. Được đổi tên, mô tả, học phí, hình thức.
- **Đổi học phí** chỉ ảnh hưởng hiển thị; DB không lưu học phí tại thời điểm đăng ký. Đã ghi nhận là giới hạn (xem mục 10).
- **Xóa:** còn lớp (bất kỳ) → `COURSE_HAS_CLASSES`; không còn → xóa mềm `is_deleted = true`.
- Danh sách cho học viên kèm `openClassCount`: đếm bằng **một** truy vấn gộp cho cả trang, không đếm từng khóa:
```java
@Query("""
  select c.course.id as courseId, count(c) as openCount from ClassEntity c
  where c.course.id in :ids and c.isOpen = true and c.startDate > :today
    and c.confirmedCount < c.maxStudents
  group by c.course.id
  """)
List<CourseOpenCount> countAccepting(Collection<Long> ids, LocalDate today);
```

### 7.3. `registration` — Đăng ký (học viên)

**`RegistrationEligibilityChecker.check(studentId, classId)`** dùng chung cho endpoint `eligibility` và cho bước tạo đơn. Kiểm tra theo thứ tự, gặp lỗi đầu tiên thì dừng:

| # | Điều kiện | Lỗi |
|---|---|---|
| 1 | Lớp tồn tại, khóa học chưa bị xóa | `NOT_FOUND` |
| 2 | `isOpen = true` | `CLASS_NOT_OPEN` |
| 3 | `today < startDate` | `CLASS_ALREADY_STARTED` |
| 4 | `confirmedCount < maxStudents` | `CLASS_FULL` |
| 5 | Học viên chưa có đơn `PENDING`/`CONFIRMED` cho lớp này | `ALREADY_REGISTERED` |
| 6 | Lịch lớp này trùng lớp học viên đang có đơn `PENDING`/`CONFIRMED` (cùng thuật toán 7.1, so theo học viên) | **Chặn** `STUDENT_SCHEDULE_CONFLICT` (409) |
| 7 | Học viên đang có đơn hiệu lực ở lớp khác **cùng khóa** | **Chặn** `SAME_COURSE_REGISTERED` (409) |

**`createRegistration`** — vì sao phải tách 2 lớp:
`DataIntegrityViolationException` xảy ra **bên trong** một `@Transactional` sẽ đánh dấu transaction đó rollback-only, không thể thử lại trong cùng transaction. Nên:
```java
// RegistrationService (KHÔNG @Transactional): vòng thử lại khi trùng MÃ đơn
public CreateRegistrationResult register(Long studentId, Long classId) {
    for (int attempt = 1; attempt <= 5; attempt++) {
        try {
            return registrationTxService.createOnce(studentId, classId); // @Transactional(REQUIRES_NEW)
        } catch (DataIntegrityViolationException e) {
            String c = ConstraintNames.of(e);
            if (ConstraintNames.REGISTRATION_CODE.equals(c)) continue;          // trùng mã → sinh mã khác
            if (ConstraintNames.REGISTRATION_ACTIVE.equals(c))
                throw new BusinessException(ErrorCode.ALREADY_REGISTERED);        // double-click / 2 tab
            throw e;
        }
    }
    throw new BusinessException(ErrorCode.INTERNAL_ERROR);
}

// RegistrationTxService.createOnce (@Transactional)
//   1. eligibility = checker.check(studentId, classId) → lỗi thì ném, cảnh báo thì giữ lại
//   2. reg = new Registration(code = codeGenerator.registrationCode(today), status = PENDING, registeredAt = now)
//   3. repository.saveAndFlush(reg)   // flush ngay để UNIQUE nổ trong lần thử này
//   4. return { code, status, warnings }
```
Bước 5 trong bảng trên chỉ là kiểm tra sớm để báo lỗi đẹp; **thứ thực sự chặn** đặt trùng lớp là `uk_registrations_active` trong DB (2 request song song đều qua bước 5, nhưng chỉ một bản ghi lưu được).

**Không** tăng `confirmedCount` khi đăng ký (D1), nên tạo đơn không cần khóa lớp.

### 7.4. `registration` — Hủy đăng ký (học viên)
`POST /student/registrations/{id}/cancel` (`@Transactional`):
1. Tìm đơn theo `id` **và** `studentId` của người gọi; không thấy → 404.
2. `status ∉ {PENDING, CONFIRMED}` → `INVALID_REGISTRATION_STATE`.
3. `today >= class.startDate` → `CANCEL_DEADLINE_PASSED`.
4. Nếu đang `CONFIRMED` → `classEntity.decreaseConfirmed()` (lớp có `@Version`).
5. `status = CANCELLED`, `cancelledAt = now`.
6. Commit. `ObjectOptimisticLockingFailureException` trên `Registration` (nhân viên vừa duyệt/từ chối cùng lúc) → `CONCURRENT_UPDATE`, FE tải lại danh sách.

`canCancel` trả về trong danh sách = điều kiện 2 và 3, để FE bật/tắt nút mà không tự tính.

### 7.5. `registration` — Xác nhận (nhân viên): bài toán "slot cuối cùng"

```java
// RegistrationApprovalService (KHÔNG @Transactional) — thử lại khi xung đột version của LỚP
public RegistrationDto confirm(Long registrationId, Long staffId) {
    for (int attempt = 1; attempt <= 3; attempt++) {
        try {
            return approvalTx.confirmOnce(registrationId, staffId);   // @Transactional
        } catch (ObjectOptimisticLockingFailureException e) {
            if (e.getPersistentClass() == Registration.class)          // đơn vừa bị người khác xử lý
                throw new BusinessException(ErrorCode.CONCURRENT_UPDATE);
            // lớp vừa có người khác cập nhật (thường là duyệt đơn khác) → đọc lại và thử lại
        }
    }
    throw new BusinessException(ErrorCode.CONCURRENT_UPDATE);
}

// confirmOnce (@Transactional)
Registration r = registrationRepository.findById(id).orElseThrow(NOT_FOUND);
if (r.getStatus() != PENDING) throw INVALID_REGISTRATION_STATE;
ClassEntity c = r.getClazz();
if (today.isAfter(c.getStartDate())) throw CLASS_ALREADY_STARTED;
c.increaseConfirmed();          // ném CLASS_FULL nếu confirmedCount >= maxStudents
r.confirm(staffId, now);        // status = CONFIRMED, processedBy, processedAt
// commit: UPDATE classes ... WHERE id=? AND version=?  → người đến sau 0 dòng → OptimisticLock
//         UPDATE registrations ... WHERE id=? AND version=?
```

**Vì sao chặn được:** cả 2 nhân viên duyệt 2 đơn khác nhau của lớp `24/25` đều phải UPDATE **cùng một dòng `classes`** (tăng `confirmed_count`). Người commit sau bị lệch `version` → service đọc lại → thấy `25/25` → `CLASS_FULL`. Nếu vì lý do nào đó code bị sửa sai, ràng buộc `chk_classes_count` trong DB vẫn chặn vượt sĩ số.

**Không** kiểm tra `isOpen` khi xác nhận: `isOpen` chỉ chặn đơn **mới**; đơn đã nộp trước khi đóng vẫn được duyệt.

### 7.6. `registration` — Từ chối (nhân viên)
- Chỉ đơn `PENDING`; `reason` bắt buộc, `trim()` không rỗng, tối đa 255 ký tự (khớp `chk_registrations_reject`).
- `status = REJECTED`, lưu `rejectReason`, `processedBy`, `processedAt`. Không đụng `confirmedCount`.
- Sau khi bị từ chối, `active_class_id` thành NULL nên học viên **được đăng ký lại** lớp đó.

### 7.7. `registration/job` — `RegistrationLifecycleJob`
`@Scheduled(cron = "0 5 0 * * *", zone = "Asia/Ho_Chi_Minh")`, mỗi bước là một câu UPDATE hàng loạt trong transaction riêng, chạy lại nhiều lần vẫn cho cùng kết quả (idempotent):
1. `PENDING` của lớp có `startDate <= today` → `CANCELLED`, `cancelledAt = now` (D7).
2. `CONFIRMED` của lớp có `endDate < today` → `COMPLETED`. Không đổi `confirmedCount` (D2 đã tính cả `COMPLETED`).
3. Cập nhật hàng loạt **không** đi qua `@Version` → sau khi job chạy, tăng `version` của các lớp bị ảnh hưởng (`UPDATE classes SET version = version + 1 WHERE id IN (...)`) để các thao tác đang mở trên giao diện bị buộc tải lại.

Khi ứng dụng khởi động, chạy job này một lần (`ApplicationReadyEvent`) để bù những ngày server tắt.

### 7.8. `statistics` — Thống kê
- **Bảng theo lớp:** một truy vấn JPQL `GROUP BY` trả projection, bộ lọc `languageId`, `levelId`, `startFrom`, `startTo` (cả hai đầu tính bao gồm):
```java
select new ...ClassStatRow(c.id, co.name, c.code, lg.name, lv.name, c.startDate,
       sum(case when r.status = 'PENDING' then 1 else 0 end),
       c.confirmedCount, c.maxStudents)
from ClassEntity c join c.course co join co.level lv join lv.language lg
left join Registration r on r.clazz = c
where (:languageId is null or lg.id = :languageId) and ...
group by c.id, co.name, c.code, lg.name, lv.name, c.startDate, c.confirmedCount, c.maxStudents
```
  `fillRate = confirmedCount * 100.0 / maxStudents`, làm tròn 1 chữ số. Sắp xếp cho phép theo `fillRate`, `startDate`, `pending`.
- **4 KPI** (cùng bộ lọc): tổng `confirmed` (học viên), tổng đơn `PENDING`, số lớp `acceptingRegistration`, tỷ lệ lấp đầy có trọng số (D10). Bộ lọc không ra lớp nào → trả `0`, **không** trả `NaN` / chia cho 0.
- `startFrom > startTo` → 400 `VALIDATION_ERROR`.

### 7.9. `studenthome` — Trang chủ học viên
- Lớp "đang học" = đơn `CONFIRMED` có lớp `ONGOING` hoặc `UPCOMING`; "đã hoàn thành" = đơn `COMPLETED`.
- `summary`:
  - `sessionsThisWeek`: số buổi từ thứ 2 đến chủ nhật của tuần hiện tại, của các lớp đang học.
  - `nextSession`: buổi sớm nhất có `ngày + giờ kết thúc > now` (buổi đang diễn ra vẫn tính là "tiếp theo"); không có → `null`.
- `classes`: mỗi lớp kèm `completedSessions` / `totalSessions` từ `ScheduleCalculator` (không có điểm danh, không trừ ngày lễ — ghi rõ trong mục 10).
- `schedule?month=`: chỉ chấp nhận tháng trong khoảng ±12 tháng so với hiện tại (chặn request sinh dữ liệu vô hạn); trả `[{ date, sessions: [{ startTime, endTime, classCode, roomName }] }]`.

### 7.10. `user` — Hồ sơ & danh sách học viên
- Cập nhật hồ sơ: email (chuẩn hóa chữ thường), SĐT đúng 10 chữ số bắt đầu bằng 0, ngày sinh trong quá khứ và tuổi từ 6 đến 100. Trùng email/SĐT với **người khác** → `EMAIL_EXISTS` / `PHONE_EXISTS` (trùng với chính mình thì bỏ qua).
- Học viên **không** được sửa `code`, `role`, `isActive`.
- `GET /admin/students/{id}` trả hồ sơ + toàn bộ đơn (mọi trạng thái) sắp theo `registeredAt` giảm dần, dùng `@EntityGraph` lấy lớp và khóa trong một lần.

---

## 8. Lọc & tìm kiếm bằng Specification

### 8.1. Quy ước
- Mỗi feature có lớp `XxxSpecification` với các **phương thức tĩnh trả `Specification<Entity>`**, mỗi phương thức trả `null` khi tham số rỗng (Spring Data tự bỏ qua `null` khi ghép).
- Repository kế thừa `JpaSpecificationExecutor<Entity>`.
- Service ghép: `Specification.where(a).and(b).and(c)`.
- Tìm theo từ khóa dùng `SpecUtils.containsIgnoreCase(path, keyword)`: `trim()`, bỏ khi rỗng, **escape `%` và `_`** rồi bọc `%...%`, so sánh `lower()`.
- Khi Specification có `join` tới quan hệ một-nhiều, gọi `query.distinct(true)` để không nhân bản dòng.
- `sort` chỉ nhận các trường trong whitelist; trường lạ → 400 (tránh lỗi `PropertyReferenceException` thành 500).

### 8.2. Ví dụ `CourseSpecification`
```java
public final class CourseSpecification {
    public static Specification<Course> keyword(String kw) {           // tên hoặc mã khóa
        if (!StringUtils.hasText(kw)) return null;
        return (root, q, cb) -> cb.or(
            SpecUtils.containsIgnoreCase(cb, root.get("name"), kw),
            SpecUtils.containsIgnoreCase(cb, root.get("code"), kw));
    }
    public static Specification<Course> language(Long languageId) {
        return languageId == null ? null
            : (root, q, cb) -> cb.equal(root.join("level").get("language").get("id"), languageId);
    }
    public static Specification<Course> level(Long levelId) {
        return levelId == null ? null : (root, q, cb) -> cb.equal(root.get("level").get("id"), levelId);
    }
    public static Specification<Course> durationMonths(Integer m) { ... }
    public static Specification<Course> format(CourseFormat f) { ... }
    public static Specification<Course> feeBetween(BigDecimal min, BigDecimal max) {
        if (min == null && max == null) return null;
        return (root, q, cb) -> min == null ? cb.le(root.get("fee"), max)
                              : max == null ? cb.ge(root.get("fee"), min)
                              : cb.between(root.get("fee"), min, max);
    }
}
```
Service kiểm tra trước: `feeMin > feeMax` → 400; `levelId` không thuộc `languageId` → `LEVEL_LANGUAGE_MISMATCH`.

### 8.3. Danh sách Specification
| Specification | Tiêu chí lọc |
|---|---|
| `CourseSpecification` | keyword (tên/mã), languageId, levelId, durationMonths, format, feeMin/feeMax, `hasAcceptingClass` (tùy chọn, dùng `exists` subquery) |
| `ClassSpecification` | keyword (mã lớp), courseId, teacherId, roomId, languageId, `status` (UPCOMING/ONGOING/ENDED theo ngày), `isOpen`, `daysOfWeek` (lớp có học vào các thứ này, `exists` subquery trên `schedules`), `timeOfDay` (Sáng < 12:00, Chiều 12:00–17:59, Tối ≥ 18:00 theo `startTime`) |
| `RegistrationSpecification` | `status` (hoặc tất cả), keyword (mã đơn, họ tên học viên, SĐT, mã lớp), classId, studentId, registeredFrom/To |
| `StudentSpecification` | `role = STUDENT` (luôn có), keyword (họ tên, email, SĐT, mã HV), isActive |

---

## 9. Phân tích Edge case

Mỗi dòng ghi: tình huống → cách xử lý → nơi xử lý. Các dòng đánh dấu ⚡ là tình huống đồng thời, **bắt buộc** có test tích hợp chạy trên MySQL thật.

### A. Tài khoản & xác thực
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| A1 | Email viết hoa/khoảng trắng (`MinhAnh.HV@Example.com `) | Chuẩn hóa `trim().toLowerCase()` trước khi lưu và trước khi tìm | AuthService, UserService |
| A2 | ⚡ 2 người đăng ký cùng email cùng lúc | Kiểm tra sớm để báo lỗi đẹp; `uk_users_email` chặn thật → `EMAIL_EXISTS` | Service + DB |
| A3 | Sai tài khoản và sai mật khẩu | Cùng một lỗi `INVALID_CREDENTIALS`, thời gian phản hồi như nhau | AuthService |
| A4 | Tài khoản bị khóa đăng nhập / đang dùng | Đăng nhập → `ACCOUNT_LOCKED`; đang dùng: refresh tiếp theo bị chặn, access token còn lại hết hạn trong ≤ 15 phút | AuthService |
| A5 | Access token hết hạn khi đang thao tác | Trả `TOKEN_EXPIRED`; FE gọi refresh 1 lần rồi gửi lại request | Filter |
| A6 | ⚡ 2 tab cùng refresh bằng một refresh token | Tab thứ 2 trong 10 giây → `TOKEN_INVALID` (không bị coi là đánh cắp); FE xếp hàng các request khi đang refresh | RefreshTokenService |
| A7 | Refresh token cũ bị dùng lại sau khi đã xoay vòng | `REFRESH_TOKEN_REUSED`, thu hồi toàn bộ phiên của user | RefreshTokenService |
| A8 | ⚡ Sinh mã học viên `HV` + số tăng dần trùng nhau | Lấy `max(code)` rồi +1 trong transaction; `uk_users_code` chặn → thử lại tối đa 3 lần | UserService |
| A9 | Đăng xuất khi access token đã hết hạn | Vẫn thu hồi refresh token qua cookie, trả 200 | AuthController |
| A10 | Đổi mật khẩu trùng mật khẩu cũ / sai mật khẩu cũ | `VALIDATION_ERROR` với `fieldErrors` tương ứng | UserService |
| A11 | Học viên gọi API `/api/admin/**` | 403 `FORBIDDEN` | SecurityConfig |
| A12 | Học viên A sửa `id` trên URL để hủy đơn của B | Tìm theo `id` + `studentId` → 404 | RegistrationService |
| A13 | Token bị sửa `role` thành `STAFF` | Sai chữ ký → `TOKEN_INVALID` | JwtService |

### B. Khóa học & lớp học (nhân viên)
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| B1 | Mã khóa/mã lớp trùng, khác hoa thường (`eng-ielts-65`) | Chuẩn hóa chữ hoa trước khi lưu; UNIQUE ở DB | CourseService, ClassService |
| B2 | Chọn trình độ không thuộc ngôn ngữ | `LEVEL_LANGUAGE_MISMATCH` | CourseService |
| B3 | Xóa khóa đang có lớp | `COURSE_HAS_CLASSES` (kèm số lớp) | CourseService |
| B4 | Đổi số buổi khi khóa đã có lớp | `COURSE_LOCKED_FIELDS` | CourseService |
| B5 | Giờ kết thúc ≤ giờ bắt đầu, hoặc lớp qua nửa đêm | `VALIDATION_ERROR` (khớp `chk_schedule_time`) | DTO validator |
| B6 | Không chọn thứ nào / chọn trùng thứ | Ít nhất 1 thứ; bỏ trùng bằng `Set` | DTO validator |
| B7 | Ngày khai giảng không rơi vào thứ học (VD: thứ 3 nhưng lớp học T2-T4-T6) | `START_DATE_NOT_ON_SCHEDULE` (để `endDate` và tiến độ tính đúng) | ClassService |
| B8 | Ngày khai giảng trong quá khứ khi tạo lớp mới | `VALIDATION_ERROR` | DTO validator |
| B9 | Trùng lịch giảng viên: cùng thứ, giờ giao nhau, khoảng ngày giao nhau | `TEACHER_SCHEDULE_CONFLICT` kèm lớp bị trùng | ScheduleConflictChecker |
| B10 | Cùng giảng viên, cùng thứ, cùng giờ nhưng **khác khoảng ngày** (lớp cũ đã kết thúc) | **Không** trùng | ScheduleConflictChecker |
| B11 | Hai lớp giáp ranh (18:30–20:30 và 20:30–22:00) | **Không** trùng (so sánh `<` chặt) | ScheduleCalculator |
| B12 | Trùng phòng nhưng là `Online (Zoom)` | Bỏ qua kiểm tra phòng | ScheduleConflictChecker |
| B13 | Sửa lớp: so với chính nó | Loại `excludeId = id của lớp đang sửa` | ClassRepository |
| B14 | ⚡ 2 nhân viên cùng tạo 2 lớp trùng lịch một giảng viên | Khóa bi quan dòng giảng viên/phòng (thứ tự id tăng dần) → người sau thấy lớp của người trước → báo trùng | ClassService |
| B15 | Kiểm tra trực tiếp trên Modal báo "không trùng" nhưng lúc lưu đã trùng | Luôn kiểm tra lại khi lưu (B14) | ClassService |
| B16 | Giảm sĩ số tối đa xuống dưới số đã xác nhận | `MAX_BELOW_CONFIRMED` | ClassService |
| B17 | Sĩ số tối đa vượt sức chứa phòng | `MAX_EXCEEDS_ROOM` (bỏ qua với phòng online) | ClassService |
| B18 | Đổi lịch/ngày khai giảng/khóa khi lớp đã có học viên | `CLASS_LOCKED_FIELDS` | ClassService |
| B19 | Xóa lớp đã có đơn | `CLASS_HAS_REGISTRATIONS`, gợi ý ngừng nhận đăng ký | ClassService |
| B20 | Gán giảng viên đã nghỉ (`is_active = false`) | `VALIDATION_ERROR` | ClassService |
| B21 | ⚡ 2 nhân viên cùng sửa một lớp | `@Version` trên `ClassEntity` → người sau `CONCURRENT_UPDATE` | GlobalExceptionHandler |

### C. Đăng ký (học viên)
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| C1 | ⚡ **Đặt trùng lớp**: bấm Đăng ký 2 lần nhanh, hoặc 2 tab cùng lúc | Kiểm tra sớm (C-#5); `uk_registrations_active` chặn thật → `ALREADY_REGISTERED`; chỉ 1 đơn được tạo | RegistrationService + DB |
| C2 | Đăng ký lại lớp sau khi đã hủy / bị từ chối | Cho phép (đơn cũ không còn hiệu lực, `active_class_id = NULL`) | DB |
| C3 | Đăng ký lớp đã đầy (`confirmedCount = max`) | `CLASS_FULL`; FE đã khóa nút nhưng BE vẫn phải chặn | EligibilityChecker |
| C4 | Đăng ký lớp còn 1 chỗ nhưng đã có 5 đơn chờ | **Cho phép** (D1); ai được duyệt trước thì có chỗ | — |
| C5 | Đăng ký lớp đã ngừng nhận / đã khai giảng / khóa bị xóa | `CLASS_NOT_OPEN` / `CLASS_ALREADY_STARTED` / `NOT_FOUND` | EligibilityChecker |
| C6 | Lịch lớp mới trùng lớp mình đang học | **Không cho đăng ký**: 409 `STUDENT_SCHEDULE_CONFLICT`, message nêu mã lớp bị trùng (D4) | EligibilityChecker |
| C7 | Đăng ký 2 lớp khác nhau của cùng một khóa | **Không cho đăng ký**: 409 `SAME_COURSE_REGISTERED` (D5) | EligibilityChecker |
| C8 | ⚡ Trùng mã đơn `DK-…` ngẫu nhiên | Bắt `uk_registrations_code`, sinh mã khác, thử lại tối đa 5 lần trong transaction mới | RegistrationService |
| C9 | Tài khoản STAFF gọi API đăng ký | 403 (chỉ `ROLE_STUDENT`) | SecurityConfig |
| C10 | `classId` không tồn tại / không phải số | 404 / 400 | Controller, Service |
| C11 | Đăng ký đúng lúc nửa đêm ngày khai giảng | So sánh theo `LocalDate.now(clock)` múi `Asia/Ho_Chi_Minh`, không theo giờ client | EligibilityChecker |

### D. Hủy đăng ký
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| D1 | Hủy đúng ngày khai giảng hoặc sau đó | `CANCEL_DEADLINE_PASSED` | RegistrationService |
| D2 | Hủy đơn đã `REJECTED` / `CANCELLED` / `COMPLETED` | `INVALID_REGISTRATION_STATE` | RegistrationService |
| D3 | Hủy đơn `CONFIRMED` | Giảm `confirmedCount` trong cùng transaction → chỗ trống mở lại cho người khác | RegistrationService |
| D4 | ⚡ Học viên hủy đúng lúc nhân viên bấm Xác nhận | `@Version` trên `Registration` → một bên thành công, bên kia `CONCURRENT_UPDATE`; sĩ số luôn đúng vì cả hai cùng đi qua `ClassEntity` | Service + JPA |
| D5 | Bấm hủy 2 lần | Lần 2 thấy `CANCELLED` → `INVALID_REGISTRATION_STATE` (FE coi như đã hủy) | RegistrationService |

### E. Duyệt / Từ chối (nhân viên)
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| E1 | ⚡ **Slot cuối**: lớp `24/25`, 2 nhân viên duyệt 2 đơn cùng lúc | `@Version` trên `ClassEntity` + thử lại → đơn 1 `CONFIRMED`, đơn 2 `CLASS_FULL`; lớp dừng ở `25/25` | RegistrationApprovalService |
| E2 | ⚡ 2 nhân viên cùng duyệt **cùng một đơn** | `@Version` trên `Registration` → người sau `CONCURRENT_UPDATE` | RegistrationApprovalService |
| E3 | Duyệt đơn không còn `PENDING` | `INVALID_REGISTRATION_STATE` | RegistrationApprovalService |
| E4 | Duyệt khi lớp đã quá ngày khai giảng | `CLASS_ALREADY_STARTED` | RegistrationApprovalService |
| E5 | Duyệt đơn của lớp đã ngừng nhận đăng ký | **Cho phép** (đơn nộp trước khi đóng) | RegistrationApprovalService |
| E6 | Từ chối không có lý do / lý do toàn khoảng trắng / quá 255 ký tự | `VALIDATION_ERROR` | DTO validator |
| E7 | Học viên bị khóa tài khoản trong lúc đơn còn chờ | Vẫn cho nhân viên duyệt hoặc từ chối; không tự động thay đổi | — |
| E8 | Thu tiền rồi mới bấm Xác nhận, lúc đó lớp đã đầy | Quy trình quầy: **bấm Xác nhận trước** (D3). Lỗi `CLASS_FULL` hiện rõ để nhân viên không thu tiền | Quy trình + FE |

### F. Job & thời gian
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| F1 | Đơn `PENDING` đến ngày khai giảng | Job chuyển sang `CANCELLED` | RegistrationLifecycleJob |
| F2 | Lớp kết thúc | Job chuyển `CONFIRMED` → `COMPLETED` | RegistrationLifecycleJob |
| F3 | Server tắt qua đêm, job không chạy | Chạy bù khi khởi động; job idempotent | RegistrationLifecycleJob |
| F4 | Chạy nhiều instance server | Job có thể chạy trùng nhưng vô hại vì idempotent; nếu cần, thêm ShedLock | Ghi chú |
| F5 | Server đặt múi giờ UTC | Mọi so sánh dùng `Clock` múi `Asia/Ho_Chi_Minh`; JDBC đặt `jdbc.time_zone` | ClockConfig |

### G. Tìm kiếm & thống kê
| # | Tình huống | Xử lý | Nơi |
|---|---|---|---|
| G1 | Từ khóa chứa `%`, `_` | Escape trước khi `LIKE` | SpecUtils |
| G2 | `feeMin > feeMax`, `startFrom > startTo` | 400 `VALIDATION_ERROR` | Service |
| G3 | `size = 10000`, `page = -1` | Giới hạn `size ≤ 100`, `page ≥ 0` | `PageableHandlerMethodArgumentResolverCustomizer` |
| G4 | `sort=password` hoặc trường lạ | 400 (whitelist) | Controller |
| G5 | Danh mục 20 khóa → 21 truy vấn đếm lớp (N+1) | Một truy vấn gộp `countAccepting(ids)` | CourseService |
| G6 | Bộ lọc thống kê không ra lớp nào | KPI trả 0, không chia cho 0 | StatisticsService |
| G7 | Khóa đã xóa mềm vẫn hiện | `@SQLRestriction("is_deleted = false")` trên `Course` | Entity |

---

## 10. Giới hạn đã biết (ghi vào báo cáo)
1. **Không lưu học phí tại thời điểm đăng ký.** Đổi học phí khóa sẽ đổi giá hiển thị ở mọi đơn cũ. Cách khắc phục nếu cần: thêm cột `fee_snapshot` vào `registrations`.
2. **Không quản lý thanh toán** (D3). "Đã xác nhận" được hiểu là đã đóng tiền.
3. **Tiến độ học** tính theo lịch, không có điểm danh, không trừ ngày nghỉ lễ.
4. **Đổi mật khẩu / khóa tài khoản** không chặn ngay access token trên thiết bị khác; chúng tự hết hạn trong tối đa 15 phút.
5. **Đơn chờ không giữ chỗ** (D1) nên có thể có nhiều đơn chờ hơn số chỗ còn lại; nhân viên xử lý theo thứ tự thời gian đăng ký.

---

## 11. Kế hoạch kiểm thử tối thiểu

**Unit test**
- `ScheduleCalculator`: `computeEndDate` (lớp T7-CN, lớp bắt đầu giữa tuần), `overlaps` (giáp ranh, lồng nhau, trùng hoàn toàn), `completedSessions` (trước khai giảng = 0, sau kết thúc = tổng số buổi).
- `ScheduleConflictChecker`: các trường hợp B9–B13.
- `RegistrationEligibilityChecker`: từng dòng trong bảng 7.3.
- `ClassEntity.increaseConfirmed/decreaseConfirmed`: biên 0 và `maxStudents`.

**Integration test (Testcontainers MySQL, dữ liệu seed của `lingocenter.sql`)**
- ⚡ **E1:** lớp `IELTS-K14-02` (24/25) có 2 đơn chờ. Dùng `ExecutorService` 2 luồng + `CountDownLatch` gọi `confirm` cùng lúc → đúng 1 thành công, 1 `CLASS_FULL`, `confirmed_count = 25`.
- ⚡ **C1:** 10 luồng cùng đăng ký một lớp cho cùng một học viên → đúng 1 đơn được tạo, 9 lỗi `ALREADY_REGISTERED`.
- ⚡ **B14:** 2 luồng cùng tạo 2 lớp trùng lịch cho cùng giảng viên → đúng 1 lớp được tạo.
- ⚡ **D4:** hủy và xác nhận cùng lúc trên một đơn → `confirmed_count` cuối cùng khớp đúng trạng thái đơn.
- Luồng JWT: login → gọi API → logout → dùng lại access token cũ phải bị 401 `TOKEN_REVOKED`; refresh token cũ dùng lại sau xoay vòng → `REFRESH_TOKEN_REUSED`.
- Phân quyền: học viên gọi `/api/admin/**` → 403; học viên A hủy đơn của B → 404.
- Job: đặt `Clock` sang ngày khai giảng → đơn `PENDING` thành `CANCELLED`; sang sau `endDate` → `CONFIRMED` thành `COMPLETED`.

---

## 12. Thứ tự triển khai (dành cho AI Agent)
1. **Nền tảng:** khởi tạo dự án, Flyway `V1__init.sql` + `V2__seed.sql` từ `lingocenter.sql`, `common/` (response, `ErrorCode`, `GlobalExceptionHandler`, `ClockConfig`, `SpecUtils`, `ScheduleCalculator`, `CodeGenerator`).
2. **Bảo mật:** `auth` + `common/security` (JWT, filter, blacklist, refresh xoay vòng), `SecurityConfig`. Test luồng đăng nhập → refresh → đăng xuất.
3. **Danh mục:** `catalog`, `teacher`, `room`, `notification`.
4. **Đào tạo:** `course` (+ Specification), `clazz` (+ `ScheduleConflictChecker`, khóa bi quan, Specification).
5. **Đăng ký:** `registration` (đăng ký, hủy, duyệt, từ chối, job) + các test đồng thời ⚡.
6. **Tổng hợp:** `statistics`, `studenthome`, `user` (hồ sơ, danh sách học viên).
7. **Hoàn thiện:** Swagger mô tả từng mã lỗi, chạy toàn bộ test, đối chiếu từng màn hình trong FRONTEND.md với API ở mục 6.
