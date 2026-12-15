import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { App, Button, Col, DatePicker, Empty, Progress, Row, Select, Statistic, Table } from 'antd'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import { formatDate } from '../../utils/formatDate'
import adminApi from '../../api/adminApi'
import catalogApi from '../../api/catalogApi'
import useApi from '../../hooks/useApi'
import styles from './StaffAnalyticsPage.module.scss'

const EMPTY = { languageId: undefined, levelId: undefined, range: null }

const barColor = (pct) => {
  if (pct >= 100) return '#DC2626'
  if (pct >= 90) return '#15803D'
  return '#2573AC'
}

export default function StaffAnalyticsPage() {
  const navigate = useNavigate()
  const { message } = App.useApp()
  const [draft, setDraft] = useState(EMPTY)
  const [applied, setApplied] = useState(EMPTY)

  const languages = useApi(() => catalogApi.languages(), []).data || []
  const lang = languages.find((l) => l.id === applied.languageId)
  const level = lang?.levels.find((l) => l.id === applied.levelId)
  const languageOptions = languages.map((l) => ({ value: l.id, label: l.name }))
  const levelOptions = (languages.find((l) => l.id === draft.languageId)?.levels || []).map((l) => ({ value: l.id, label: l.name }))

  const filter = {
    languageId: applied.languageId,
    levelId: applied.levelId,
    startFrom: applied.range?.[0]?.format('YYYY-MM-DD'),
    startTo: applied.range?.[1]?.format('YYYY-MM-DD'),
  }
  const overview = useApi(() => adminApi.statisticsOverview(filter), [applied])
  const classes = useApi(() => adminApi.statisticsClasses({ ...filter, page: 0, size: 100, sort: 'fillRate,desc' }), [applied])
  const rows = classes.data?.content || []
  const kpi = overview.data || {}

  useEffect(() => {
    const err = overview.error || classes.error
    if (err) message.error(err.message)
  }, [overview.error, classes.error, message])

  const isFiltering = !!(applied.languageId || applied.levelId || applied.range)
  const summary = [
    lang && `Ngôn ngữ: ${lang.name}`,
    level && `Trình độ: ${level.name}`,
    applied.range && `Khai giảng: ${applied.range[0].format('DD/MM/YYYY')} - ${applied.range[1].format('DD/MM/YYYY')}`,
  ].filter(Boolean)

  const columns = [
    { title: 'Khóa học', dataIndex: 'courseName', key: 'course', width: 260, render: (v) => <span className={styles.course}>{v}</span> },
    { title: 'Mã lớp', key: 'code', width: 140, render: (_, r) => <CodeText>{r.classCode}</CodeText> },
    {
      title: 'Ngôn ngữ - Trình độ',
      width: 150,
      key: 'lang',
      render: (_, r) => <span className={styles.muted}>{`${r.languageName} · ${r.levelName}`}</span>,
    },
    { title: 'Khai giảng', key: 'start', width: 120, render: (_, r) => <span className={styles.num}>{formatDate(r.startDate)}</span> },
    {
      title: 'Chờ duyệt',
      width: 90,
      key: 'pending',
      align: 'right',
      render: (_, r) => <span className={`${styles.num} ${r.pending ? styles.warn : styles.muted}`}>{r.pending}</span>,
    },
    { title: 'Đã xác nhận', key: 'confirmed', align: 'right', width: 110, render: (_, r) => <span className={`${styles.num} ${styles.strong}`}>{r.confirmed}</span> },
    { title: 'Sĩ số tối đa', key: 'max', align: 'right', width: 110, render: (_, r) => <span className={styles.num}>{r.maxStudents}</span> },
    {
      title: 'Tỷ lệ lấp đầy',
      width: 200,
      key: 'rate',
      render: (_, r) => (
        <div className={styles.fill}>
          <Progress percent={Math.min(100, r.fillRate)} showInfo={false} strokeColor={barColor(r.fillRate)} size={['100%', 6]} aria-label={`Tỷ lệ lấp đầy lớp ${r.classCode}`} />
          <span className={styles.pct} style={{ color: barColor(r.fillRate) }}>{`${Math.round(r.fillRate)}%`}</span>
        </div>
      ),
    },
  ]

  const cards = [
    { key: 'confirmed', label: 'Đã xác nhận', value: kpi.confirmedStudents ?? 0, unit: 'học viên', color: '#2573AC' },
    { key: 'pending', label: 'Chờ xác nhận', value: kpi.pendingRegistrations ?? 0, unit: 'đơn', color: '#B45309', onClick: () => navigate('/admin/registrations') },
    { key: 'open', label: 'Lớp đang mở', value: kpi.acceptingClasses ?? 0, unit: 'lớp', color: '#0F172A' },
    { key: 'avg', label: 'Tỷ lệ lấp đầy TB', value: kpi.fillRate ?? 0, unit: '%', color: '#15803D', precision: 1, unitPrefix: false },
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
              options={languageOptions}
              value={draft.languageId}
              onChange={(v) => setDraft((d) => ({ ...d, languageId: v, levelId: undefined }))}
            />
          </Col>
          <Col xs={24} md={12} lg={6}>
            <label className={styles.label} htmlFor="stat-level">Trình độ</label>
            <Select
              id="stat-level"
              className={styles.full}
              allowClear
              placeholder="Tất cả trình độ"
              options={levelOptions}
              value={draft.levelId}
              onChange={(v) => setDraft((d) => ({ ...d, levelId: v }))}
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
          rowKey="classId"
          loading={classes.loading}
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
