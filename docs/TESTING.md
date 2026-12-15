# TESTING.md — Kiểm thử RacoDesk

## Chạy

```bash
cd backend/racodesk
./mvnw test              # toàn bộ 50 test; cần MySQL đang chạy + DB racodesk đã nạp
./mvnw -q test-compile   # chỉ biên dịch
cd ../../frontend && npm run lint && npm run build
```

Test dùng cấu hình của profile `dev` (kết nối MySQL thật, "hôm nay" = 14/12/2026). Không có H2 hay Testcontainers.

## Nguyên tắc

- Test tích hợp bằng MockMvc, đi qua đủ Security, validation, service và DB thật.
- `FlowTestBase` tạo tài khoản học viên/nhân viên tạm với `tag` ngẫu nhiên; mọi dữ liệu tạm (khóa, lớp, giảng viên, đơn) đặt tên theo tag và **được xóa trong `@AfterEach`** theo thứ tự đơn đăng ký → lớp → token → user (test giảng viên xóa lớp trước giảng viên).
- Test chạy trên **DB thật**: đừng để lại dòng rác. Nếu test bị ngắt giữa chừng, tìm và xóa dòng có tên/email theo tag hoặc dạng `*@example.test`.
- Thêm tính năng = thêm test tích hợp trong package feature tương ứng.
- Test đồng thời dùng `ExecutorService` + `CountDownLatch`.

## Danh sách test (50)

| Lớp test | Nội dung chính |
|---|---|
| `auth/AuthFlowIntegrationTest` | đăng ký trùng/sai đầu vào; login cùng lỗi cho sai mật khẩu/không tồn tại, đăng nhập bằng email hoặc SĐT; tài khoản khóa; phân quyền theo vai trò; `/auth/me`; refresh; logout thu hồi token; đổi mật khẩu thu hồi mọi phiên |
| `catalog/CatalogIntegrationTest` | `/languages` công khai; giảng viên (`/admin/teachers/options`) chỉ nhân viên và chỉ người đang làm; phòng học; thông báo (mới nhất trước, `isNew` trong 7 ngày, phân trang) |
| `course/CourseIntegrationTest` | danh sách công khai và đếm lớp mở; lọc; phân trang/sắp xếp/đầu vào xấu; chi tiết; admin cần STAFF; validate tạo khóa; chuẩn hóa mã; khóa trường khi đã có lớp; xóa mềm và giữ mã |
| `clazz/ClassIntegrationTest` | tạo lớp tính `endDate` + lịch; trùng giảng viên (liền kề được phép); trùng phòng (Online bỏ qua); `conflict-check`; ngày khai giảng phải đúng thứ + sức chứa phòng; trùng mã; `version` cũ bị từ chối; đóng/mở + xóa; tìm kiếm + sort lạ; dữ liệu mẫu 13 lớp + Drawer học viên; chỉ STAFF |
| `registration/RegistrationIntegrationTest` | đăng ký → trùng bị chặn → hủy → đăng ký lại; **trùng lịch bị chặn**; **cùng khóa bị chặn**; xác nhận/hủy giữ `confirmed_count` đúng; từ chối bắt buộc lý do; ⚡ **slot cuối, 2 nhân viên duyệt song song, đúng 1 thắng**; lớp đóng/đầy/đã khai giảng; người khác không hủy được đơn; job vòng đời |
| `teacher/TeacherIntegrationTest` | validate + email trùng; tìm kiếm/sửa/nghỉ việc rời dropdown; giảng viên nghỉ không gán được, giảng viên có lớp không xóa được; học viên bị 403 |
| `overview/OverviewIntegrationTest` | thống kê tổng quan + bảng lớp; trang chủ học viên (tóm tắt, lớp, lịch); hồ sơ (đọc, sửa, duy nhất email/SĐT); danh sách + chi tiết học viên cho admin |
| `RacodeskApplicationTests` | context khởi động được |

## Kiểm tra thủ công cần làm (chưa tự động)

Giao diện chưa có test trình duyệt. Trước khi báo hoàn thành thay đổi UI, chạy tay các kịch bản: đăng ký → hủy → duyệt → từ chối → lớp đầy (`IELTS-K14-03`) → slot cuối (`IELTS-K14-02`, `24/25` + 2 đơn chờ) → trùng lịch → cùng khóa; ở 1440px và 375px.
