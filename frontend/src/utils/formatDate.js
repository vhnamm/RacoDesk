import dayjs from 'dayjs'
import { TODAY } from './today'

export const formatDate = (d) => (d ? dayjs(d).format('DD/MM/YYYY') : '')
export const formatDateTime = (d) => (d ? dayjs(d).format('DD/MM/YYYY HH:mm') : '')

export function formatRelativeDay(d) {
  const diff = dayjs(d).startOf('day').diff(TODAY.startOf('day'), 'day')
  if (diff === 0) return 'Hôm nay'
  if (diff === 1) return 'Ngày mai'
  return dayjs(d).format('DD/MM')
}
