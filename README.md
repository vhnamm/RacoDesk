# RacoDesk — Hệ thống Quản lý Trung tâm Ngoại ngữ (Đề 15)

Ứng dụng web cho một trung tâm ngoại ngữ. **Học viên** xem khóa học, đăng ký lớp, theo dõi lịch học. **Nhân viên** quản lý khóa học, lớp học, giảng viên, duyệt đăng ký và xem thống kê tuyển sinh.

| Phần | Công nghệ | Thư mục |
|---|---|---|
| Backend | Java 21, Spring Boot 4.2 (Spring 7, Security 7, Data JPA, Hibernate 7), MySQL 8, JWT | `backend/racodesk` |
| Frontend | React 19, Vite 8, Ant Design 6, React Router 7, Axios, dayjs, SCSS modules (JavaScript, không TypeScript) | `frontend` |
| CSDL | MySQL 8.0.16+, 12 bảng + dữ liệu mẫu | `database/racodesk.sql` |
| Tài liệu | Markdown | `docs/` |

## Đọc tài liệu theo thứ tự nào?

| Bạn là… | Đọc |
|---|---|
| Người mới / agent mới vào dự án | File này, rồi [`CLAUDE.md`](CLAUDE.md) |
| Cần hiểu nghiệp vụ và thiết kế BE | [`docs/BACKEND.md`](docs/BACKEND.md) |
| Cần biết chính xác JSON của từng API | [`docs/API.md`](docs/API.md) |
| Cần hiểu bảng, ràng buộc, dữ liệu mẫu | [`docs/DATABASE.md`](docs/DATABASE.md) |
| Làm giao diện | [`docs/FRONTEND.md`](docs/FRONTEND.md) |
| Viết/chạy test, báo cáo kiểm thử | [`docs/TESTING.md`](docs/TESTING.md) |

## Chạy dự án

Cần: JDK 21, Node.js 20+, MySQL 8.0.16+.

### 1. Cơ sở dữ liệu

```bash
mysql -u root -p < database/racodesk.sql
```

File này **xóa và tạo lại** toàn bộ 12 bảng trong schema `racodesk` rồi nạp dữ liệu mẫu. Đừng chạy trên DB đã có dữ liệu cần giữ. Chi tiết: [`docs/DATABASE.md`](docs/DATABASE.md).

### 2. Backend (cổng 8080)

```bash
cd backend/racodesk
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Cấu hình đọc từ biến môi trường (có giá trị mặc định cho máy dev, xem `src/main/resources/application.yaml`):

| Biến | Ý nghĩa | Mặc định |
|---|---|---|
| `DB_URL` | JDBC URL | `jdbc:mysql://localhost:3306/racodesk?...` |
| `DB_USERNAME` / `DB_PASSWORD` | Tài khoản MySQL | `root` / (xem `application.yaml`, đặt lại cho máy bạn) |
| `JWT_SECRET` | Khóa ký JWT, ≥ 32 byte | Chỉ có ở `application-dev.yaml` (profile `dev` là mặc định) |

> **Trước khi chia sẻ/commit lên nơi công khai:** mật khẩu DB mặc định và JWT secret dev đang nằm trong `application.yaml` / `application-dev.yaml`. Đưa chúng ra biến môi trường.

Profile `dev` (mặc định) **cố định "hôm nay" là 14/12/2026** để dữ liệu mẫu luôn ra đúng kịch bản. Muốn dùng ngày thật, để trống `app.fixed-date`.

### 3. Frontend (cổng 5173)

```bash
cd frontend
npm install
npm run dev                     # http://localhost:5173
```

FE gọi BE ở `http://localhost:8080/api`. Đổi bằng biến `VITE_API_URL`. BE chỉ cho phép CORS từ `http://localhost:5173` (`app.cors.allowed-origins`).

### Tài khoản mẫu (mật khẩu: `12345678`)

| Vai trò | Đăng nhập bằng email | Ghi chú |
|---|---|---|
| Học viên | `minhanh@gmail.com` | HV202801 – Nguyễn Minh Anh, có đơn ở đủ các trạng thái |
| Nhân viên | `staff1@gmail.com` | NV202604 – Lê Hoàng Bảo |

Đăng nhập được bằng **email hoặc số điện thoại**. Các học viên khác: `hv202802@example.com` … `hv202835@example.com`. Nhân viên thứ hai: `huong.pt@lingocenter.vn`.

## Chức năng

**Học viên:** đăng ký/đăng nhập, trang chủ (buổi học tiếp theo, lịch tháng, tiến độ, thông báo, đơn gần đây), danh mục khóa học có lọc, chi tiết khóa + danh sách lớp, đăng ký lớp, hủy đăng ký, lớp đã đăng ký & lịch sử, hồ sơ, đổi mật khẩu.

**Nhân viên:** thống kê tuyển sinh (KPI + bảng lấp đầy), CRUD khóa học, CRUD giảng viên, CRUD lớp học (kiểm tra trùng giảng viên/phòng trực tiếp), duyệt/từ chối đăng ký, danh sách học viên.

## Các quy tắc nghiệp vụ quan trọng (tóm tắt)

- Đơn đăng ký **không giữ chỗ**; sĩ số chỉ tăng khi nhân viên **Xác nhận**. Lớp `24/25` có 2 đơn chờ thì chỉ duyệt được 1 đơn.
- Học viên **không** đăng ký được: lớp đã đầy / đã ngừng nhận / đã khai giảng, lớp đã đăng ký, **lớp trùng lịch** với lớp mình đang học hoặc chờ duyệt, lớp **cùng khóa** với một đơn còn hiệu lực.
- Hủy đăng ký được khi `hôm nay < ngày khai giảng`.
- Mỗi ngày một job: hủy đơn chờ của lớp đã tới ngày khai giảng, chuyển đơn đã xác nhận của lớp đã kết thúc sang hoàn thành.

Danh sách đầy đủ các quyết định D1–D13: [`docs/BACKEND.md` mục 0](docs/BACKEND.md).

## Cấu trúc thư mục

```text
.
├── backend/racodesk/          # Spring Boot (package com.hnv.racodesk, chia theo feature)
├── frontend/                  # React + Vite
├── database/racodesk.sql      # schema 12 bảng + dữ liệu mẫu (đặt lại DB)
├── docs/                      # BACKEND.md, API.md, DATABASE.md, FRONTEND.md, TESTING.md
├── CLAUDE.md                  # quy ước cho AI agent / người mới
└── README.md
```

## Kiểm thử

```bash
cd backend/racodesk && ./mvnw test      # 50 test tích hợp, chạy trên MySQL thật (schema racodesk)
cd frontend && npm run lint && npm run build
```

Test BE ghi dữ liệu tạm vào DB thật và tự dọn. Cần MySQL đang chạy và DB đã nạp từ `database/racodesk.sql`. Chi tiết: [`docs/TESTING.md`](docs/TESTING.md).

## Giới hạn đã biết

Không lưu học phí tại thời điểm đăng ký, không quản lý thanh toán, tiến độ học tính theo lịch (không điểm danh), refresh token không xoay vòng, mã đơn đăng ký trùng ngẫu nhiên chưa có vòng thử lại. Xem [`docs/BACKEND.md` mục 10](docs/BACKEND.md).
