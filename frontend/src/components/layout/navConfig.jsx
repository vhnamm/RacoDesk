import {
  BarChartOutlined,
  BookOutlined,
  CheckSquareOutlined,
  HomeOutlined,
  ReadOutlined,
  ScheduleOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons'

export const STUDENT_NAV = {
  groupLabel: 'ĐÀO TẠO',
  items: [
    { key: '/student/home', icon: <HomeOutlined />, label: 'Trang chủ' },
    { key: '/student/courses', icon: <ReadOutlined />, label: 'Khóa học & Đăng ký lớp' },
    { key: '/student/my-registrations', icon: <ScheduleOutlined />, label: 'Lớp đã đăng ký & Lịch sử' },
    { key: '/student/profile', icon: <UserOutlined />, label: 'Hồ sơ cá nhân' },
  ],
}

export const ADMIN_NAV = {
  groupLabel: null,
  items: [
    { key: '/admin/dashboard', icon: <BarChartOutlined />, label: 'Thống kê & Báo cáo' },
    { key: '/admin/courses', icon: <ReadOutlined />, label: 'Quản lý Khóa học' },
    { key: '/admin/teachers', icon: <UserOutlined />, label: 'Quản lý Giảng viên' },
    { key: '/admin/classes', icon: <BookOutlined />, label: 'Quản lý Lớp học' },
    { key: '/admin/registrations', icon: <CheckSquareOutlined />, label: 'Duyệt Đăng ký học', pendingBadge: true },
    { key: '/admin/students', icon: <TeamOutlined />, label: 'Danh sách Học viên' },
  ],
}

// Route -> breadcrumb label. Dynamic routes are resolved in TopHeader.
export const PAGE_TITLES = {
  '/student/home': 'Trang chủ',
  '/student/courses': 'Khóa học & Đăng ký lớp',
  '/student/my-registrations': 'Lớp đã đăng ký & Lịch sử',
  '/student/profile': 'Hồ sơ học viên',
  '/admin/dashboard': 'Thống kê & Báo cáo',
  '/admin/courses': 'Quản lý Khóa học',
  '/admin/teachers': 'Quản lý Giảng viên',
  '/admin/classes': 'Quản lý Lớp học',
  '/admin/registrations': 'Duyệt Đăng ký học',
  '/admin/students': 'Danh sách Học viên',
}
