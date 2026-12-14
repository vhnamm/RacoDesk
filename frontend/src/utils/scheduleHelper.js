import dayjs from 'dayjs'
import { DAY_TO_DAYJS, WEEK_DAYS } from '../constants/schedule'

// schedule: { days: ['T2','T4','T6'], start: '18:30', end: '20:30' }
const toMinutes = (t) => {
  const [h, m] = t.split(':').map(Number)
  return h * 60 + m
}

export function checkScheduleOverlap(a, b) {
  if (!a || !b || !a.days?.length || !b.days?.length) return false
  if (!a.days.some((d) => b.days.includes(d))) return false
  return toMinutes(a.start) < toMinutes(b.end) && toMinutes(b.start) < toMinutes(a.end)
}

const sortDays = (days) => [...days].sort((x, y) => WEEK_DAYS.indexOf(x) - WEEK_DAYS.indexOf(y))

// short: "T2 · T4 · T6, 18:30" ; full: "T2 - T4 - T6 (18:30 - 20:30) • Phòng 302"
export function formatSchedule(schedule, { full = false, room } = {}) {
  if (!schedule) return ''
  const days = sortDays(schedule.days)
  if (!full) return `${days.join(' · ')}, ${schedule.start}`
  const base = `${days.join(' - ')} (${schedule.start} - ${schedule.end})`
  return room ? `${base} • ${room}` : base
}

export const formatDaysRange = (schedule) => {
  const days = sortDays(schedule.days)
  if (days.join() === 'T7,CN') return 'T7 - Chủ nhật'
  return days.join(' - ')
}

export const formatTimeRoom = (schedule, room) => `${schedule.start} - ${schedule.end} · ${room}`

// Sessions of the given classes within a month. Returns { 'YYYY-MM-DD': [{ time, classCode, room }] }.
export function getSessionsInMonth(classes, month) {
  const result = {}
  const start = dayjs(month).startOf('month')
  const total = start.daysInMonth()
  classes.forEach((cls) => {
    const first = dayjs(cls.startDate)
    for (let i = 0; i < total; i += 1) {
      const day = start.add(i, 'day')
      if (day.isBefore(first, 'day')) continue
      const label = Object.keys(DAY_TO_DAYJS).find((k) => DAY_TO_DAYJS[k] === day.day())
      if (!cls.schedule.days.includes(label)) continue
      const key = day.format('YYYY-MM-DD')
      ;(result[key] ||= []).push({ time: cls.schedule.start, classCode: cls.code, room: cls.room })
    }
  })
  Object.values(result).forEach((list) => list.sort((a, b) => a.time.localeCompare(b.time)))
  return result
}
