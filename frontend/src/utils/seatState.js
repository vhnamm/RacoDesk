/** CLOSED (đã kết thúc / ngừng nhận) | FULL | ALMOST_FULL (còn <= 10% chỗ) | AVAILABLE — tính từ ClassDto của BE. */
export function seatState(cls) {
  const remaining = cls.remainingSeats
  if (cls.status === 'ENDED' || !cls.open) return 'CLOSED'
  if (remaining <= 0) return 'FULL'
  if (remaining <= Math.max(1, Math.floor(cls.maxStudents * 0.1))) return 'ALMOST_FULL'
  return 'AVAILABLE'
}
