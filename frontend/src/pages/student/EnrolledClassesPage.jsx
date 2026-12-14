import { App, Button, Empty, Popconfirm, Table, Tabs } from 'antd'
import { Link } from 'react-router-dom'
import CodeText from '../../components/common/CodeText'
import PageHeader from '../../components/common/PageHeader'
import StatusTag from '../../components/common/StatusTag'
import { LANGUAGES } from '../../constants/languages'
import { ACTIVE_STATUSES } from '../../constants/statuses'
import { useAuth } from '../../context/AuthContext'
import { useStore } from '../../context/StoreContext'
import { formatCurrency } from '../../utils/formatCurrency'
import { formatDate } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import styles from './EnrolledClassesPage.module.scss'

export default function EnrolledClassesPage() {
  const { user } = useAuth()
  const { getRegistrationsOfStudent, getClass, getCourse, canCancelRegistration, cancelRegistration } = useStore()
  const { message } = App.useApp()

  const rows = getRegistrationsOfStudent(user.id)
    .map((reg) => {
      const cls = getClass(reg.classId)
      return { ...reg, cls, course: cls ? getCourse(cls.courseId) : null }
    })
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
  const current = rows.filter((r) => ACTIVE_STATUSES.includes(r.status))
  const history = rows.filter((r) => !ACTIVE_STATUSES.includes(r.status))

  const handleCancel = (reg) => {
    try {
      cancelRegistration(reg.id)
      message.success(`Đã hủy đăng ký lớp ${reg.cls.code}`)
    } catch (err) {
      message.error(err.message)
    }
  }

  const columns = [
    { title: 'Mã đăng ký', dataIndex: 'code', width: 160, render: (v) => <CodeText>{v}</CodeText> },
    {
      title: 'Lớp & Khóa học',
      width: 240,
      render: (_, r) => (
        <div>
          <div className={styles.strong}>{`${r.cls?.code} · ${r.course?.name}`}</div>
          <div className={styles.sub}>{`${LANGUAGES[r.course?.language]?.name} · Học phí ${formatCurrency(r.course?.fee)}`}</div>
        </div>
      ),
    },
    {
      title: 'Lịch học & Phòng',
      width: 190,
      render: (_, r) => (
        <span className={styles.tabular}>
          {formatSchedule(r.cls.schedule, { full: true })}
          <br />
          {r.cls.room}
        </span>
      ),
    },
    { title: 'Khai giảng', width: 120, render: (_, r) => <span className={styles.tabular}>{formatDate(r.cls.startDate)}</span> },
    { title: 'Ngày đăng ký', dataIndex: 'createdAt', width: 130, render: (v) => <span className={`${styles.tabular} ${styles.muted}`}>{formatDate(v)}</span> },
    {
      title: 'Trạng thái',
      width: 120,
      render: (_, r) => (
        <div>
          <StatusTag status={r.status} />
          {r.status === 'REJECTED' && r.rejectReason && <div className={styles.reason}>{r.rejectReason}</div>}
        </div>
      ),
    },
    {
      title: 'Thao tác',
      width: 160,
      align: 'right',
      render: (_, r) => {
        if (!ACTIVE_STATUSES.includes(r.status)) return null
        if (canCancelRegistration(r)) {
          return (
            <Popconfirm
              title={`Hủy đăng ký lớp ${r.cls.code}?`}
              okText="Hủy đăng ký"
              cancelText="Giữ lại"
              okButtonProps={{ danger: true }}
              onConfirm={() => handleCancel(r)}
            >
              <Button danger>Hủy đăng ký</Button>
            </Popconfirm>
          )
        }
        return (
          <div className={styles.locked}>
            <Button disabled>Hủy đăng ký</Button>
            <span>Không thể hủy sau khai giảng</span>
          </div>
        )
      },
    },
  ]

  const empty = (text) => (
    <Empty image={null} description={text}>
      <Link to="/student/courses"><Button type="primary">Khám phá khóa học</Button></Link>
    </Empty>
  )

  const table = (data, emptyText) => (
    <div className={styles.tableWrap}>
      <Table size="middle" rowKey="id" columns={columns} dataSource={data} pagination={false} scroll={{ x: 760 }} tableLayout="auto" locale={{ emptyText: empty(emptyText) }} />
    </div>
  )

  return (
    <>
      <PageHeader title="Lớp đã đăng ký & Lịch sử" description="Theo dõi trạng thái phiếu đăng ký lớp học hiện tại và lịch sử các khóa đã hoàn tất" />
      <Tabs
        items={[
          { key: 'current', label: `Đăng ký hiện tại (${current.length})`, children: table(current, 'Bạn chưa có đăng ký nào đang hiệu lực') },
          { key: 'history', label: `Lịch sử tham gia & Đơn cũ (${history.length})`, children: table(history, 'Bạn chưa có đơn cũ nào') },
        ]}
      />
    </>
  )
}
