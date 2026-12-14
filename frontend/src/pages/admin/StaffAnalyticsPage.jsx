import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Col, DatePicker, Empty, Progress, Row, Select, Statistic, Table } from 'antd'
import dayjs from 'dayjs'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import { LANGUAGES, LANGUAGE_OPTIONS, LEVEL_OPTIONS } from '../../constants/languages'
import { formatDate } from '../../utils/formatDate'
import { useStore } from '../../context/StoreContext'
import styles from './StaffAnalyticsPage.module.scss'

const EMPTY = { language: undefined, level: undefined, range: null }

const barColor = (pct) => {
  if (pct >= 100) return '#DC2626'
  if (pct >= 90) return '#15803D'
  return '#2573AC'
}

export default function StaffAnalyticsPage() {
  const navigate = useNavigate()
  const { classes, registrations, getCourse, confirmedCount } = useStore()
  const [draft, setDraft] = useState(EMPTY)
  const [applied, setApplied] = useState(EMPTY)

  const rows = useMemo(() => {
    return classes
      .filter((c) => !c.ended)
      .map((c) => ({ cls: c, course: getCourse(c.courseId) }))
      .filter(({ cls, course }) => {
        if (!course) return false
        if (applied.language && course.language !== applied.language) return false
        if (applied.level && course.level !== applied.level) return false
        if (applied.range?.[0] && dayjs(cls.startDate).isBefore(applied.range[0], 'day')) return false
        if (applied.range?.[1] && dayjs(cls.startDate).isAfter(applied.range[1], 'day')) return false
        return true
      })
      .map(({ cls, course }) => {
        const confirmed = confirmedCount(cls.id)
        const pending = registrations.filter((r) => r.classId === cls.id && r.status === 'PENDING').length
        const rate = cls.maxStudents ? Math.round((confirmed / cls.maxStudents) * 1000) / 10 : 0
        return { key: cls.id, cls, course, confirmed, pending, rate }
      })
      .sort((a, b) => b.rate - a.rate)
  }, [classes, registrations, getCourse, confirmedCount, applied])

  const openRows = rows.filter((r) => r.cls.isOpen)
  const kpi = {
    confirmed: rows.reduce((s, r) => s + r.confirmed, 0),
    pending: rows.reduce((s, r) => s + r.pending, 0),
    open: openRows.length,
    avg: openRows.length ? Math.round((openRows.reduce((s, r) => s + r.rate, 0) / openRows.length) * 10) / 10 : 0,
  }

  const isFiltering = !!(applied.language || applied.level || applied.range)
  const summary = [
    applied.language && `Ngôn ngữ: ${LANGUAGES[applied.language].name}`,
    applied.level && `Trình độ: ${applied.level}`,
    applied.range && `Khai giảng: ${applied.range[0].format('DD/MM/YYYY')} - ${applied.range[1].format('DD/MM/YYYY')}`,
  ].filter(Boolean)

  const columns = [
    { title: 'Khóa học', dataIndex: ['course', 'name'], key: 'course', width: 260, render: (v) => <span className={styles.course}>{v}</span> },
    { title: 'Mã lớp', key: 'code', width: 140, render: (_, r) => <CodeText>{r.cls.code}</CodeText> },
    {
      title: 'Ngôn ngữ - Trình độ',
      width: 150,
      key: 'lang',
      render: (_, r) => <span className={styles.muted}>{`${LANGUAGES[r.course.language]?.name} · ${r.course.level}`}</span>,
    },
    { title: 'Khai giảng', key: 'start', width: 120, render: (_, r) => <span className={styles.num}>{formatDate(r.cls.startDate)}</span> },
    {
      title: 'Chờ duyệt',
      width: 90,
      key: 'pending',
      align: 'right',
      render: (_, r) => <span className={`${styles.num} ${r.pending ? styles.warn : styles.muted}`}>{r.pending}</span>,
    },
    { title: 'Đã xác nhận', key: 'confirmed', align: 'right', width: 110, render: (_, r) => <span className={`${styles.num} ${styles.strong}`}>{r.confirmed}</span> },
    { title: 'Sĩ số tối đa', key: 'max', align: 'right', width: 110, render: (_, r) => <span className={styles.num}>{r.cls.maxStudents}</span> },
    {
      title: 'Tỷ lệ lấp đầy',
      width: 200,
      key: 'rate',
      sorter: (a, b) => a.rate - b.rate,
      defaultSortOrder: 'descend',
      render: (_, r) => (
        <div className={styles.fill}>
          <Progress percent={Math.min(100, r.rate)} showInfo={false} strokeColor={barColor(r.rate)} size={['100%', 6]} aria-label={`Tỷ lệ lấp đầy lớp ${r.cls.code}`} />
          <span className={styles.pct} style={{ color: barColor(r.rate) }}>{`${Math.round(r.rate)}%`}</span>
        </div>
      ),
    },
  ]

  const cards = [
    { key: 'confirmed', label: 'Đã xác nhận', value: kpi.confirmed, unit: 'học viên', color: '#2573AC' },
    { key: 'pending', label: 'Chờ xác nhận', value: kpi.pending, unit: 'đơn', color: '#B45309', onClick: () => navigate('/admin/registrations') },
    { key: 'open', label: 'Lớp đang mở', value: kpi.open, unit: 'lớp', color: '#0F172A' },
    { key: 'avg', label: 'Tỷ lệ lấp đầy TB', value: kpi.avg, unit: '%', color: '#15803D', precision: 1, unitPrefix: false },
  ]

  return (
    <div className={styles.page}>
      <PageHeader title="Thống kê & Báo cáo Tuyển sinh" description="Theo dõi số lượng học viên đã xác nhận, đơn chờ duyệt và tỷ lệ lấp đầy sĩ số của các lớp đang mở" />

      <section className={styles.filterCard} aria-label="Bộ lọc thống kê">
        <Row gutter={[12, 12]} align="bottom">
          <Col xs={24} md={12} lg={6}>
            <label className={styles.label} htmlFor="stat-language">Ngôn ngữ</label>
            <Select
              id="stat-language"
              className={styles.full}
              allowClear
              placeholder="Tất cả ngôn ngữ"
              options={LANGUAGE_OPTIONS}
              value={draft.language}
              onChange={(v) => setDraft((d) => ({ ...d, language: v }))}
            />
          </Col>
          <Col xs={24} md={12} lg={6}>
            <label className={styles.label} htmlFor="stat-level">Trình độ</label>
            <Select
              id="stat-level"
              className={styles.full}
              allowClear
              placeholder="Tất cả trình độ"
              options={LEVEL_OPTIONS}
              value={draft.level}
              onChange={(v) => setDraft((d) => ({ ...d, level: v }))}
            />
          </Col>
          <Col xs={24} md={14} lg={8}>
            <label className={styles.label} htmlFor="stat-range">Khoảng ngày khai giảng</label>
            <DatePicker.RangePicker
              id="stat-range"
              className={styles.full}
              format="DD/MM/YYYY"
              placeholder={['Từ ngày', 'Đến ngày']}
              value={draft.range}
              onChange={(v) => setDraft((d) => ({ ...d, range: v }))}
            />
          </Col>
          <Col xs={24} md={10} lg={4}>
            <div className={styles.actions}>
              <Button type="primary" onClick={() => setApplied(draft)}>Áp dụng</Button>
              <Button
                onClick={() => {
                  setDraft(EMPTY)
                  setApplied(EMPTY)
                }}
              >
                Đặt lại
              </Button>
            </div>
          </Col>
        </Row>
        {isFiltering && <p className={styles.summary} aria-live="polite">{`Đang lọc theo: ${summary.join(' • ')}`}</p>}
      </section>

      <Row gutter={[24, 24]}>
        {cards.map((k) => {
          const body = (
            <>
              <span className={styles.kpiLabel}>{k.label}</span>
              <Statistic
                value={k.value}
                precision={k.precision}
                suffix={k.unit === '%' ? '%' : <span style={{ fontSize: 24 }}>{` ${k.unit}`}</span>}
                styles={{ content: { color: k.color, fontSize: 28 } }}
              />
            </>
          )
          return (
            <Col key={k.key} xs={24} md={12} xl={6}>
              {k.onClick ? (
                <button type="button" className={styles.kpi} onClick={k.onClick} aria-label={`${k.label}: ${k.value} ${k.unit}. Mở trang Duyệt đăng ký`}>
                  {body}
                </button>
              ) : (
                <div className={styles.kpi}>{body}</div>
              )}
            </Col>
          )
        })}
      </Row>

      <div className={styles.tableCard}>
        <Table
          columns={columns}
          dataSource={rows}
          pagination={false}
          scroll={{ x: 760 }} tableLayout="auto"
          locale={{
            emptyText: (
              <div className={styles.empty}>
                <Empty image={null} description="Không có lớp nào khớp bộ lọc. Thử mở rộng khoảng ngày khai giảng hoặc đặt lại bộ lọc." />
                <Button onClick={() => { setDraft(EMPTY); setApplied(EMPTY) }}>Đặt lại bộ lọc</Button>
              </div>
            ),
          }}
        />
      </div>
    </div>
  )
}
