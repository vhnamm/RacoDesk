# CLAUDE.md — Quy ước làm việc trong dự án RacoDesk

Dành cho AI agent (Claude Code và các team khác) và người mới. Đọc [`README.md`](README.md) trước để biết dự án là gì và chạy thế nào. File này nói **làm việc ở đây theo cách nào**.

## Bản đồ nhanh

| Cần | Ở đâu |
|---|---|
| Nghiệp vụ, quyết định D1–D13, edge case | `docs/BACKEND.md` |
| Hình dạng JSON mọi API | `docs/API.md` |
| Bảng, ràng buộc, dữ liệu mẫu | `docs/DATABASE.md`, `database/racodesk.sql` |
| Giao diện từng màn hình, design system | `docs/FRONTEND.md` |
| Test | `docs/TESTING.md`, `backend/racodesk/src/test` |

Khi tài liệu và code mâu thuẫn: **code là sự thật hiện tại**; hãy sửa tài liệu cho khớp (hoặc báo người dùng nếu code có vẻ sai).

## Lệnh thường dùng

```bash
# Backend (thư mục backend/racodesk)
./mvnw spring-boot:run          # chạy cổng 8080
./mvnw test                     # 50 test tích hợp trên MySQL thật
./mvnw -q test-compile          # chỉ biên dịch (nhanh)

# Frontend (thư mục frontend)
npm run dev                     # cổng 5173
npm run lint                    # phải sạch
npm run build                   # phải qua
```

Cổng 8080 bị chiếm = còn một tiến trình BE chạy sót. Tắt đúng tiến trình đang nghe cổng đó, **đừng** `taskkill java.exe` hàng loạt (IDE cũng là Java).

## Nguyên tắc chung

- **Làm đơn giản.** Không thêm lớp trừu tượng, cấu hình hay tính năng chưa được yêu cầu. Người dùng nhiều lần nhắc "đơn giản thôi", "để làm gì" khi thấy thừa (retry loop, `TxService`, `PageResponse` riêng, interface projection, store/adapter ở FE đều đã bị gỡ vì lý do này).
- Hỏi lại khi quyết định thuộc về người dùng; còn lại chọn mặc định hợp lý và nói rõ đã chọn gì.
- Trả lời người dùng bằng **tiếng Việt**. Code, tên biến, tên bảng bằng tiếng Anh; thông báo lỗi và nhãn UI bằng tiếng Việt.
- Không commit/push trừ khi được yêu cầu. Chưa có commit nào cho `backend/`, `database/`, `docs/` mới.
- **Không bao giờ in/ghi lại bí mật** (mật khẩu DB, `JWT_SECRET`) vào chat, log, tài liệu. Hiện chúng còn nằm trong `application.yaml` / `application-dev.yaml` — việc cần làm là đưa ra biến môi trường, không phải sao chép đi chỗ khác.
- Thao tác phá hủy (xóa dữ liệu DB, chạy lại `racodesk.sql`, kill tiến trình) chỉ làm khi người dùng đồng ý rõ ràng.

## Backend (`backend/racodesk`, package `com.hnv.racodesk`)

**Kiến trúc:** chia theo feature (`auth`, `user`, `catalog`, `teacher`, `room`, `course`, `clazz`, `registration`, `statistics`, `studenthome`, `notification`), mỗi feature `controller → service (interface + impl) → repository`, kèm `entity`, `dto`, `specification` khi cần. `common/` và `security/` dùng chung. Chi tiết: `docs/BACKEND.md` mục 2.

**Quy ước đã chốt:**

- **Phân quyền** bằng `@PreAuthorize("hasRole('STAFF')")` / `hasRole('STUDENT')` đặt trên **controller class**. `/api/auth/**`, `/api/languages/**`, `/api/courses/**` công khai. Lấy người dùng hiện tại bằng `@AuthenticationPrincipal User` (entity `User` implements `UserDetails`); **không** nhận `studentId` từ body/path.
- **Validate bằng annotation** (`@Valid`, `@NotBlank`, `@Pattern`, `@Min`…, và `@MultipleOf` tự viết ở `common/validation`), không viết `if` kiểm tra thủ công trong service nếu annotation làm được. Nghiệp vụ mới ném `BusinessException(ErrorCode.X)`; thêm mã lỗi vào `ErrorCode` (có HTTP status + thông điệp mặc định).
- **DTO là class Lombok**, không phải record. Response: `@Getter @AllArgsConstructor` (+ `static from(entity)`). Request: `@Getter @Setter @NoArgsConstructor` — **không** thêm `@AllArgsConstructor` cho request, vì Jackson 3 sẽ dùng constructor đó và bỏ qua setter chuẩn hóa (trim/chữ hoa/email chữ thường). Việc chuẩn hóa nằm trong setter của DTO.
- **Phân trang:** controller nhận `Pageable`, trả thẳng `Page<DTO>` bọc trong `ApiResponse`. JSON ra `{content, page:{size,number,totalElements,totalPages}}` nhờ `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)`. `size ≤ 100`. `sort` đi qua `SortUtils.sanitize(pageable, WHITELIST, DEFAULT)`; trường lạ → 400.
- **Lọc/tìm kiếm:** `XxxSpecification` (hàm tĩnh trả `Specification` hoặc `null`) ghép bằng `SpecUtils.allOf(...)` (bỏ qua `null`). Từ khóa dùng `SpecUtils.containsIgnoreCase` (đã escape `%` `_`).
- **Thời gian:** luôn `LocalDate.now(clock)` / `LocalDateTime.now(clock)` với bean `Clock`. Cấm `LocalDate.now()` trần. Dev cố định 14/12/2026. **Đừng** đặt `hibernate.jdbc.time_zone` (làm lệch cột `TIME` 1 giờ).
- **Đồng thời:** `@Version` trên `ClassEntity` và `Registration`; khóa bi quan giảng viên rồi phòng khi tạo/sửa lớp; ràng buộc DB `uk_registrations_active`, `chk_classes_count` là lưới an toàn cuối. `GlobalExceptionHandler` đổi tên constraint (`ConstraintNames`) và `ObjectOptimisticLockingFailureException` thành `ErrorCode` đúng. **Không** viết vòng thử lại.
- **Schema do DB quản** (`ddl-auto: validate`, không Flyway). Đổi entity thì phải đổi `database/racodesk.sql` cho khớp **kiểu cột** (cột số nguyên là `INT`; `TINYINT` làm Hibernate báo lỗi validate).
- Entity không bao giờ trả thẳng ra API. `open-in-view: false`; dữ liệu danh sách nạp bằng `@EntityGraph` + `default_batch_fetch_size: 50`.

**Spring Boot 4 / Jackson 3:** nhiều package khác Boot 3 (VD `spring-boot-starter-webmvc`, test starters mới). Khi gặp lỗi lạ, kiểm tra phiên bản thật trong `pom.xml` thay vì nhớ theo Boot 3.

**Test:** `FlowTestBase` dựng tài khoản tạm có `tag` ngẫu nhiên, mọi dữ liệu tạm đặt tên theo tag và được xóa trong `@AfterEach` (đơn đăng ký → lớp → token → user; test giảng viên xóa lớp trước giảng viên). Test chạy trên **DB thật**: đừng để lại dòng rác. Thêm tính năng = thêm test tích hợp cùng feature.

## Frontend (`frontend/src`)

- **JavaScript thuần**, React 19, antd 6, SCSS modules. Không TypeScript.
- **Không có mock, không có store toàn cục, không có lớp chuyển đổi (mapper).** Mỗi trang tự gọi API bằng hook `hooks/useApi.js` và dùng **đúng tên trường BE trả ra** (`fullName`, `languageName`, `totalSessions`, `schedules[]`…). Đừng đổi tên trường ở FE.
- Gọi API qua `src/api/{authApi,catalogApi,studentApi,adminApi}.js` (đều bọc `axiosClient`). `axiosClient` đã bóc `{success,data}` nên `await api.x()` trả thẳng `data`; lỗi reject `{status, code, message, fieldErrors}` → hiển thị `message.error(err.message)`.
- Token truy cập lưu `localStorage` khóa `token`; refresh token là cookie HttpOnly do BE đặt. Gặp 401 `axiosClient` tự refresh một lần rồi gửi lại.
- `AuthContext`: `user = {id, code, fullName, email, phone, role}` (+ `dateOfBirth` cho học viên). Không còn `user.name`.
- Phân trang phía server: đọc `data.content`, `data.page.totalElements`, trang trong URL của BE bắt đầu từ **0**.
- "Hôm nay" của giao diện lịch lấy từ `utils/today.js` (cố định 14/12/2026, khớp BE dev). Đổi cả hai nơi cùng lúc.
- Tên thương hiệu và logo: `constants/brand.js` (**RacoDesk**). Không tự vẽ logo.
- Trước khi báo xong: `npm run lint` và `npm run build` phải sạch. Giao diện chưa được kiểm thử tự động trên trình duyệt; nếu không chạy thử thì nói rõ là chưa chạy thử.

## Việc còn dở / lưu ý

- Đưa DB password và JWT secret khỏi file cấu hình trước khi đẩy lên nơi chung.
- Refresh token **không xoay vòng** (xem `docs/BACKEND.md` mục 5); `TOKEN_REVOKED`, `REFRESH_TOKEN_REUSED` có trong `ErrorCode` nhưng chưa dùng.
- Mã đơn `DK-…` trùng ngẫu nhiên (xác suất cực thấp) hiện trả lỗi chung, chưa thử lại.
- DB đang dùng có thể có tài khoản thử `smokepg-*@example.test` do agent tạo khi kiểm tra; xóa nếu thấy.
