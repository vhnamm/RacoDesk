// Danh sách ngôn ngữ / trình độ lấy từ BE (GET /languages). Ở đây chỉ còn nhãn cố định.
export const DURATION_OPTIONS = [2, 3, 4, 6].map((m) => ({ value: m, label: `${m} tháng` }))

// Giá trị gửi lên BE là OFFLINE | ONLINE | HYBRID
export const FORMAT_LABEL = { OFFLINE: 'Trực tiếp', ONLINE: 'Online', HYBRID: 'Hybrid' }
export const FORMAT_OPTIONS = Object.entries(FORMAT_LABEL).map(([value, label]) => ({ value, label }))
