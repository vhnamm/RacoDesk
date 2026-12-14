import { LeftOutlined, PlusOutlined, RightOutlined } from '@ant-design/icons'
import { Alert, App, Avatar, Button, Col, Progress, Row, Segmented, Skeleton, Tooltip } from 'antd'
import { Component, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import CodeText from '../../components/common/CodeText'
import LanguageBadge from '../../components/common/LanguageBadge'
import Mascot from '../../components/common/Mascot'
import MonthCalendar from '../../components/common/MonthCalendar'
import SectionHeader from '../../components/common/SectionHeader'
import StatusTag from '../../components/common/StatusTag'
import { useAuth } from '../../context/AuthContext'
import { useStore } from '../../context/StoreContext'
import { formatDate, formatRelativeDay } from '../../utils/formatDate'
import { formatSchedule, getSessionsInMonth } from '../../utils/scheduleHelper'
import { getInitials } from '../../utils/getInitials'
import { TODAY } from '../../utils/today'
import styles from './StudentHomePage.module.scss'

const LOAD_MS = 400
const shortName = (name) => name.split(' - ')[0]
const roomNumber = (room) => room.replace(/^Phòng /, '')

/** Simulated initial load so the skeleton shapes are visible. */
function useInitialLoad() {
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    const t = setTimeout(() => setLoading(false), LOAD_MS)
    return () => clearTimeout(t)
  }, [])
  return loading
}

/** Isolates failures: one broken block shows its own error + retry while the others keep rendering. */
class BlockBoundary extends Component {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  render() {
    if (!this.state.failed) return this.props.children
    return (
      <div className={styles.blockError}>
        <Alert
          type="error"
          showIcon
          title={`Không tải được ${this.props.name}`}
          description="Dữ liệu chưa được tải xong. Kiểm tra kết nối rồi thử lại."
          action={<Button size="small" onClick={() => this.setState({ failed: false })}>Thử lại</Button>}
        />
      </div>
    )
  }
}

function collectSessions(classes, from, days) {
  const months = new Map()
  for (let i = 0; i < days; i += 1) {
    const m = from.add(i, 'day').startOf('month')
    months.set(m.format('YYYY-MM'), m)
  }
  const merged = {}
  months.forEach((m) => Object.assign(merged, getSessionsInMonth(classes, m)))
  return merged
}

function WelcomeCard({ firstName, classes }) {
  const nextSession = useMemo(() => {
    const sessions = collectSessions(classes, TODAY, 21)
    const key = Object.keys(sessions).sort().find((k) => k >= TODAY.format('YYYY-MM-DD'))
    if (!key) return null
    const s = sessions[key][0]
    const cls = classes.find((c) => c.code === s.classCode)
    return { date: key, cls }
  }, [classes])

  const weekCount = useMemo(() => {
    const monday = TODAY.subtract((TODAY.day() + 6) % 7, 'day')
    const sessions = collectSessions(classes, monday, 7)
    let n = 0
    for (let i = 0; i < 7; i += 1) n += sessions[monday.add(i, 'day').format('YYYY-MM-DD')]?.length || 0
    return n
  }, [classes])

  const scrollToCalendar = () => {
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    document.getElementById('home-calendar')?.scrollIntoView({ behavior: reduce ? 'auto' : 'smooth', block: 'start' })
  }

  return (
    <div className={`${styles.card} ${styles.welcome}`}>
      <div className={styles.welcomeLeft}>
        <Mascot size={112} />
        <div>
          <h1 className={styles.greeting}>{`Chào ${firstName}`}</h1>
          <p className={styles.muted}>{weekCount > 0 ? `Bạn có ${weekCount} buổi học trong tuần này.` : 'Tuần này bạn chưa có buổi học nào.'}</p>
        </div>
      </div>
      <div className={styles.next}>
        <span className={styles.label}>Buổi học tiếp theo</span>
        {nextSession ? (
          <>
            <strong className={styles.nextTime}>{`${formatRelativeDay(nextSession.date)}, ${nextSession.cls.schedule.start} – ${nextSession.cls.schedule.end}`}</strong>
            <span className={styles.nextClass}>{`${nextSession.cls.code} · ${nextSession.cls.room}`}</span>
            <Button type="link" className={styles.linkBtn} onClick={scrollToCalendar}>Xem lịch tuần</Button>
          </>
        ) : (
          <>
            <strong className={styles.nextTime}>Chưa có buổi học nào</strong>
            <Link to="/student/courses">Khám phá khóa học</Link>
          </>
        )}
      </div>
    </div>
  )
}

function NotificationCard({ notifications }) {
  const items = useMemo(() => [...notifications].sort((a, b) => b.publishedAt.localeCompare(a.publishedAt)), [notifications])
  const [index, setIndex] = useState(0)
  const current = items[index]
  const step = (delta) => setIndex((i) => (i + delta + items.length) % items.length)

  return (
    <div className={`${styles.card} ${styles.notice}`}>
      <div className={styles.noticeHead}>
        <h2 className={styles.cardTitle}>Thông báo</h2>
        {items.length > 1 && (
          <div className={styles.arrows}>
            <Button className={styles.arrow} icon={<LeftOutlined />} aria-label="Thông báo trước" onClick={() => step(-1)} />
            <Button className={styles.arrow} icon={<RightOutlined />} aria-label="Thông báo sau" onClick={() => step(1)} />
          </div>
        )}
      </div>
      {current ? (
        <div key={current.id} className={styles.noticeBody} aria-live="polite">
          <p className={styles.noticeTitle}>{current.title}</p>
          <div className={styles.noticeFoot}>
            <span className={styles.muted}>{formatDate(current.publishedAt)}</span>
            {current.isNew && <span className={styles.newBadge}>Mới</span>}
          </div>
        </div>
      ) : (
        <p className={styles.muted}>Chưa có thông báo mới</p>
      )}
    </div>
  )
}

function ClassCard({ reg, completed }) {
  const { getClass, getCourse } = useStore()
  const { message } = App.useApp()
  const cls = getClass(reg.classId)
  const course = getCourse(cls.courseId)
  const done = completed ? course.sessions : reg.sessionsDone
  return (
    <article className={`${styles.card} ${styles.classCard}`}>
      <div className={styles.classTop}>
        <LanguageBadge language={course.language} level={course.level} />
        <CodeText>{cls.code}</CodeText>
      </div>
      <h3 className={styles.className}>{shortName(course.name)}</h3>
      <dl className={styles.facts}>
        <div>
          <dt>Lịch học</dt>
          <dd>{formatSchedule(cls.schedule)}</dd>
        </div>
        <div>
          <dt>Phòng</dt>
          <dd>{roomNumber(cls.room)}</dd>
        </div>
      </dl>
      <div className={styles.progress}>
        <div className={styles.progressRow}>
          <span className={styles.label}>Đã học</span>
          <span className={styles.progressValue}>{`${done}/${course.sessions} buổi`}</span>
        </div>
        <Progress percent={Math.round((done / course.sessions) * 100)} showInfo={false} strokeColor={completed ? '#15803D' : '#2573AC'} size={['100%', 6]} aria-label={`Đã học ${done} trên ${course.sessions} buổi`} />
      </div>
      <div className={styles.classFoot}>
        {completed ? (
          <StatusTag status="COMPLETED" />
        ) : (
          <span className={styles.teacher}>
            <Avatar size={24} className={styles.avatar}>{getInitials(cls.teacher)}</Avatar>
            <span>{cls.teacher}</span>
          </span>
        )}
        {completed ? (
          <Button type="link" className={styles.linkBtn} onClick={() => message.info('Chứng nhận chưa sẵn sàng để tải. Trung tâm sẽ gửi qua email của bạn.')}>Xem chứng nhận</Button>
        ) : (
          <Link to={`/student/courses/${course.id}`}>Chi tiết lớp</Link>
        )}
      </div>
    </article>
  )
}

function ClassesSection({ regs }) {
  const { classes, courses } = useStore()
  const [tab, setTab] = useState('current')
  const current = regs.filter((r) => r.status === 'CONFIRMED')
  const completed = regs.filter((r) => r.status === 'COMPLETED')
  const shown = tab === 'current' ? current : completed
  const languageCount = useMemo(
    () => new Set(classes.filter((c) => c.isOpen && !c.ended).map((c) => courses.find((x) => x.id === c.courseId)?.language)).size,
    [classes, courses],
  )

  return (
    <section aria-labelledby="home-classes">
      <SectionHeader
        title={<span id="home-classes">Lớp đang học</span>}
        count={current.length}
        extra={
          <>
            <Segmented value={tab} onChange={setTab} options={[{ value: 'current', label: 'Đang học' }, { value: 'done', label: 'Đã hoàn thành' }]} />
            <Link to="/student/my-registrations">Xem tất cả</Link>
          </>
        }
      />
      {current.length === 0 && completed.length === 0 ? (
        <div className={`${styles.card} ${styles.emptyWide}`}>
          <Mascot size={96} />
          <p className={styles.emptyTitle}>Bạn chưa tham gia lớp nào</p>
          <Link to="/student/courses"><Button type="primary">Khám phá khóa học</Button></Link>
        </div>
      ) : (
        <Row gutter={[24, 24]}>
          {shown.map((reg) => (
            <Col key={reg.id} xs={24} md={12} xl={8}>
              <ClassCard reg={reg} completed={tab === 'done'} />
            </Col>
          ))}
          {tab === 'current' && (
            <Col xs={24} md={12} xl={8}>
              <Link to="/student/courses" className={styles.addCard}>
                <span className={styles.plus}><PlusOutlined /></span>
                <strong>Đăng ký thêm khóa học</strong>
                <span className={styles.muted}>{`${languageCount} ngôn ngữ đang mở lớp`}</span>
              </Link>
            </Col>
          )}
          {tab === 'done' && completed.length === 0 && (
            <Col span={24}>
              <p className={styles.muted}>Bạn chưa hoàn thành khóa học nào.</p>
            </Col>
          )}
        </Row>
      )}
    </section>
  )
}

function RecentRegistrations({ regs }) {
  const { getClass, getCourse } = useStore()
  const rows = [...regs].filter((r) => r.status !== 'CANCELLED').sort((a, b) => b.createdAt.localeCompare(a.createdAt)).slice(0, 4)
  return (
    <div className={`${styles.card} ${styles.recent}`}>
      <div className={styles.recentHead}>
        <h2 className={styles.cardTitle}>Đơn đăng ký gần đây</h2>
        <Link to="/student/my-registrations">Xem tất cả</Link>
      </div>
      {rows.length === 0 ? (
        <div className={styles.emptyRecent}>
          <p>Bạn chưa có đơn đăng ký nào</p>
          <Link to="/student/courses">Khám phá khóa học</Link>
        </div>
      ) : (
        <ul className={styles.rows}>
          {rows.map((reg) => {
            const cls = getClass(reg.classId)
            const course = getCourse(cls.courseId)
            return (
              <li key={reg.id} className={styles.row}>
                <div className={styles.rowMain}>
                  <span className={styles.rowTitle}>{`${cls.code} · ${shortName(course.name)}`}</span>
                  <CodeText>{reg.code}</CodeText>
                </div>
                <span className={styles.rowDate} title="Khai giảng">{formatDate(cls.startDate)}</span>
                <span className={`${styles.rowDate} ${styles.muted}`} title="Ngày đăng ký">{formatDate(reg.createdAt)}</span>
                <span className={styles.rowStatus}>
                  {reg.status === 'REJECTED' ? (
                    <Tooltip title={reg.rejectReason || 'Chưa có lý do'}>
                      <span tabIndex={0}><StatusTag tone="error">Bị từ chối</StatusTag></span>
                    </Tooltip>
                  ) : (
                    <StatusTag status={reg.status} />
                  )}
                </span>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}

function Skeletons() {
  return (
    <Row gutter={[24, 32]} aria-busy="true" aria-label="Đang tải trang chủ">
      <Col xs={24} lg={16}><div className={styles.card}><Skeleton avatar={{ size: 112, shape: 'square' }} active paragraph={{ rows: 2 }} /></div></Col>
      <Col xs={24} lg={8}><div className={styles.card}><Skeleton active paragraph={{ rows: 3 }} /></div></Col>
      {[0, 1, 2].map((i) => (
        <Col key={i} xs={24} md={12} xl={8}><div className={styles.card}><Skeleton active paragraph={{ rows: 4 }} /></div></Col>
      ))}
      <Col xs={24} lg={16}><div className={styles.card}><Skeleton active paragraph={{ rows: 5 }} /></div></Col>
      <Col xs={24} lg={8}><div className={styles.card}><Skeleton active paragraph={{ rows: 7 }} /></div></Col>
    </Row>
  )
}

export default function StudentHomePage() {
  const { user } = useAuth()
  const { getRegistrationsOfStudent, getClass, notifications } = useStore()
  const loading = useInitialLoad()
  const firstName = user.name.trim().split(/\s+/).slice(-2).join(' ')
  const regs = getRegistrationsOfStudent(user.id)
  const confirmedClasses = regs.filter((r) => r.status === 'CONFIRMED').map((r) => getClass(r.classId)).filter(Boolean)

  if (loading) return <Skeletons />

  return (
    <Row gutter={[24, 32]}>
      <Col xs={24} lg={16} className={styles.stretch}>
        <BlockBoundary name="lời chào"><WelcomeCard firstName={firstName} classes={confirmedClasses} /></BlockBoundary>
      </Col>
      <Col xs={24} lg={8} className={styles.stretch}>
        <BlockBoundary name="thông báo"><NotificationCard notifications={notifications} /></BlockBoundary>
      </Col>
      <Col span={24}>
        <BlockBoundary name="danh sách lớp"><ClassesSection regs={regs} /></BlockBoundary>
      </Col>
      <Col xs={24} lg={16} className={styles.stretch}>
        <BlockBoundary name="đơn đăng ký"><RecentRegistrations regs={regs} /></BlockBoundary>
      </Col>
      <Col xs={24} lg={8} className={styles.stretch}>
        <div id="home-calendar" className={`${styles.card} ${styles.calendar}`}>
          <BlockBoundary name="lịch học"><MonthCalendar classes={confirmedClasses} /></BlockBoundary>
        </div>
      </Col>
    </Row>
  )
}

