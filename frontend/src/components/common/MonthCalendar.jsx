import { LeftOutlined, RightOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import { useEffect, useMemo, useRef, useState } from 'react'
import studentApi from '../../api/studentApi'
import useApi from '../../hooks/useApi'
import { TODAY } from '../../utils/today'
import styles from './MonthCalendar.module.scss'

const HEADERS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN']
const KEY = 'YYYY-MM-DD'

/**
 * Month grid (Monday first) with dots on days that have sessions.
 * Tự tải buổi học của tháng đang xem từ homeSchedule. Keyboard: arrows move the day, Enter selects.
 */
export default function MonthCalendar() {
  const [month, setMonth] = useState(TODAY.startOf('month'))
  const [selected, setSelected] = useState(TODAY)
  const gridRef = useRef(null)
  const shouldFocus = useRef(false)

  const monthKey = month.format('YYYY-MM')
  const { data } = useApi(() => studentApi.homeSchedule(monthKey), [monthKey])
  const sessions = useMemo(() => Object.fromEntries((data || []).map((d) => [d.date, d.sessions])), [data])

  const cells = useMemo(() => {
    const offset = (month.day() + 6) % 7
    const total = Math.ceil((offset + month.daysInMonth()) / 7) * 7
    const first = month.subtract(offset, 'day')
    return Array.from({ length: total }, (_, i) => first.add(i, 'day'))
  }, [month])

  useEffect(() => {
    if (!shouldFocus.current) return
    shouldFocus.current = false
    gridRef.current?.querySelector(`[data-date="${selected.format(KEY)}"]`)?.focus()
  }, [selected, month])

  const go = (target) => {
    setSelected(target)
    setMonth(target.startOf('month'))
  }
  const shiftMonth = (delta) => {
    const next = month.add(delta, 'month')
    setMonth(next)
    setSelected(next.isSame(TODAY, 'month') ? TODAY : next)
  }
  const onKeyDown = (e) => {
    const step = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 }[e.key]
    if (step === undefined) return
    e.preventDefault()
    shouldFocus.current = true
    go(selected.add(step, 'day'))
  }

  const daySessions = sessions[selected.format(KEY)] || []

  return (
    <div>
      <div className={styles.header}>
        <h3 className={styles.title} aria-live="polite">{`Tháng ${month.format('MM/YYYY')}`}</h3>
        <div className={styles.nav}>
          <Button size="small" className={styles.navBtn} icon={<LeftOutlined />} aria-label="Tháng trước" onClick={() => shiftMonth(-1)} />
          <Button size="small" className={styles.navBtn} icon={<RightOutlined />} aria-label="Tháng sau" onClick={() => shiftMonth(1)} />
          <Button size="small" type="link" onClick={() => go(TODAY)}>Hôm nay</Button>
        </div>
      </div>

      <div className={styles.weekdays} aria-hidden="true">
        {HEADERS.map((h) => <span key={h}>{h}</span>)}
      </div>
      <div key={month.format('YYYY-MM')} ref={gridRef} className={styles.grid} role="grid" aria-label={`Lịch học tháng ${month.format('MM/YYYY')}`} onKeyDown={onKeyDown}>
        {cells.map((d) => {
          const key = d.format(KEY)
          const inMonth = d.isSame(month, 'month')
          const isToday = d.isSame(TODAY, 'day')
          const isSelected = d.isSame(selected, 'day')
          const count = inMonth ? sessions[key]?.length || 0 : 0
          const cls = [styles.day, !inMonth && styles.outside, isToday && styles.today, isSelected && styles.selected].filter(Boolean).join(' ')
          return (
            <button
              key={key}
              type="button"
              role="gridcell"
              data-date={key}
              className={cls}
              tabIndex={isSelected ? 0 : -1}
              aria-selected={isSelected}
              aria-current={isToday ? 'date' : undefined}
              aria-label={`${d.format('DD/MM/YYYY')}${count ? `, ${count} buổi học` : ''}${isToday ? ', hôm nay' : ''}`}
              onClick={() => go(d)}
            >
              <span>{d.date()}</span>
              {count > 0 && <i className={styles.dot} />}
            </button>
          )
        })}
      </div>

      <div className={styles.list} aria-live="polite">
        {daySessions.length === 0 ? (
          <p className={styles.empty}>Không có buổi học</p>
        ) : (
          daySessions.map((s) => (
            <p key={`${s.classCode}-${s.startTime}`} className={styles.session}>
              <strong>{`${s.startTime.slice(0, 5)} - ${s.endTime.slice(0, 5)}`}</strong>
              <span>{`${s.classCode} · ${s.roomName}`}</span>
            </p>
          ))
        )}
      </div>
    </div>
  )
}
