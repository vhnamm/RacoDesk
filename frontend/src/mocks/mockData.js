// Mock data. "Today" in the mock is fixed at 14/12/2026 (see utils/today.js).
// Class ids/course ids/student ids are their codes to keep lookups simple.

export const courses = [
  { id: 'ENG-IELTS-65', code: 'ENG-IELTS-65', name: 'Luyện thi IELTS Intensive 6.5 - Cam kết đầu ra', language: 'EN', level: 'IELTS 6.5+', sessions: 24, hours: 48, durationMonths: 3, format: 'Trực tiếp', maxStudents: 18, fee: 4500000,
    description: 'Khóa học tăng tốc 24 buổi được thiết kế dành riêng cho học viên đã có nền tảng 5.5 IELTS muốn bứt phá lên 6.5+ trong 8 tuần. Chương trình tập trung hệ thống hóa chiến lược làm bài cả 4 kỹ năng Nghe - Nói - Đọc - Viết theo bộ đề thi thật mới nhất, kết hợp thi thử định kỳ hàng tuần và chấm chữa bài Writing/Speaking 1-1 cùng đội ngũ giảng viên 8.0+ IELTS.' },
  { id: 'ENG-TOEIC-650', code: 'ENG-TOEIC-650', name: 'Luyện đề TOEIC 650+ Nghe - Đọc', language: 'EN', level: 'TOEIC 650+', sessions: 20, hours: 40, durationMonths: 2, format: 'Trực tiếp', maxStudents: 25, fee: 3600000,
    description: 'Luyện đề và chiến thuật làm bài TOEIC hai kỹ năng Nghe - Đọc, tập trung các phần thường mất điểm và quản lý thời gian khi thi.' },
  { id: 'ENG-COMM-B1', code: 'ENG-COMM-B1', name: 'Tiếng Anh Giao tiếp Công sở & Thuyết trình', language: 'EN', level: 'Giao tiếp B1', sessions: 24, hours: 48, durationMonths: 3, format: 'Online', maxStudents: 20, fee: 3200000,
    description: 'Phản xạ giao tiếp trong môi trường công sở: họp, email, thuyết trình và đàm phán cơ bản bằng tiếng Anh.' },
  { id: 'JPN-JLPT-N4', code: 'JPN-JLPT-N4', name: 'Tiếng Nhật N4 Ngữ pháp & Hội thoại', language: 'JA', level: 'JLPT N4', sessions: 30, hours: 60, durationMonths: 4, format: 'Trực tiếp', maxStudents: 25, fee: 4200000,
    description: 'Ngữ pháp, Kanji và hội thoại trình độ sơ trung cấp, chuẩn bị cho kỳ thi JLPT N4.' },
  { id: 'JPN-JLPT-N3', code: 'JPN-JLPT-N3', name: 'Luyện thi JLPT N3 Chuyên sâu Ngữ pháp & Đọc hiểu', language: 'JA', level: 'JLPT N3', sessions: 30, hours: 60, durationMonths: 4, format: 'Trực tiếp', maxStudents: 25, fee: 4800000,
    description: 'Luyện thi JLPT N3, tập trung đọc hiểu, nghe hiểu và hệ thống ngữ pháp trung cấp.' },
  { id: 'KOR-TOPIK-4', code: 'KOR-TOPIK-4', name: 'Ôn luyện TOPIK II Cấp 4 - Kỹ năng Viết & Nghe', language: 'KO', level: 'TOPIK II', sessions: 28, hours: 56, durationMonths: 4, format: 'Hybrid', maxStudents: 20, fee: 3900000,
    description: 'Luyện thi TOPIK II cấp 4, tập trung kỹ năng viết luận và nghe hiểu theo đề thi thật.' },
  { id: 'CHN-HSK-03', code: 'CHN-HSK-03', name: 'Tiếng Trung Giao tiếp HSK 3', language: 'ZH', level: 'HSK 3', sessions: 24, hours: 48, durationMonths: 3, format: 'Trực tiếp', maxStudents: 20, fee: 3500000,
    description: 'Nền tảng từ vựng, ngữ pháp và phát âm theo khung HSK 3.' },
  { id: 'CHN-HSK-04', code: 'CHN-HSK-04', name: 'Tiếng Trung Tổng hợp HSK 4 & Giao tiếp Thương mại', language: 'ZH', level: 'HSK 4', sessions: 30, hours: 60, durationMonths: 4, format: 'Online', maxStudents: 25, fee: 4100000,
    description: 'Tổng hợp bốn kỹ năng HSK 4 kết hợp tình huống giao tiếp thương mại.' },
  { id: 'DEU-A2', code: 'DEU-A2', name: 'Tiếng Đức Giao tiếp A2', language: 'DE', level: 'A2', sessions: 28, hours: 56, durationMonths: 3, format: 'Trực tiếp', maxStudents: 20, fee: 4600000,
    description: 'Giao tiếp tiếng Đức hằng ngày ở trình độ A2 theo khung tham chiếu châu Âu.' },
  { id: 'DEU-CERT-B1', code: 'DEU-CERT-B1', name: 'Tiếng Đức B1 Chuẩn Goethe - Lộ trình Du học', language: 'DE', level: 'B1', sessions: 36, hours: 72, durationMonths: 6, format: 'Trực tiếp', maxStudents: 20, fee: 5600000,
    description: 'Lộ trình B1 chuẩn Goethe dành cho học viên chuẩn bị du học và làm việc tại Đức.' },
]

export const teachers = [
  { name: 'ThS. Nguyễn Hoàng Nam', info: 'IELTS 8.5 · 10 năm kinh nghiệm' },
  { name: 'ThS. Trần Minh Quân', info: 'IELTS 8.5 · 7 năm kinh nghiệm' },
  { name: 'Cô Nguyễn Thảo Vy', info: 'IELTS 8.0 · Chuyên Writing & Speaking' },
  { name: 'Thầy David Harrison', info: 'Giảng viên bản ngữ · CELTA' },
  { name: 'Cô Lê Thanh Hương', info: 'TOEIC 990 · 8 năm kinh nghiệm' },
  { name: 'Cô Phạm Mai Anh', info: 'Cử nhân Anh ngữ thương mại' },
  { name: 'Cô Tanaka Yui', info: 'JLPT N1 · Giảng viên bản ngữ' },
  { name: 'Thầy Kim Min-jun', info: 'TOPIK 6 · Giảng viên bản ngữ' },
  { name: 'Cô Lưu Mỹ Linh', info: 'HSK 6 · 6 năm kinh nghiệm' },
  { name: 'Thầy Klaus Becker', info: 'Goethe-Zertifikat C1' },
]

const cls = (code, courseId, teacher, room, startDate, days, start, end, baseConfirmed, extra = {}) => ({
  id: code, code, courseId, teacher, room, startDate, schedule: { days, start, end },
  maxStudents: courses.find((c) => c.id === courseId).maxStudents, baseConfirmed, isOpen: true, ended: false, ...extra,
})

export const classes = [
  cls('IELTS65-K12A', 'ENG-IELTS-65', 'ThS. Trần Minh Quân', 'Phòng 105', '2026-12-15', ['T2', 'T4', 'T6'], '19:00', '21:00', 13),
  cls('IELTS65-K12B', 'ENG-IELTS-65', 'Cô Nguyễn Thảo Vy', 'Phòng 105', '2026-12-22', ['T3', 'T5', 'T7'], '18:30', '20:30', 16),
  cls('IELTS65-K12C', 'ENG-IELTS-65', 'Thầy David Harrison', 'Phòng Lab 401', '2027-01-05', ['T7', 'CN'], '08:30', '11:30', 18),
  cls('IELTS-K14-01', 'ENG-IELTS-65', 'ThS. Nguyễn Hoàng Nam', 'Phòng 302', '2026-12-15', ['T2', 'T4', 'T6'], '18:30', '20:30', 20, { maxStudents: 25 }),
  cls('IELTS-K14-02', 'ENG-IELTS-65', 'Cô Lê Thanh Hương', 'Phòng Lab 401', '2026-12-18', ['T3', 'T5', 'T7'], '18:30', '20:30', 24, { maxStudents: 25 }),
  cls('TOEIC-650-K03', 'ENG-TOEIC-650', 'Cô Lê Thanh Hương', 'Phòng 201', '2026-12-21', ['T2', 'T4', 'T6'], '18:30', '20:30', 11),
  cls('COMM-B1-K05', 'ENG-COMM-B1', 'Cô Phạm Mai Anh', 'Online (Zoom)', '2026-11-20', ['T3', 'T5'], '19:00', '21:00', 14),
  cls('COMM-B1-K06', 'ENG-COMM-B1', 'Cô Phạm Mai Anh', 'Online (Zoom)', '2026-12-28', ['T7', 'CN'], '08:30', '11:30', 9),
  cls('JLPT-N4-K02', 'JPN-JLPT-N4', 'Cô Tanaka Yui', 'Phòng 201', '2026-12-19', ['T7', 'CN'], '08:30', '11:30', 8),
  cls('JLPT-N3-K08', 'JPN-JLPT-N3', 'Cô Tanaka Yui', 'Phòng 201', '2026-12-10', ['T3', 'T5', 'T7'], '19:00', '21:00', 17, { maxStudents: 25 }),
  cls('KOR-TOPIK-K05', 'KOR-TOPIK-4', 'Thầy Kim Min-jun', 'Phòng 105', '2026-12-22', ['T2', 'T4', 'T6'], '19:00', '21:00', 20),
  cls('HSK3-K11', 'CHN-HSK-03', 'Cô Lưu Mỹ Linh', 'Phòng 201', '2026-06-04', ['T3', 'T5'], '18:30', '20:30', 15, { isOpen: false, ended: true }),
  cls('CHN-HSK4-K09', 'CHN-HSK-04', 'Cô Lưu Mỹ Linh', 'Phòng 302', '2026-12-25', ['T7', 'CN'], '08:30', '11:30', 14, { maxStudents: 25 }),
  cls('DEU-A2-K03', 'DEU-A2', 'Thầy Klaus Becker', 'Phòng 201', '2026-12-01', ['T2', 'T4', 'T6'], '08:30', '11:30', 12),
  cls('DEU-B1-K02', 'DEU-CERT-B1', 'Thầy Klaus Becker', 'Phòng Lab 401', '2027-01-05', ['T2', 'T4', 'T6'], '18:30', '20:30', 6),
]

export const students = [
  { id: 'HV202801', code: 'HV202801', name: 'Nguyễn Minh Anh', email: 'minhanh.hv@example.com', phone: '0912345678', birthDate: '2003-05-18', password: '12345678' },
  { id: 'HV202802', code: 'HV202802', name: 'Trần Quốc Bảo', email: 'quocbao.tran@example.com', phone: '0988712409', birthDate: '2001-09-02', password: '12345678' },
  { id: 'HV202803', code: 'HV202803', name: 'Phạm Ngọc Linh', email: 'ngoclinh.pham@example.com', phone: '0904221985', birthDate: '2002-01-27', password: '12345678' },
  { id: 'HV202804', code: 'HV202804', name: 'Lê Thị Thu Hà', email: 'thuha.le@example.com', phone: '0935123456', birthDate: '2000-11-11', password: '12345678' },
  { id: 'HV202805', code: 'HV202805', name: 'Đặng Văn Khôi', email: 'vankhoi.dang@example.com', phone: '0977456123', birthDate: '1999-03-30', password: '12345678' },
  { id: 'HV202806', code: 'HV202806', name: 'Vũ Hoài Phương', email: 'hoaiphuong.vu@example.com', phone: '0868901234', birthDate: '2004-07-15', password: '12345678' },
  { id: 'HV202807', code: 'HV202807', name: 'Bùi Anh Tuấn', email: 'anhtuan.bui@example.com', phone: '0911778899', birthDate: '2002-12-05', password: '12345678' },
  { id: 'HV202808', code: 'HV202808', name: 'Hoàng Gia Hân', email: 'giahan.hoang@example.com', phone: '0944332211', birthDate: '2003-08-21', password: '12345678' },
  { id: 'HV202809', code: 'HV202809', name: 'Ngô Đức Mạnh', email: 'ducmanh.ngo@example.com', phone: '0383456789', birthDate: '1998-04-09', password: '12345678' },
  { id: 'HV202810', code: 'HV202810', name: 'Đỗ Khánh Vy', email: 'khanhvy.do@example.com', phone: '0356789012', birthDate: '2005-02-14', password: '12345678' },
]

export const staffUsers = [
  { id: 'NV202604', code: 'NV202604', name: 'Lê Hoàng Bảo', email: 'hoangbao.le@lingocenter.vn', phone: '0909000604', password: '12345678' },
]

const r = (code, studentId, classId, status, createdAt, extra = {}) => ({
  id: code, code, studentId, classId, status, createdAt, rejectReason: '', sessionsDone: 0, ...extra,
})

export const registrations = [
  // Student HV202801 (demo login)
  r('DK-20261201-004', 'HV202801', 'IELTS-K14-01', 'PENDING', '2026-12-01T14:20:00'),
  r('DK-20261120-011', 'HV202801', 'JLPT-N3-K08', 'CONFIRMED', '2026-11-20T09:30:00', { sessionsDone: 3 }),
  r('DK-20261112-019', 'HV202801', 'DEU-A2-K03', 'REJECTED', '2026-11-12T10:10:00', { rejectReason: 'Lớp đã đủ sĩ số' }),
  r('DK-20261018-007', 'HV202801', 'HSK3-K11', 'COMPLETED', '2026-10-18T08:45:00', { sessionsDone: 24 }),
  r('DK-20261105-015', 'HV202801', 'COMM-B1-K05', 'CONFIRMED', '2026-11-05T19:00:00', { sessionsDone: 8 }),
  r('DK-20261108-016', 'HV202801', 'TOEIC-650-K03', 'CANCELLED', '2026-11-08T21:15:00'),

  // Pending queue for staff (14 pending in total)
  r('DK-20261201-009', 'HV202802', 'JLPT-N3-K08', 'PENDING', '2026-12-01T16:05:00'),
  r('DK-20261202-002', 'HV202803', 'KOR-TOPIK-K05', 'PENDING', '2026-12-02T09:15:00'),
  r('DK-20261202-005', 'HV202804', 'IELTS-K14-01', 'PENDING', '2026-12-02T10:40:00'),
  r('DK-20261202-006', 'HV202805', 'IELTS-K14-01', 'PENDING', '2026-12-02T11:05:00'),
  // class 24/25 with 2 pending: approve the first one, the second must be blocked
  r('DK-20261203-001', 'HV202806', 'IELTS-K14-02', 'PENDING', '2026-12-03T08:30:00'),
  r('DK-20261203-002', 'HV202807', 'IELTS-K14-02', 'PENDING', '2026-12-03T08:55:00'),
  r('DK-20261203-003', 'HV202808', 'JLPT-N3-K08', 'PENDING', '2026-12-03T13:20:00'),
  r('DK-20261204-001', 'HV202809', 'CHN-HSK4-K09', 'PENDING', '2026-12-04T09:00:00'),
  r('DK-20261204-002', 'HV202810', 'CHN-HSK4-K09', 'PENDING', '2026-12-04T10:10:00'),
  r('DK-20261205-001', 'HV202802', 'CHN-HSK4-K09', 'PENDING', '2026-12-05T14:45:00'),
  r('DK-20261205-002', 'HV202804', 'CHN-HSK4-K09', 'PENDING', '2026-12-05T15:30:00'),
  r('DK-20261206-001', 'HV202803', 'CHN-HSK4-K09', 'PENDING', '2026-12-06T09:50:00'),
  r('DK-20261206-002', 'HV202805', 'IELTS65-K12A', 'PENDING', '2026-12-06T20:05:00'),

  // Other statuses for the staff views
  r('DK-20261125-001', 'HV202806', 'JLPT-N3-K08', 'CONFIRMED', '2026-11-25T10:00:00', { sessionsDone: 2 }),
  r('DK-20261126-001', 'HV202807', 'KOR-TOPIK-K05', 'REJECTED', '2026-11-26T11:30:00', { rejectReason: 'Lớp đã đủ sĩ số' }),
  r('DK-20261127-001', 'HV202808', 'COMM-B1-K06', 'CANCELLED', '2026-11-27T16:20:00'),
]

export const notifications = [
  { id: 'n1', title: 'Lịch nghỉ Dương lịch và lịch học bù các lớp buổi tối', publishedAt: '2026-12-13', isNew: true },
  { id: 'n2', title: 'Khai giảng các lớp IELTS Intensive 6.5 tháng 12 - mở đăng ký đến hết 14/12', publishedAt: '2026-12-08', isNew: false },
  { id: 'n3', title: 'Cập nhật quy định hủy đăng ký: không áp dụng sau ngày khai giảng', publishedAt: '2026-11-28', isNew: false },
]
