// Semantic groups: tone -> colours (see FRONTEND.md section 3.2)
export const TONES = {
  success: { text: '#15803D', bg: '#DCFCE7', badgeText: '#166534' },
  warning: { text: '#B45309', bg: '#FEF3C7', badgeText: '#92400E' },
  error: { text: '#DC2626', bg: '#FEE2E2', badgeText: '#991B1B' },
  neutral: { text: '#5E7085', bg: '#F1F5F9', badgeText: '#4A5E73' },
}

export const REGISTRATION_STATUS = {
  PENDING: { label: 'Chờ xác nhận', tone: 'warning' },
  CONFIRMED: { label: 'Đã xác nhận', tone: 'success' },
  REJECTED: { label: 'Từ chối', tone: 'error' },
  CANCELLED: { label: 'Đã hủy', tone: 'error' },
  COMPLETED: { label: 'Đã hoàn thành', tone: 'success' },
}

export const ACTIVE_STATUSES = ['PENDING', 'CONFIRMED']
export const HISTORY_STATUSES = ['COMPLETED', 'CANCELLED', 'REJECTED']

export const REJECT_REASONS = ['Lớp đã đủ sĩ số', 'Thông tin đăng ký không hợp lệ', 'Trùng lịch học', 'Lý do khác']
