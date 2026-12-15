import { ArrowLeftOutlined } from '@ant-design/icons'
import { Alert, Button, Col, Empty, Row, Spin, Table, Tooltip } from 'antd'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import CodeText from '../../components/common/CodeText'
import LanguageBadge from '../../components/common/LanguageBadge'
import Mascot from '../../components/common/Mascot'
import SeatBadge from '../../components/common/SeatBadge'
import catalogApi from '../../api/catalogApi'
import { FORMAT_LABEL } from '../../constants/languages'
import useApi from '../../hooks/useApi'
import { formatCurrency } from '../../utils/formatCurrency'
import { formatDate } from '../../utils/formatDate'
import { formatDaysRange, formatTimeRoom } from '../../utils/scheduleHelper'
import styles from './CourseDetailPage.module.scss'
import useRegisterClass from './useRegisterClass'

const FORMAT_TEXT = { OFFLINE: 'Trực tiếp tại cơ sở', ONLINE: 'Online qua Zoom', HYBRID: 'Kết hợp trực tiếp và online' }

export default function CourseDetailPage() {
  const { courseId } = useParams()
  const [banner, setBanner] = useState(null)
  const { data: course, error } = useApi(() => catalogApi.course(courseId), [courseId])
  const { data: classesData, reload } = useApi(() => catalogApi.classesOfCourse(courseId), [courseId])
  const classes = classesData ?? []
  const { getAction, openRegister, registerModal, blocked, clearBlocked } = useRegisterClass({
    course,
    onRegistered: (reg) => {
      setBanner(reg.code)
      reload()
    },
  })

  if (!course && !error) return <Spin />

  if (error) {
    return (
      <div className={styles.notFound}>
        <Empty image={null} description="Không tìm thấy khóa học này. Khóa học có thể đã bị gỡ hoặc đường dẫn chưa đúng.">
          <Link to="/student/courses"><Button type="primary">Quay lại danh mục khóa học</Button></Link>
        </Empty>
      </div>
    )
  }

  const columns = [
    { title: 'Mã lớp', dataIndex: 'code', width: 140, render: (v) => <CodeText>{v}</CodeText> },
    {
      title: 'Lịch học',
      width: 190,
      render: (_, c) => (
        <div>
          <div className={styles.strong}>{formatDaysRange(c.schedules)}</div>
          <div className={styles.sub}>{formatTimeRoom(c.schedules, c.roomName)}</div>
        </div>
      ),
    },
    { title: 'Khai giảng', dataIndex: 'startDate', width: 120, render: (v) => <span className={styles.strong}>{formatDate(v)}</span> },
    { title: 'Giảng viên phụ trách', dataIndex: 'teacherName', width: 240, render: (v) => <span className={styles.strong}>{v}</span> },
    { title: 'Số chỗ còn lại', width: 170, render: (_, c) => <SeatBadge cls={c} /> },
    {
      title: 'Thao tác',
      width: 150,
      align: 'right',
      render: (_, c) => {
        const action = getAction(c)
        const label = { open: 'Đăng ký lớp này', full: 'Đã đủ sĩ số', registered: 'Đã đăng ký' }[action.kind]
        const button = (
          <Button type="primary" disabled={action.disabled} onClick={() => openRegister(c)}>
            {label}
          </Button>
        )
        return action.kind === 'full' ? <Tooltip title="Lớp đã hết chỗ"><span>{button}</span></Tooltip> : button
      },
    },
  ]

  return (
    <>
      <Link to="/student/courses" className={styles.back}>
        <ArrowLeftOutlined /> Quay lại danh mục khóa học
      </Link>

      <section className={styles.overview}>
        <Row gutter={[24, 24]} align="middle">
          <Col xs={24} md={8} lg={6} xl={4}>
            <div className={styles.stage}>
              <div className={styles.layerBack} aria-hidden="true" />
              <div className={styles.layerFront} aria-hidden="true" />
              <span className={styles.floor} aria-hidden="true" />
              <Mascot language={course.languageName} size={160} className={styles.mascot} />
              <span className={styles.code}><CodeText>{course.code}</CodeText></span>
            </div>
          </Col>
          <Col xs={24} md={16} lg={18} xl={13}>
            <div className={styles.badges}>
              <LanguageBadge language={course.languageName} level={course.levelName} />
              <span className={`${styles.openBadge} ${!course.openClassCount ? styles.openBad : ''}`}>
                {!course.openClassCount ? 'Tạm hết lớp' : `Đang mở ${course.openClassCount} lớp`}
              </span>
            </div>
            <h1 className={styles.title}>{course.name}</h1>
            <p className={styles.desc}>{course.description}</p>
          </Col>
          <Col xs={24} xl={7}>
            <div className={styles.facts}>
              <span className={styles.factLabel}>Học phí trọn khóa</span>
              <strong className={styles.price}>{formatCurrency(course.fee)}</strong>
              <dl className={styles.list}>
                <dt>Thời lượng</dt>
                <dd>{`${course.totalSessions} buổi (${course.durationMonths} tháng)`}</dd>
                <dt>Sĩ số tối đa</dt>
                <dd>{`${course.defaultMaxStudents} học viên/lớp`}</dd>
                <dt>Hình thức</dt>
                <dd>{FORMAT_TEXT[course.format] || FORMAT_LABEL[course.format]}</dd>
              </dl>
            </div>
          </Col>
        </Row>
      </section>

      {blocked && (
        <Alert
          className={`${styles.banner} ${styles.blocked}`}
          type="error"
          showIcon
          closable
          onClose={clearBlocked}
          title="Không thể đăng ký lớp này"
          description={blocked}
        />
      )}

      {banner && (
        <Alert
          className={styles.banner}
          type="success"
          showIcon
          closable
          onClose={() => setBanner(null)}
          title={`Đã gửi đăng ký. Mã đăng ký: ${banner}`}
          description="Trung tâm sẽ xác nhận đơn của bạn trong thời gian sớm nhất. Theo dõi trạng thái tại Lớp đã đăng ký & Lịch sử."
        />
      )}

      <h2 className={styles.sectionTitle}>Danh sách lớp đang mở tuyển sinh</h2>
      <p className={styles.sectionDesc}>Chọn lịch học, ngày khai giảng và giảng viên phù hợp với thời gian biểu của bạn</p>
      <div className={styles.tableWrap}>
        <Table
          size="middle"
          rowKey="id"
          columns={columns}
          dataSource={classes}
          pagination={false}
          scroll={{ x: 760 }} tableLayout="auto"
          locale={{ emptyText: 'Hiện chưa có lớp mở tuyển sinh. Hãy quay lại sau hoặc xem các khóa học khác.' }}
        />
      </div>
      {registerModal}
    </>
  )
}
