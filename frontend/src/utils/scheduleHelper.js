// schedules: mảng lịch học của BE [{ dayOfWeek (2..8, 8 = Chủ nhật), dayLabel ('T2'..'CN'), startTime, endTime }]
// Mọi ngày học của một lớp dùng chung một khung giờ.
const hhmm = (t) => (t ? t.slice(0, 5) : '')
const sorted = (schedules) => [...(schedules ?? [])].sort((a, b) => a.dayOfWeek - b.dayOfWeek)

export const scheduleDays = (schedules) => sorted(schedules).map((s) => s.dayLabel)
export const scheduleStart = (schedules) => hhmm(schedules?.[0]?.startTime)
export const scheduleEnd = (schedules) => hhmm(schedules?.[0]?.endTime)

// short: "T2 · T4 · T6, 18:30" ; full: "T2 - T4 - T6 (18:30 - 20:30) • Phòng 302"
export function formatSchedule(schedules, { full = false, room } = {}) {
  if (!schedules?.length) return ''
  const days = scheduleDays(schedules)
  if (!full) return `${days.join(' · ')}, ${scheduleStart(schedules)}`
  const base = `${days.join(' - ')} (${scheduleStart(schedules)} - ${scheduleEnd(schedules)})`
  return room ? `${base} • ${room}` : base
}

export const formatDaysRange = (schedules) => {
  const days = scheduleDays(schedules)
  if (days.join() === 'T7,CN') return 'T7 - Chủ nhật'
  return days.join(' - ')
}

export const formatTimeRoom = (schedules, room) => `${scheduleStart(schedules)} - ${scheduleEnd(schedules)} · ${room}`

/** Thứ trong form (T2..CN) -> số BE (2..8) và ngược lại */
export const DAY_NUMBER = { T2: 2, T3: 3, T4: 4, T5: 5, T6: 6, T7: 7, CN: 8 }
