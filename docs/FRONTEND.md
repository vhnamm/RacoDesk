# FRONTEND.md — Đặc tả Kiến trúc & Giao diện LingoCenter Portal / Admin (Đề 15: Hệ thống Quản lý Trung tâm Ngoại ngữ)

> Tài liệu này thay thế hoàn toàn bản FRONTEND.md cũ. Khi có mâu thuẫn với code hoặc tài liệu cũ, làm theo tài liệu này.
> Hệ màu Deep Teal `#0F766E`, font Inter, linh vật cú và layout cũ **không còn dùng nữa**.

---

## 0. Yêu cầu bắt buộc trước khi code

1. **Làm lại từ đầu.** Không sửa chắp vá trên các layout/trang cũ. Xóa hoặc viết lại toàn bộ `StudentLayout.jsx`, `AdminLayout.jsx` và các trang trong `src/pages/` theo đặc tả bên dưới. Có thể giữ lại `src/utils/`, `src/api/`, `src/context/` nếu đúng với mục 4, nhưng phải rà lại cho khớp.
2. **Logo & linh vật lấy từ thư mục `public/`.**
   - Trước khi code, **liệt kê thư mục `public/`** và dùng đúng tên file logo đang có (VD: nếu có `public/logo.png` thì tham chiếu `"/logo.png"`).
   - Gom đường dẫn vào một chỗ: `src/constants/brand.js`
     ```js
     export const BRAND = {
       logo: '/logo.png',           // ← thay bằng đúng tên file trong public/
       name: 'LingoCenter',
     };
     export const MASCOTS = {
       EN: '/mascots/en.png',       // ← chỉ khai báo nếu file thực sự tồn tại trong public/
       JA: '/mascots/ja.png',
       KO: '/mascots/ko.png',
       ZH: '/mascots/zh.png',
       DE: '/mascots/de.png',
     };
     ```
   - **CẤM** tự vẽ logo bằng SVG/CSS, dùng emoji, icon Ant Design hay ảnh lấy từ internet để thay logo.
   - Nếu `public/` không có ảnh linh vật theo từng ngôn ngữ, mọi chỗ cần linh vật đều dùng logo chung `BRAND.logo` và ghi `// TODO: thay linh vật theo ngôn ngữ` ngay tại chỗ đó. Không tự tạo ảnh.
   - Mọi `<img>` logo/linh vật đều phải có `alt` (VD: `alt="LingoCenter"`, `alt="Linh vật tiếng Anh"`), đặt `width`/`height` cố định để không nhảy bố cục khi ảnh tải.

---

## 1. Tech Stack & Quy chuẩn Kỹ thuật

- **Core:** React + Vite, **JavaScript thuần** (`.jsx` / `.js`, **KHÔNG dùng TypeScript**), Ant Design `antd` v5+, React Router v6+, Axios, `dayjs` (locale `vi`).
- **Styling:**
  - Cấu hình toàn bộ theme token và locale `vi_VN` qua `ConfigProvider` trong `src/App.jsx` (mục 3.6).
  - Dùng CSS Modules (`.module.scss`) cho layout cục bộ (Grid, Flexbox), khoảng cách và responsive.
  - **Cấm** dùng `!important` để ghi đè style nội tại của component AntD. Muốn đổi style AntD thì dùng `theme.components` trong `ConfigProvider` hoặc prop của component.
- **Component AntD dùng chuẩn:** `Layout`, `Menu`, `Table`, `Form`, `Input`, `InputNumber`, `Select`, `DatePicker`, `Checkbox`, `Segmented`, `Modal`, `Drawer`, `Tag`, `Badge`, `Tabs`, `Statistic`, `Popconfirm`, `Alert`, `Progress`, `Tooltip`, `Breadcrumb`, `Skeleton`, `Empty`, `Avatar`, `message`.
- **Font:** nạp trong `index.html` qua Google Fonts (hoặc `@fontsource/*`):
  `Red Hat Display` (600, 700), `Instrument Sans` (400, 500, 600), `Spline Sans Mono` (500).

---

## 2. Cấu trúc Thư mục Dự án

```text
public/
├── logo.*                    # Logo gấu mèo LingoCenter (DÙNG FILE CÓ SẴN)
└── mascots/                  # (nếu có) linh vật gấu mèo theo từng ngôn ngữ
src/
├── api/          # axiosClient.js + authApi.js, courseApi.js, classApi.js, registrationApi.js, studentApi.js, notificationApi.js
├── components/
│   ├── layout/   # AppShell.jsx, Sidebar.jsx, TopHeader.jsx, StudentLayout.jsx, AdminLayout.jsx
│   └── common/   # StatusTag.jsx, LanguageBadge.jsx, CodeText.jsx, Mascot.jsx, SectionHeader.jsx, MonthCalendar.jsx
├── constants/    # brand.js, statuses.js, languages.js, rooms.js
├── context/      # AuthContext.jsx, StoreContext.jsx
├── hooks/        # useDebounce.js, useScheduleConflict.js, useCourseFilter.js
├── mocks/        # mockData.js
├── pages/
│   ├── auth/     # LoginPage.jsx, RegisterPage.jsx
│   ├── student/  # StudentHomePage.jsx, CourseCatalogPage.jsx (+ ClassPickerDrawer.jsx), CourseDetailPage.jsx,
│   │             # EnrolledClassesPage.jsx, StudentProfilePage.jsx
│   └── admin/    # StaffAnalyticsPage.jsx, CourseManagePage.jsx, StaffClassesPage.jsx,
│                 # StaffRegistrationsPage.jsx, StudentListPage.jsx
├── routes/       # AppRoutes.jsx, ProtectedRoute.jsx
├── styles/       # tokens.scss (biến SCSS khớp mục 3), global.scss
└── utils/        # formatCurrency.js, formatDate.js, scheduleHelper.js, generateCode.js
```

---

## 3. Hệ thống Thiết kế (Design System)

### 3.1. Phong cách & Quy tắc Chống "AI Slop"
- Corporate / Modern, **phẳng hoàn toàn**. Tách khối bằng viền `1px solid #E2E8F0` và độ tương phản nền, không dùng đổ bóng.
- **KHÔNG** dùng dark mode, gradient trang trí, `backdrop-filter: blur`, `box-shadow` dày.
- **KHÔNG** nhét icon trang trí vào mọi tiêu đề/nút. Icon chỉ dùng khi mang nghĩa (tìm kiếm, đóng, mũi tên chuyển, đăng xuất, thêm).
- **KHÔNG** tô màu chủ đạo lên toàn bộ Sidebar.
- **KHÔNG** viết hoa toàn bộ (ALL CAPS) cho tiêu đề section; dùng sentence case. Ngoại lệ duy nhất là nhãn nhóm menu trong Sidebar.
- Ngoại lệ có chủ đích (chỉ đúng 2 chỗ): họa tiết mũ tốt nghiệp chìm trên card khóa học (mục 5.B.2) và khối linh vật 2.5D ở trang Chi tiết khóa học (mục 5.B.4).

### 3.2. Bảng màu (Light mode)

| Vai trò | Giá trị | Dùng cho |
|---|---|---|
| Primary | `#2573AC` (hover `#1F6396`, active `#1A5583`) | Nút chính, link hành động, học phí, thanh tiến độ, ngày hôm nay trên lịch, vạch active Sidebar |
| Primary Container | nền `#EAF3FB`, chữ/icon `#22689C` | Badge ngôn ngữ/trình độ, nền item active Sidebar, nền avatar chữ cái, badge "Mới" |
| Background (nền trang) | `#F8FAFC` | Nền vùng nội dung |
| Surface | `#FFFFFF` | Card, Sidebar, Header, Bảng, Modal, Drawer |
| Outline variant | `#E2E8F0` | Mọi viền và đường kẻ |
| On surface | `#0F172A` | Chữ chính |
| On surface variant | `#5E7085` | Chữ phụ, nhãn |
| Secondary | `#4A5E73` | Văn bản thường thứ cấp |

**Trạng thái ngữ nghĩa** (định nghĩa 1 lần trong `constants/statuses.js`, render qua `StatusTag.jsx`):

| Nhóm | Ví dụ nhãn | Chữ thường | Nền badge | Chữ badge |
|---|---|---|---|---|
| Thành công | Đang mở, Còn chỗ, Đã xác nhận, Đã hoàn thành | `#15803D` | `#DCFCE7` | `#166534` |
| Cảnh báo | Sắp đầy, Chờ xác nhận | `#B45309` | `#FEF3C7` | `#92400E` |
| Lỗi | Hết chỗ, Tạm hết lớp, Từ chối, Bị từ chối, Đã hủy | `#DC2626` | `#FEE2E2` | `#991B1B` |
| Trung tính | Đã kết thúc | `#5E7085` | `#F1F5F9` | `#4A5E73` |

Trạng thái **không bao giờ chỉ dựa vào màu**: luôn có chữ trong badge.

### 3.3. Typography

| Vai trò | Font | Cỡ / độ đậm |
|---|---|---|
| H1 trang chi tiết | Red Hat Display | 24px / 700 |
| H1 trang | Red Hat Display | 20px / 700 |
| Học phí | Red Hat Display | 18px / 700, `tabular-nums` |
| Tiêu đề card / section | Red Hat Display | 16px / 600 |
| Body | Instrument Sans | 14px / 400 |
| Tiêu đề nhỏ, dữ liệu bảng | Instrument Sans | 14px / 600 |
| Mô tả phụ | Instrument Sans | 13px / 400 |
| Nhãn filter, badge | Instrument Sans | 12px / 500 |
| Mã khóa, mã lớp, mã đơn, mã HV | Spline Sans Mono | 12px / 500, `tabular-nums` (component `CodeText.jsx`) |

- Mọi con số, ngày tháng, sĩ số dùng `font-variant-numeric: tabular-nums`; số trong bảng căn phải.
- Đoạn mô tả dài giới hạn `max-width: 70ch`.

### 3.4. Bo góc, Khoảng cách, Kích thước
- **Bo góc:** `6px` cho nút, ô nhập, item Sidebar; `8px` cho card, bảng, khối bộ lọc, modal, drawer; `12px` chỉ cho khung linh vật 2.5D; `9999px` cho avatar và badge số lượng.
- **Thang khoảng cách (8pt):** chỉ dùng `4, 8, 12, 16, 24, 32, 48`. Khoảng giữa các hàng/section `32px`; gutter lưới `24px` (riêng bộ lọc `12px`); padding card `20px 24px`.
- **Chiều cao control:** Input/Select/Button `36px`, nút icon `32px` (nút mũi tên chuyển thông báo `28px`).
- Container nội dung: `max-width: 1360px`, căn trái, `padding: 24px 32px`.

### 3.5. Chuyển động
- Chỉ animate `opacity` và `transform`. Thời lượng chỉ dùng `100 / 150 / 200 / 300ms`; vào màn dùng `ease-out`, ra dùng `ease-in`.
- Hover card: đổi màu viền sang `#CBD5E1` trong 150ms, không phóng to, không đổ bóng.
- Chuyển thông báo, chuyển tháng trên lịch: fade `opacity` 150ms. Drawer/Modal: dùng animation mặc định của AntD.
- **Không** fade-slide-up từng section khi tải trang, không animation lặp vô hạn. Tôn trọng `prefers-reduced-motion` (tắt transition).

### 3.6. Cấu hình `ConfigProvider` (`src/App.jsx`)
```jsx
<ConfigProvider
  locale={viVN}
  theme={{
    token: {
      colorPrimary: '#2573AC',
      colorSuccess: '#15803D',
      colorWarning: '#B45309',
      colorError: '#DC2626',
      colorText: '#0F172A',
      colorTextSecondary: '#5E7085',
      colorBorder: '#E2E8F0',
      colorBorderSecondary: '#E2E8F0',
      colorBgLayout: '#F8FAFC',
      colorBgContainer: '#FFFFFF',
      fontFamily: "'Instrument Sans', -apple-system, 'Segoe UI', Roboto, sans-serif",
      fontSize: 14,
      borderRadius: 6,
      borderRadiusLG: 8,
      controlHeight: 36,
      boxShadow: 'none',
      boxShadowSecondary: 'none',
      motionDurationMid: '0.15s',
    },
    components: {
      Card: { paddingLG: 24 },
      Table: { headerBg: '#F8FAFC', headerColor: '#5E7085' },
      Menu: { itemSelectedBg: '#EAF3FB', itemSelectedColor: '#22689C', itemBorderRadius: 6 },
      Tabs: { inkBarColor: '#2573AC', itemSelectedColor: '#2573AC' },
    },
  }}
>
```
Dùng `antd/locale/vi_VN` và `dayjs.locale('vi')`.

---

## 4. Tầng Dữ liệu, API & Tiện ích

### 4.1. `src/utils/`
- `formatCurrency.js`: `4500000` → `4.500.000 đ`.
- `formatDate.js`: `DD/MM/YYYY` và `DD/MM/YYYY HH:mm`; thêm `formatRelativeDay()` trả về "Hôm nay" / "Ngày mai" / `DD/MM`.
- `generateCode.js`: mã đăng ký `DK-YYYYMMDD-XXX` (VD: `DK-20261201-004`).
- `scheduleHelper.js`:
  - `checkScheduleOverlap(a, b)`: trùng ít nhất 1 thứ trong tuần **và** giao nhau khung giờ.
  - `formatSchedule(schedule)` → `T2 · T4 · T6, 18:30` (dạng ngắn) hoặc `T2 - T4 - T6 (18:30 - 20:30) • Phòng 302` (dạng đầy đủ). Hỗ trợ đủ 7 ngày T2 → CN.
  - `getSessionsInMonth(classes, month)` → danh sách buổi học theo ngày, dùng cho lịch Trang chủ.

### 4.2. `src/constants/`
- `languages.js`: `EN` Tiếng Anh, `JA` Tiếng Nhật, `KO` Tiếng Hàn, `ZH` Tiếng Trung, `DE` Tiếng Đức (kèm key linh vật).
- `rooms.js`: `Phòng 302`, `Phòng 201`, `Phòng 105`, `Phòng Lab 401`, `Online (Zoom)`.
- `statuses.js`: `PENDING` Chờ xác nhận, `CONFIRMED` Đã xác nhận, `REJECTED` Từ chối, `CANCELLED` Đã hủy, `COMPLETED` Đã hoàn thành, kèm màu ở mục 3.2.

### 4.3. `src/mocks/mockData.js`
Dữ liệu thực tế tại Việt Nam, phải đủ các tình huống biên:
- **Khóa học (`courses`)**, mỗi khóa có: `code`, `name`, `language`, `level`, `sessions` (số buổi), `hours`, `durationMonths` (2/3/4/6), `format` (Trực tiếp / Online / Hybrid), `maxStudents`, `fee`, `description`.
  Tối thiểu: Tiếng Anh (IELTS 6.5 `ENG-IELTS-65`, TOEIC 650+, Giao tiếp công sở), Tiếng Nhật (N4, N3), Tiếng Hàn (TOPIK II), Tiếng Trung (HSK 3), Tiếng Đức (A2). Có ít nhất 1 khóa **Tạm hết lớp**.
- **Lớp học (`classes`)**: `code` (VD: `IELTS-K14-01`), `courseId`, `teacher` (tên + học vị), `room`, `startDate`, `schedule` ({ days: ['T2','T4','T6'], start: '18:30', end: '20:30' }), `maxStudents`, `confirmedCount`, `pendingCount`, `isOpen`. Bắt buộc có:
  - Lớp còn nhiều chỗ (`12/25`), lớp sắp đầy (`24/25`), lớp đã đầy (`25/25`).
  - Lớp khai giảng trong tương lai (được hủy) và lớp đã qua khai giảng (chặn hủy).
  - Lớp học cuối tuần (T7 - CN), và 2 lớp cố tình trùng giảng viên / trùng phòng để test cảnh báo.
- **Đăng ký (`registrations`)**: đủ `PENDING`, `CONFIRMED`, `REJECTED` (có `rejectReason`), `CANCELLED`, `COMPLETED`.
- **Học viên đăng nhập mẫu:** `HV202801 - Nguyễn Minh Anh` (2 lớp đang học, 1 lớp đã hoàn thành). **Nhân viên:** `NV202604 - Lê Hoàng Bảo`.
- **Thông báo (`notifications`)**: ≥ 3 thông báo có `title`, `publishedAt`, `isNew`.
- Ngày "hôm nay" của mock cố định là `14/12/2026` để lịch và các rule hủy đăng ký luôn ra kết quả đúng.

### 4.4. `src/api/` & `src/context/`
- `axiosClient.js`: `baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api'`, gắn token qua request interceptor, chuẩn hóa lỗi ở response interceptor.
- Các file `*Api.js` có cờ `USE_MOCK = true`. Khi bật, gọi qua `StoreContext` để mọi thao tác (CRUD, đăng ký, duyệt, từ chối, hủy) cập nhật giao diện ngay, chưa cần Backend.
- `AuthContext.jsx`: `user`, `role` (`STUDENT` / `STAFF`), `login`, `logout`. `ProtectedRoute` chặn sai vai trò.

---

## 5. Khung Giao diện & Chi tiết Màn hình

### 5.A. App Shell dùng chung (`AppShell.jsx`, desktop 1440px)

**Sidebar cố định bên trái** (`240px`, nền `#FFFFFF`, viền phải `1px #E2E8F0`, `position: fixed; height: 100vh`):
- **Header 56px** (viền dưới 1px): logo từ `public/` (`BRAND.logo`, `40x40px`) + chữ `LingoCenter Portal` (phân hệ Học viên) hoặc `LingoCenter Admin` (phân hệ Nhân viên), font Red Hat Display 16px/700.
- **Menu** (`padding: 12px`), dùng `<Menu mode="inline">`:
  - Học viên: nhóm `ĐÀO TẠO` gồm **Trang chủ** (`/student/home`), **Khóa học & Đăng ký lớp** (`/student/courses`), **Lớp đã đăng ký & Lịch sử** (`/student/my-registrations`), **Hồ sơ cá nhân** (`/student/profile`).
  - Nhân viên: **Thống kê & Báo cáo** (`/admin/dashboard`), **Quản lý Khóa học** (`/admin/courses`), **Quản lý Lớp học** (`/admin/classes`), **Duyệt Đăng ký học** (`/admin/registrations`, kèm `Badge` số đơn chờ, VD `14`), **Danh sách Học viên** (`/admin/students`).
  - Nhãn nhóm: 12px/500, `#5E7085`, letter-spacing `0.04em`.
  - **Trạng thái active thống nhất cho mọi mục:** nền `#EAF3FB`, chữ `#22689C` đậm, vạch dọc 3px `#2573AC` sát mép trái.
- Màn hình `< lg (992px)`: Sidebar ẩn, mở bằng `<Drawer placement="left">` từ nút menu trên Top Header.

**Top Header dính trên cùng** (`56px`, nền `#FFFFFF`, viền dưới 1px, `padding: 0 24px`, `position: sticky; top: 0`):
- Trái: nút menu (chỉ hiện `< lg`) + `<Breadcrumb>` (`Trang chủ / Tên trang`). Riêng Trang chủ học viên chỉ hiện tiêu đề **Trang chủ** (16px/600).
- Phải: `Avatar` tròn `32px` viết tắt tên (`MA` / `LB`, nền `#EAF3FB`, chữ `#22689C`) + `CodeText` mã và họ tên (`HV202801 - Nguyễn Minh Anh` / `NV202604 - Lê Hoàng Bảo`) + nút icon Đăng xuất `32x32px` có viền, `Tooltip` "Đăng xuất", `aria-label="Đăng xuất"`.

Vùng nội dung: `margin-left: 240px`, nền `#F8FAFC`, container theo mục 3.4.

---

### 5.B. Phân hệ Học viên (`/student/*`)

#### 1. `StudentHomePage.jsx` (`/student/home`) — Trang chủ học viên
Sau khi đăng nhập, học viên được chuyển vào trang này. Khoảng cách giữa các hàng `32px`, gutter `24px`.

**Hàng 1** (2 card cao bằng nhau, `align-items: stretch`):
- **Card Chào mừng (8/12 cột):**
  - Trái: linh vật gấu mèo từ `public/` (`112x112px`, không khung viền) + **Chào Minh Anh** (Red Hat Display 24px/700) + dòng phụ *Bạn có 3 buổi học trong tuần này.* (13px `#5E7085`).
  - Phải (ngăn bằng đường kẻ dọc 1px `#E2E8F0`, `padding-left: 24px`): khối **Buổi học tiếp theo** gồm nhãn 12px, giá trị *Hôm nay, 18:30 – 20:30* (16px/600), dòng `IELTS-K14-01 · Phòng 302`, link **Xem lịch tuần** (cuộn mượt xuống card Lịch).
  - Không có buổi nào sắp tới: *Chưa có buổi học nào* + link **Khám phá khóa học**.
- **Card Thông báo (4/12 cột):**
  - Header: **Thông báo** + 2 nút mũi tên `‹ ›` (`28x28px`, `aria-label` "Thông báo trước" / "Thông báo sau"), chuyển thông báo có fade 150ms.
  - Nội dung: tiêu đề thông báo tối đa 2 dòng (`-webkit-line-clamp: 2`).
  - Footer: ngày đăng `13/12/2026` bên trái + badge **Mới** (nền `#EAF3FB`, chữ `#22689C`) bên phải, ẩn nếu thông báo cũ.
  - Rỗng: *Chưa có thông báo mới*.

**Hàng 2 — Lớp đang học** (12/12 cột):
- Header: **Lớp đang học** + badge tròn số lượng (`2`) | phải: `<Segmented>` `Đang học / Đã hoàn thành` + link **Xem tất cả** (→ `/student/my-registrations`).
- Lưới: `Col xs=24 md=12 xl=8`.
- **Card lớp học** (không có logo nhỏ ở góc):
  - Hàng đầu: `LanguageBadge` *Tiếng Anh • IELTS* | `CodeText` `IELTS-K14-01` bên phải.
  - Tên lớp *Luyện thi IELTS Intensive 6.5* (16px/600, tối đa 2 dòng).
  - Lưới 2 cột (nhãn 12px `#5E7085`, giá trị 14px/600): **Lịch học** `T2 · T4 · T6, 18:30` | **Phòng** `302`.
  - Tiến độ: *Đã học* bên trái, `8/24 buổi` bên phải + `<Progress showInfo={false} strokeColor="#2573AC" size={['100%', 6]}>`.
  - Footer (viền trên 1px): avatar + tên giảng viên | link **Chi tiết lớp**.
- **Card cuối:** viền nét đứt `1px dashed #CBD5E1`, nền trong suốt, căn giữa nút tròn `+`, chữ **Đăng ký thêm khóa học**, dòng phụ *5 ngôn ngữ đang mở lớp*. Cả card là link tới `/student/courses`, focus được bằng bàn phím.
- Tab **Đã hoàn thành:** card có badge xanh lá **Đã hoàn thành**, tiến độ `24/24 buổi` (thanh 100% màu `#15803D`), link **Xem chứng nhận**. Không hiện card "Đăng ký thêm".
- Chưa có lớp nào: một khối full chiều ngang với linh vật, *Bạn chưa tham gia lớp nào*, nút chính **Khám phá khóa học**.

**Hàng 3** (2 card cao bằng nhau):
- **Đơn đăng ký gần đây (8/12 cột):** header + link **Xem tất cả**. Danh sách 4 dòng (mỗi dòng cao `64px`, ngăn bằng viền 1px), các cột thẳng hàng: tên lớp + `CodeText` mã đơn `DK-20261201-004` | Khai giảng | Ngày đăng ký (căn phải, `tabular-nums`) | `StatusTag` (*Chờ xác nhận* / *Đã xác nhận* / *Bị từ chối*, riêng Bị từ chối có `Tooltip` hiện lý do). Rỗng: *Bạn chưa có đơn đăng ký nào* + link **Khám phá khóa học**.
- **Lịch học theo tháng (4/12 cột)** (`MonthCalendar.jsx`):
  - Header **Tháng 12/2026** + nút `‹`, `›` (`aria-label` "Tháng trước" / "Tháng sau") + nút **Hôm nay**.
  - Lưới 7 cột **T2 → CN** (đủ Chủ nhật). Ngày có buổi học: chấm tròn 4px `#2573AC` bên dưới số. Hôm nay: nền `#2573AC` chữ trắng. Ngày đang chọn: viền 1px `#2573AC`. Ngày ngoài tháng: `#CBD5E1`.
  - Dưới lịch (viền trên 1px): danh sách ca học của ngày đang chọn, mỗi dòng `18:30 · IELTS-K14-01 · Phòng 302`. Ngày không có buổi: *Không có buổi học*.
  - Điều khiển được bằng phím mũi tên + Enter, focus ring 2px `#2573AC`.

**Trạng thái của trang:** mỗi khối có `Skeleton` đúng hình dạng khi đang tải; nếu một khối lỗi thì báo lỗi ngay trong khối đó kèm nút **Thử lại**, các khối khác vẫn hiển thị.

#### 2. `CourseCatalogPage.jsx` (`/student/courses`) — Danh mục Khóa học & Lớp tuyển sinh
- Header trang: H1 **Danh mục Khóa học & Lớp tuyển sinh** + mô tả ngắn 1 dòng.
- **Khối bộ lọc** (card trắng viền 1px, bo 8px, `Row gutter={[12, 12]}`), mỗi control có nhãn hiển thị 12px/500 phía trên (placeholder chỉ để gợi ý định dạng):
  - Hàng 1: **Tìm kiếm khóa học** (`span 8`, icon kính lúp, tìm theo tên/mã khóa, dùng `useDebounce` 300ms) | **Ngôn ngữ** (`span 4`) | **Trình độ** (`span 4`) | **Thời gian học** (`span 4`: 2 tháng, 3 tháng, 4 tháng, 6 tháng) | nút **Tìm kiếm** (Primary) + **Đặt lại** (Secondary), căn phải (`span 4`).
  - Hàng 2: **Khoảng học phí** `Từ (VNĐ)` — `Đến (VNĐ)` bằng 2 `<InputNumber>` có định dạng nghìn (`span 8`, thẳng hàng với ô tìm kiếm).
  - Mọi `<Select>` có `allowClear`. Lọc real-time trên client (từ khóa, ngôn ngữ, trình độ, thời gian học, khoảng học phí) qua hook `useCourseFilter.js`; nút Tìm kiếm chỉ áp dụng ngay giá trị ô tìm kiếm mà không chờ debounce.
  - Validate khoảng học phí khi rời ô (blur): nếu `Từ > Đến`, hiện lỗi *Học phí "Từ" phải nhỏ hơn hoặc bằng "Đến"* dưới ô; lỗi biến mất ngay khi người dùng sửa.
  - Dòng đếm kết quả phía trên lưới: *Tìm thấy 6 khóa học*.
- **Lưới khóa học** (`Col xs=24 md=12 xl=8`, gutter 24px):
  - Card `position: relative; overflow: hidden`. Ở góc trên phải có **họa tiết vector mũ tốt nghiệp chìm** (màu `#2573AC`, `opacity: 0.06`, `rotate(-12deg)`, `pointer-events: none`, `aria-hidden`); nội dung card `position: relative; z-index: 1`.
  - **Không** gắn logo/linh vật nhỏ ở góc card.
  - Cấu trúc: `LanguageBadge` *Tiếng Anh • IELTS 6.5+* + `CodeText` `ENG-IELTS-65` → tên khóa học (16px/600) → lưới 2 cột **Trạng thái lớp** (*Đang mở 3 lớp* xanh lá / *Tạm hết lớp* đỏ) | **Hình thức học** (*Trực tiếp* / *Online* / *Hybrid*) → footer (viền trên 1px): học phí `4.500.000 đ` (Red Hat Display 18px/700, `#2573AC`) bên trái + nút **Xem lớp & Đăng ký** bên phải (mở Drawer chọn lớp). Bấm vào tên khóa học sẽ mở trang Chi tiết khóa học.
  - Khóa *Tạm hết lớp*: nút vẫn bấm được và mở Drawer, trong Drawer hiện danh sách rỗng *Hiện chưa có lớp mở tuyển sinh*.
- Không có kết quả: *Không có khóa học nào khớp bộ lọc* + nút **Xóa bộ lọc**.

#### 3. `ClassPickerDrawer.jsx` — Drawer Chọn lớp (mở trên nền Danh mục)
- Nền: trang Danh mục, card khóa học đang chọn có viền `#2573AC`; lớp phủ `rgba(15, 23, 42, 0.2)`.
- `<Drawer placement="right" width={680}>`, viền trái 1px:
  - **Header:** tên khóa *Luyện thi IELTS Intensive 6.5* + badge mã `ENG-IELTS-65` bên trái; nút đóng `X` bên phải (`aria-label="Đóng"`).
  - **Khối tóm tắt** (nền `#F8FAFC`, viền 1px, bo 8px): 2 cột **Học phí** `4.500.000 đ` | **Thời lượng** `24 buổi`; đường kẻ ngang; 1–2 dòng mô tả mục tiêu đầu ra.
  - **Danh sách lớp đang mở tuyển sinh:** header kèm tổng số (*3 lớp*), bên dưới là các card lớp xếp dọc:
    - Hàng trên: `CodeText` mã lớp + tên giảng viên | badge sĩ số: *Còn 5/25 chỗ* (xanh lá), *Sắp đầy (1/25 chỗ)* (vàng, khi còn ≤ 10% chỗ), *Hết chỗ (0/25)* (đỏ).
    - Hàng dưới (viền trên 1px): lịch học `T2 - T4 - T6 (18:30 - 20:30) • Phòng 302` | khai giảng `15/12/2026` | nút **Đăng ký**.
  - Link cuối Drawer: **Xem chi tiết khóa học** (→ trang 4).
- **Nghiệp vụ nút Đăng ký** (dùng chung với trang 4):
  - Lớp hết chỗ hoặc ngừng nhận đăng ký → nút đổi nhãn **Hết chỗ**, bị disable, kèm `Tooltip` *Lớp đã hết chỗ*.
  - Học viên đã có đăng ký còn hiệu lực (`PENDING` / `CONFIRMED`) cho lớp này → nút đổi nhãn **Đã đăng ký**, bị disable.
  - Lớp trùng lịch với lớp học viên đang học/chờ duyệt → vẫn cho bấm, nhưng Modal xác nhận hiện `<Alert type="warning">` nêu rõ lớp bị trùng.
  - Bấm **Đăng ký** → `<Modal>` xác nhận (tên lớp, lịch, khai giảng, học phí), nút **Xác nhận đăng ký** → tạo phiếu `DK-...` trạng thái **Chờ xác nhận** → `message.success("Đã gửi đăng ký. Mã đăng ký: DK-20261214-001")`, nút trong danh sách chuyển sang **Đã đăng ký**.

#### 4. `CourseDetailPage.jsx` (`/student/courses/:courseId`) — Chi tiết Khóa học
- Link **← Quay lại danh mục khóa học** (→ trang 2).
- **Card Tổng quan** (12 cột, chia 3 / 6 / 3):
  - **Trái (3/12) — khối linh vật 2.5D:** khung nền `#F8FAFC`, bo góc 12px, viền 1px; bên trong có lớp thẻ xếp chồng lệch nhẹ tạo chiều sâu, bóng sàn hình elip mờ (`rgba(37, 115, 172, 0.15)`), **linh vật gấu mèo theo ngôn ngữ của khóa** (`MASCOTS[lang]`, nếu không có thì dùng `BRAND.logo`) cỡ `160x160px`, nhô vượt mép trên khung (`top: -24px`, `filter: drop-shadow(0 8px 12px rgba(37,115,172,0.18))`); dưới cùng là badge mã khóa `ENG-IELTS-65` nổi ở tiền cảnh. Đây là chỗ duy nhất được dùng drop-shadow.
  - **Giữa (6/12):** `LanguageBadge` + badge tình trạng *Đang mở 2/3 lớp* → H1 (24px/700) → đoạn mô tả lộ trình & cam kết đầu ra (`max-width: 70ch`).
  - **Phải (3/12, viền trái 1px):** nhãn *Học phí trọn khóa* + `4.500.000 đ` (lớn, `#2573AC`); 3 dòng thông số **Thời lượng** *24 buổi (48 giờ)*, **Sĩ số tối đa** *18 học viên/lớp*, **Hình thức** *Trực tiếp tại cơ sở*.
- **Banner phản hồi:** ẩn mặc định; sau khi đăng ký thành công thì hiện `<Alert type="success" closable>` kèm mã đăng ký.
- **Bảng lớp đang mở tuyển sinh** (`<Table size="middle">`, 6 cột): **Mã lớp** | **Lịch học** (thứ, giờ, phòng; hỗ trợ T7 - CN) | **Khai giảng** | **Giảng viên phụ trách** (tên + học vị) | **Số chỗ còn lại** (badge xanh/vàng/đỏ) | **Thao tác** (nút **Đăng ký lớp này**, hoặc **Đã đủ sĩ số** / **Đã đăng ký** bị disable). Áp dụng đúng nghiệp vụ ở trang 3.

#### 5. `EnrolledClassesPage.jsx` (`/student/my-registrations`) — Lớp đã đăng ký & Lịch sử
- Header: H1 **Lớp đã đăng ký & Lịch sử** + mô tả ngắn.
- `<Tabs>` phẳng (gạch chân `#2573AC`): **Đăng ký hiện tại (2)** (`PENDING` + `CONFIRMED`) | **Lịch sử tham gia & Đơn cũ (3)** (`COMPLETED`, `CANCELLED`, `REJECTED`).
- **Bảng** (`<Table size="middle">`, 7 cột): **Mã đăng ký** (`CodeText`) | **Lớp & Khóa học** (tên lớp + ngôn ngữ + học phí) | **Lịch học & Phòng** | **Khai giảng** | **Ngày đăng ký** | **Trạng thái** (`StatusTag`) | **Thao tác**.
- **Nghiệp vụ hủy đăng ký:** nếu `hôm nay < ngày khai giảng` và trạng thái là `PENDING` hoặc `CONFIRMED` → nút **Hủy đăng ký** (viền đỏ, `danger`) bọc trong `<Popconfirm title="Hủy đăng ký lớp IELTS-K14-01?">` với 2 nút **Hủy đăng ký** / **Giữ lại**. Hủy xong chuyển trạng thái sang `CANCELLED` và đưa đơn sang tab Lịch sử. Nếu đã đến hoặc qua ngày khai giảng → nút bị disable, kèm chú thích 12px *Không thể hủy sau khai giảng*.
- Tab Lịch sử: đơn **Từ chối** hiện lý do ngay dưới badge (13px `#5E7085`).
- Trên mobile (< 768px): bảng cuộn ngang bên trong khung của chính nó, không làm tràn trang.

#### 6. `StudentProfilePage.jsx` (`/student/profile`) — Hồ sơ học viên
- Lưới 12 cột, chia 4 / 8 (xếp dọc khi `< lg`).
- **Trái (4/12):** card tóm tắt căn giữa: `Avatar` 80px (`MA`) → tên → `CodeText` `HV202801` → email → đường kẻ ngang → 2 chỉ số: **2** *lớp đang học* | **3** *đơn đã hoàn tất*.
- **Phải (8/12):** card form, chia 2 phần ngăn bằng `<Divider>`:
  - **Thông tin cá nhân:** lưới 2 cột gồm **Họ và tên**, **Số điện thoại** (10 số), **Email**, **Ngày sinh** (`DatePicker` `DD/MM/YYYY`) + nút **Lưu thay đổi** (Primary), căn phải.
  - **Đổi mật khẩu:** lưới 3 cột gồm **Mật khẩu hiện tại**, **Mật khẩu mới** (≥ 8 ký tự), **Xác nhận mật khẩu mới** + nút **Cập nhật mật khẩu** (Secondary), căn phải.
- **Quy tắc form (áp dụng cho mọi form trong hệ thống):**
  - Chỉ validate khi rời ô (`validateTrigger="onBlur"`); lỗi biến mất ngay khi người dùng gõ sửa.
  - Nút submit **không bao giờ disable**. Bấm khi còn lỗi thì cuộn tới và focus vào ô lỗi đầu tiên (`scrollToFirstError`).
  - Thông báo lỗi chỉ cách sửa, VD: *Nhập email dạng ten@domain.com*, *Nhập số điện thoại gồm 10 chữ số*.
  - Khi đang gửi: nút hiện `loading`, giữ nguyên dữ liệu đã nhập nếu lỗi.
  - Gắn `autoComplete` phù hợp: `name`, `tel`, `email`, `current-password`, `new-password`.

---

### 5.C. Phân hệ Nhân viên Trung tâm (`/admin/*`)

#### 7. `StaffAnalyticsPage.jsx` (`/admin/dashboard`) — Thống kê & Báo cáo Tuyển sinh
- **Bộ lọc ngang** (12 cột): **Ngôn ngữ** (3/12) | **Trình độ** (3/12) | **Khoảng ngày khai giảng** `<RangePicker>` (4/12) | nút **Áp dụng** + **Đặt lại** (2/12). Bộ lọc áp dụng cho cả KPI lẫn bảng; khi đang lọc, hiện dòng tóm tắt bộ lọc đang dùng.
- **4 KPI** (`<Statistic>` trong card, mỗi card 3/12, xếp 2x2 ở tablet, 1 cột ở mobile), mỗi KPI có nhãn và đơn vị rõ ràng:
  - **Đã xác nhận:** `148` học viên (màu `#2573AC`)
  - **Chờ xác nhận:** `14` đơn (màu `#B45309`, click → trang Duyệt đăng ký, tab Chờ xác nhận)
  - **Lớp đang mở:** `12` lớp (màu chữ chính)
  - **Tỷ lệ lấp đầy TB:** `78.5%` (màu `#15803D`)
- **Bảng thống kê sĩ số từng lớp** (8 cột, sắp xếp mặc định theo Tỷ lệ lấp đầy giảm dần): **Khóa học** | **Mã lớp** | **Ngôn ngữ - Trình độ** | **Khai giảng** | **Chờ duyệt** (căn phải) | **Đã xác nhận** (căn phải) | **Sĩ số tối đa** (căn phải) | **Tỷ lệ lấp đầy** (`<Progress>` ngang + `%` bên phải; màu `#2573AC` khi bình thường, `#15803D` khi ≥ 90% như `96%`).

#### 8. `CourseManagePage.jsx` (`/admin/courses`) — Quản lý Khóa học
- Thanh công cụ: tìm theo mã/tên khóa, lọc **Ngôn ngữ** & **Trình độ**, nút **+ Tạo khóa học** (Primary) bên phải.
- **Bảng:** **Mã khóa** | **Tên khóa học** | **Ngôn ngữ** | **Trình độ** | **Số buổi** | **Thời gian học** | **Hình thức** | **Học phí** (căn phải) | **Số lớp đã mở** (badge) | **Thao tác** (**Xem các lớp**, **Sửa**, **Xóa** — xóa dùng `Popconfirm` có nêu tên khóa; nếu khóa đã có lớp thì chặn xóa và báo *Khóa học đang có 3 lớp, không thể xóa*).
- **Modal Tạo / Sửa khóa học** (640px, form 2 cột): **Mã khóa học** (duy nhất, báo lỗi khi trùng), **Tên khóa học**, **Ngôn ngữ**, **Trình độ**, **Số buổi**, **Thời gian học**, **Hình thức học**, **Sĩ số tối đa mặc định**, **Học phí**, **Mô tả** (full chiều ngang). Mỗi khóa có thể mở nhiều lớp.

#### 9. `StaffClassesPage.jsx` (`/admin/classes`) — Quản lý Lớp học
- Header trang có nút **+ Tạo lớp học** bên phải.
- Bộ lọc 3 cột: **Khóa học**, **Giảng viên**, **Trạng thái**.
- **Bảng lớp học** (7 cột): **Mã lớp** | **Khóa học** | **Giảng viên** | **Khai giảng** | **Lịch học & Phòng** | **Sĩ số** (`đã xác nhận / tối đa`, căn phải) | **Thao tác** (**Sửa** • **DS HV** • **Xóa**; DS HV mở Drawer danh sách học viên của lớp).
- **Modal Tạo / Sửa lớp học** (640px, căn giữa):
  - Form 2 cột: **Mã lớp**, **Khóa học** (`Select`), **Giảng viên** (`Select`, viền đỏ khi trùng lịch), **Phòng học** (`Select` lấy từ `rooms.js`: Phòng 302, Phòng 201, Phòng 105, Phòng Lab 401, Online (Zoom)), **Ngày khai giảng**, **Sĩ số tối đa**.
  - Hàng lịch học 2 cột: trái **Thứ trong tuần** dạng `Checkbox.Group` đủ 7 ngày (T2, T3, T4, T5, T6, T7, CN) | phải **Khung giờ** (`Select`: 18:30 - 20:30, 19:00 - 21:00, 08:30 - 11:30).
  - **Kiểm tra trùng lịch** (`useScheduleConflict` + `checkScheduleOverlap`), chạy ngay khi đổi giảng viên/phòng/thứ/khung giờ và chạy lại khi bấm lưu:
    - Trùng **giảng viên** → `<Alert type="error" role="alert">` *Trùng lịch giảng viên ThS. Nguyễn Hoàng Nam với lớp IELTS-K14-01 (T2-T4-T6, 18:30-20:30). Đổi lịch hoặc chọn giảng viên khác.*
    - Trùng **phòng học** (trừ Online (Zoom)) → Alert tương tự, nêu mã lớp đang dùng phòng.
    - Khi còn trùng lịch: nút **Lưu lớp học** vẫn bấm được nhưng không lưu, cuộn tới Alert và focus vào trường gây trùng.
  - Footer: **Hủy** và **Lưu lớp học** (Primary).

#### 10. `StaffRegistrationsPage.jsx` (`/admin/registrations`) — Duyệt Đăng ký học
- `<Tabs>`: **Chờ xác nhận (14)** | **Đã xác nhận** | **Từ chối** | **Đã hủy** | **Tất cả**.
- Thanh tìm kiếm: ô input tìm theo mã đăng ký, tên học viên hoặc mã lớp (debounce 300ms) + dòng đếm *14 phiếu* căn phải.
- **Bảng phiếu đăng ký** (8 cột, mặc định sắp xếp theo thời gian đăng ký cũ nhất lên trước): **Mã đăng ký** | **Học viên** (tên + SĐT) | **Lớp & Khóa học** | **Khai giảng** | **Sĩ số lớp** (badge: `24/25 • Sắp đầy` vàng, `18/25` xanh lá, `20/20 • Đã đầy` đỏ) | **Thời gian đăng ký** | **Trạng thái** | **Thao tác**.
- **Nghiệp vụ đơn Chờ xác nhận:**
  - **Xác nhận** (nền `#2573AC`): khi bấm, **kiểm tra lại sĩ số tại thời điểm duyệt**. Nếu `confirmedCount >= maxStudents` → `message.error("Lớp đã đạt sĩ số tối đa, không thể xác nhận thêm")` và không duyệt. Còn chỗ → chuyển sang **Đã xác nhận**, tăng sĩ số lớp, cập nhật badge sĩ số và số đếm tab ngay lập tức.
  - **Từ chối** (viền đỏ): mở **Modal Từ chối** (480px) gồm `Radio` lý do có sẵn (*Lớp đã đủ sĩ số*, *Thông tin đăng ký không hợp lệ*, *Trùng lịch học*, *Lý do khác*) + `TextArea` (bắt buộc khi chọn *Lý do khác*) → nút **Từ chối đơn** (danger) → chuyển sang **Từ chối**, lưu `rejectReason` để học viên thấy ở trang 5 và Trang chủ.
- Kịch bản test bắt buộc: lớp `24/25` có 2 đơn chờ → duyệt đơn 1 thành công, duyệt đơn 2 bị chặn.

#### 11. `StudentListPage.jsx` (`/admin/students`) — Danh sách Học viên
- Tìm kiếm theo họ tên, email, số điện thoại.
- **Bảng:** **Mã HV** | **Họ và tên** | **Email** | **Số điện thoại** | **Số lớp đã đăng ký** (căn phải) | **Thao tác** (**Xem chi tiết**).
- **Drawer chi tiết học viên** (560px): khối hồ sơ (avatar chữ cái, mã HV, liên hệ) + bảng toàn bộ lớp đã đăng ký kèm `StatusTag`.

---

### 5.D. Xác thực (`src/pages/auth/`)
- **`LoginPage.jsx` (`/login`):** bố cục 2 cột. Cột trái nền `#F8FAFC`: logo từ `public/` (64px) + tên LingoCenter + 1–2 dòng giới thiệu trung tâm. Cột phải: card form **Email hoặc Số điện thoại**, **Mật khẩu**, nút **Đăng nhập** + link **Tạo tài khoản**. Bên dưới có 2 nút phụ **Vào nhanh vai trò Học viên (Demo)** → `/student/home` và **Vào nhanh vai trò Nhân viên (Demo)** → `/admin/dashboard`.
- **`RegisterPage.jsx` (`/register`):** **Họ và tên**, **Email**, **Số điện thoại** (10 số), **Mật khẩu**, **Xác nhận mật khẩu** + nút **Tạo tài khoản**; áp dụng quy tắc form ở trang 6.

---

## 6. Trạng thái, Responsive & Khả năng truy cập (áp dụng cho mọi trang)
- **Loading:** `Skeleton` đúng hình dạng nội dung thật (card, dòng bảng, lưới lịch); không dùng spinner toàn trang. Giữ sẵn chỗ cho badge/số đếm để bố cục không nhảy.
- **Rỗng:** luôn có câu giải thích + hành động tiếp theo (VD: *Không có khóa học nào khớp bộ lọc* + **Xóa bộ lọc**). Không dùng hình minh họa hộp rỗng mặc định.
- **Lỗi:** báo trong chính khối bị lỗi, nói rõ chuyện gì xảy ra + nút **Thử lại**; không xin lỗi chung chung.
- **Responsive** (kiểm tra ở 1440 / 1280 / 768 / 375px): Sidebar thành Drawer khi `< lg`; lưới card 3 → 2 → 1 cột; các cặp 8/4 và 4/8 xếp dọc; bảng cuộn ngang trong khung riêng; không có thanh cuộn ngang toàn trang.
- **Bàn phím & truy cập:** mọi nút icon có `aria-label` + `Tooltip`; focus ring nhìn thấy rõ (2px `#2573AC`); Modal/Drawer giữ focus bên trong và trả focus về nút đã mở khi đóng; tương phản chữ ≥ 4.5:1.

---

## 7. Thứ tự Triển khai (dành cho AI Agent)
1. **Bước 0:** Liệt kê `public/`, xác định đúng tên file logo (và linh vật nếu có), tạo `src/constants/brand.js`. Xóa layout/trang cũ không còn đúng đặc tả.
2. **Bước 1:** `src/utils/*`, `src/constants/*`, `src/mocks/mockData.js`, `src/api/*`, `AuthContext.jsx`, `StoreContext.jsx`.
3. **Bước 2:** Nạp font, `ConfigProvider` (mục 3.6), `styles/tokens.scss`, các component chung (`StatusTag`, `LanguageBadge`, `CodeText`, `Mascot`, `SectionHeader`, `MonthCalendar`), `AppShell` / `Sidebar` / `TopHeader`, `StudentLayout`, `AdminLayout`, `AppRoutes`, `ProtectedRoute`, `LoginPage`, `RegisterPage`.
4. **Bước 3:** 6 màn hình Học viên theo thứ tự: Trang chủ → Danh mục khóa học + Drawer chọn lớp → Chi tiết khóa học → Lớp đã đăng ký & Lịch sử → Hồ sơ.
5. **Bước 4:** 5 màn hình Nhân viên: Thống kê → Quản lý Khóa học → Quản lý Lớp học → Duyệt Đăng ký học → Danh sách Học viên.
6. **Bước 5:** Chạy thử từng trang trên trình duyệt ở 1440px và 375px, đi hết các kịch bản: đăng ký → hủy → duyệt → từ chối → lớp đầy → trùng lịch. Báo lại những gì đã kiểm tra được và những gì chưa kiểm tra được.
