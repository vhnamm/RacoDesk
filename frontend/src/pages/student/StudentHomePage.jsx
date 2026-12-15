import { LeftOutlined, PlusOutlined, RightOutlined } from '@ant-design/icons'
import { Alert, App, Avatar, Button, Col, Progress, Row, Segmented, Skeleton, Tooltip } from 'antd'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import CodeText from '../../components/common/CodeText'
import LanguageBadge from '../../components/common/LanguageBadge'
import Mascot from '../../components/common/Mascot'
import MonthCalendar from '../../components/common/MonthCalendar'
import SectionHeader from '../../components/common/SectionHeader'
import StatusTag from '../../components/common/StatusTag'
import catalogApi from '../../api/catalogApi'
import studentApi from '../../api/studentApi'
import useApi from '../../hooks/useApi'
import { formatDate, formatRelativeDay } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import { getInitials } from '../../utils/getInitials'
import styles from './StudentHomePage.module.scss'

const shortName = (name) => name.split(' - ')[0]
const roomNumber = (room) => room.replace(/^Phòng /, '')
const hhmm = (t) => t?.slice(0, 5)

/** Hiển thị skeleton / lỗi / nội dung cho một khối dữ liệu. */
function Block({ state, name, skeleton = 3, children }) {
  if (state.error) {
    return (
      <div className={styles.blockError}>
        <Alert
          type="error"
          showIcon
          title={`Không tải được ${name}`}
          description={state.error.message}
          action={<Button size="small" onClick={state.reload}>Thử lại</Button>}
        />
      </div>
    )
  }
  if (!state.data) return <div className={styles.card}><Skeleton active paragraph={{ rows: skeleton }} /></div>
  return children(state.data)
}

function WelcomeCard({ summary }) {
  const firstName = summary.fullName.trim().split(/\s+/).slice(-2).join(' ')
  const nextSession = summary.nextSession
  const weekCount = summary.sessionsThisWeek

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
            <strong className={styles.nextTime}>{`${formatRelativeDay(nextSession.date)}, ${hhmm(nextSession.startTime)} – ${hhmm(nextSession.endTime)}`}</strong>
            <span className={styles.nextClass}>{`${nextSession.classCode} · ${nextSession.roomName}`}</span>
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

function NotificationCard({ items }) {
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

function ClassCard({ cls, completed }) {
  const { message } = App.useApp()
  const done = cls.completedSessions
  const total = cls.totalSessions
  return (
    <article className={`${styles.card} ${styles.classCard}`}>
      <div className={styles.classTop}>
        <LanguageBadge language={cls.languageName} level={cls.levelName} />
        <CodeText>{cls.classCode}</CodeText>
      </div>
      <h3 className={styles.className}>{shortName(cls.courseName)}</h3>
      <dl className={styles.facts}>
        <div>
          <dt>Lịch học</dt>
          <dd>{formatSchedule(cls.schedules)}</dd>
        </div>
        <div>
          <dt>Phòng</dt>
          <dd>{roomNumber(cls.roomName)}</dd>
        </div>
      </dl>
      <div className={styles.progress}>
        <div className={styles.progressRow}>
          <span className={styles.label}>Đã học</span>
          <span className={styles.progressValue}>{`${done}/${total} buổi`}</span>
        </div>
        <Progress percent={total ? Math.round((done / total) * 100) : 0} showInfo={false} strokeColor={completed ? '#15803D' : '#2573AC'} size={['100%', 6]} aria-label={`Đã học ${done} trên ${total} buổi`} />
      </div>
      <div className={styles.classFoot}>
        {completed ? (
          <StatusTag status="COMPLETED" />
        ) : (
          <span className={styles.teacher}>
            <Avatar size={24} className={styles.avatar}>{getInitials(cls.teacherName)}</Avatar>
            <span>{cls.teacherName}</span>
          </span>
        )}
        {completed ? (
          <Button type="link" className={styles.linkBtn} onClick={() => message.info('Chứng nhận chưa sẵn sàng để tải. Trung tâm sẽ gửi qua email của bạn.')}>Xem chứng nhận</Button>
        ) : (
          <Link to="/student/courses">Chi tiết lớp</Link>
        )}
      </div>
    </article>
  )
}

function ClassesSection() {
  const [tab, setTab] = useState('ONGOING')
  const state = useApi(() => studentApi.homeClasses(tab), [tab])
  const completed = tab === 'COMPLETED'
  const shown = state.data || []

  return (
    <section aria-labelledby="home-classes">
      <SectionHeader
        title={<span id="home-classes">Lớp đang học</span>}
        count={completed ? undefined : state.data?.length}
        extra={
          <>
            <Segmented value={tab} onChange={setTab} options={[{ value: 'ONGOING', label: 'Đang học' }, { value: 'COMPLETED', label: 'Đã hoàn thành' }]} />
            <Link to="/student/my-registrations">Xem tất cả</Link>
          </>
        }
      />
      <Block state={state} name="danh sách lớp">
        {() => (
          <Row gutter={[24, 24]}>
            {shown.map((cls) => (
              <Col key={cls.registrationId} xs={24} md={12} xl={8}>
                <ClassCard cls={cls} completed={completed} />
              </Col>
            ))}
            {!completed && (
              <Col xs={24} md={12} xl={8}>
                <Link to="/student/courses" className={styles.addCard}>
                  <span className={styles.plus}><PlusOutlined /></span>
                  <strong>Đăng ký thêm khóa học</strong>
                  <span className={styles.muted}>Xem các lớp đang mở</span>
                </Link>
              </Col>
            )}
            {completed && shown.length === 0 && (
              <Col span={24}>
                <p className={styles.muted}>Bạn chưa hoàn thành khóa học nào.</p>
              </Col>
            )}
          </Row>
        )}
      </Block>
    </section>
  )
}

function RecentRegistrations({ rows }) {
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
          {rows.map((reg) => (
            <li key={reg.id} className={styles.row}>
              <div className={styles.rowMain}>
                <span className={styles.rowTitle}>{`${reg.classCode} · ${shortName(reg.courseName)}`}</span>
                <CodeText>{reg.code}</CodeText>
              </div>
              <span className={styles.rowDate} title="Khai giảng">{formatDate(reg.startDate)}</span>
              <span className={`${styles.rowDate} ${styles.muted}`} title="Ngày đăng ký">{formatDate(reg.registeredAt)}</span>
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
          ))}
        </ul>
      )}
    </div>
  )
}

export default function StudentHomePage() {
  const summary = useApi(() => studentApi.homeSummary(), [])
  const notifications = useApi(() => catalogApi.notifications({ page: 0, size: 10 }), [])
  const recent = useApi(() => studentApi.recent(4), [])

  return (
    <Row gutter={[24, 32]}>
      <Col xs={24} lg={16} className={styles.stretch}>
        <Block state={summary} name="lời chào">{(d) => <WelcomeCard summary={d} />}</Block>
      </Col>
      <Col xs={24} lg={8} className={styles.stretch}>
        <Block state={notifications} name="thông báo">{(d) => <NotificationCard items={d.content} />}</Block>
      </Col>
      <Col span={24}>
        <ClassesSection />
      </Col>
      <Col xs={24} lg={16} className={styles.stretch}>
        <Block state={recent} name="đơn đăng ký" skeleton={5}>{(d) => <RecentRegistrations rows={d} />}</Block>
      </Col>
      <Col xs={24} lg={8} className={styles.stretch}>
        <div id="home-calendar" className={`${styles.card} ${styles.calendar}`}>
          <MonthCalendar />
        </div>
      </Col>
    </Row>
  )
}
