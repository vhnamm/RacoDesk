import { TODAY } from './today'

// DK-YYYYMMDD-XXX, XXX = running number within the day
export function generateRegistrationCode(existingCodes = []) {
  const prefix = `DK-${TODAY.format('YYYYMMDD')}-`
  const used = existingCodes
    .filter((c) => c.startsWith(prefix))
    .map((c) => Number(c.slice(prefix.length)))
    .filter((n) => !Number.isNaN(n))
  const next = (used.length ? Math.max(...used) : 0) + 1
  return `${prefix}${String(next).padStart(3, '0')}`
}
