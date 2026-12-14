import { Tag } from 'antd'
import { REGISTRATION_STATUS, TONES } from '../../constants/statuses'

/**
 * Status badge. Always shows text (never colour alone).
 * Use `status` (PENDING...) for registrations, or `tone` + `children` for ad-hoc badges.
 */
export default function StatusTag({ status, tone, children }) {
  const config = status ? REGISTRATION_STATUS[status] : { tone, label: children }
  const colors = TONES[config.tone] || TONES.neutral
  return (
    <Tag variant="filled" style={{ background: colors.bg, color: colors.badgeText, margin: 0, fontWeight: 500, fontSize: 12 }}>
      {config.label}
    </Tag>
  )
}
