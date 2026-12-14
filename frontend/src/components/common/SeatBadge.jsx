import StatusTag from './StatusTag'

/**
 * Class capacity badge.
 * variant "remaining" (student): "Còn 5/25 chỗ", "Sắp đầy (1/25 chỗ)", "Hết chỗ (0/25)".
 * variant "fill" (staff): "18/25", "24/25 • Sắp đầy", "20/20 • Đã đầy".
 * `seats` comes from store.classSeats(cls); `confirmed` is only needed for variant "fill".
 */
export default function SeatBadge({ seats, confirmed, variant = 'remaining' }) {
  const { remaining, max, state } = seats
  if (variant === 'fill') {
    if (state === 'FULL') return <StatusTag tone="error">{`${confirmed}/${max} • Đã đầy`}</StatusTag>
    if (state === 'ALMOST_FULL') return <StatusTag tone="warning">{`${confirmed}/${max} • Sắp đầy`}</StatusTag>
    return <StatusTag tone="success">{`${confirmed}/${max}`}</StatusTag>
  }
  if (state === 'FULL' || state === 'CLOSED') return <StatusTag tone="error">{`Hết chỗ (0/${max})`}</StatusTag>
  if (state === 'ALMOST_FULL') return <StatusTag tone="warning">{`Sắp đầy (${remaining}/${max} chỗ)`}</StatusTag>
  return <StatusTag tone="success">{`Còn ${remaining}/${max} chỗ`}</StatusTag>
}
