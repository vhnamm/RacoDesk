import { App, Button, Empty, Popconfirm, Table, Tabs } from 'antd'
import { Link } from 'react-router-dom'
import studentApi from '../../api/studentApi'
import CodeText from '../../components/common/CodeText'
import PageHeader from '../../components/common/PageHeader'
import StatusTag from '../../components/common/StatusTag'
import useApi from '../../hooks/useApi'
import { formatDate } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import styles from './EnrolledClassesPage.module.scss'

export default function EnrolledClassesPage() {
  const { message } = App.useApp()
  const current = useApi(() => studentApi.registrations({ tab: 'CURRENT', page: 0, size: 100 }), [])
  const history = useApi(() => studentApi.registrations({ tab: 'HISTORY', page: 0, size: 100 }), [])

  const handleCancel = async (reg) => {
    try {
      await studentApi.cancel(reg.id)
      message.success(`Đã hủy đăng ký lớp ${reg.classCode}`)
      current.reload()
      history.reload()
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
          <div className={styles.strong}>{`${r.classCode} · ${r.courseName}`}</div>
          <div className={styles.sub}>{`${r.languageName} · ${r.levelName}`}</div>
        </div>
      ),
    },
    {
      title: 'Lịch học & Phòng',
      width: 190,
      render: (_, r) => (
        <span className={styles.tabular}>
          {formatSchedule(r.schedules, { full: true })}
          <br />
          {r.roomName}
        </span>
      ),
    },
    { title: 'Khai giảng', width: 120, render: (_, r) => <span className={styles.tabular}>{formatDate(r.startDate)}</span> },
    { title: 'Ngày đăng ký', dataIndex: 'registeredAt', width: 130, render: (v) => <span className={`${styles.tabular} ${styles.muted}`}>{formatDate(v)}</span> },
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
        if (r.status !== 'PENDING' && r.status !== 'CONFIRMED') return null
        if (r.canCancel) {
          return (
            <Popconfirm
              title={`Hủy đăng ký lớp ${r.classCode}?`}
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

  const table = (state, emptyText) => (
    <div className={styles.tableWrap}>
      <Table size="middle" rowKey="id" columns={columns} dataSource={state.data?.content || []} loading={state.loading && !state.data} pagination={false} scroll={{ x: 760 }} tableLayout="auto" locale={{ emptyText: empty(emptyText) }} />
    </div>
  )

  return (
    <>
      <PageHeader title="Lớp đã đăng ký & Lịch sử" description="Theo dõi trạng thái phiếu đăng ký lớp học hiện tại và lịch sử các khóa đã hoàn tất" />
      <Tabs
        items={[
          { key: 'current', label: `Đăng ký hiện tại (${current.data?.page.totalElements ?? 0})`, children: table(current, 'Bạn chưa có đăng ký nào đang hiệu lực') },
          { key: 'history', label: `Lịch sử tham gia & Đơn cũ (${history.data?.page.totalElements ?? 0})`, children: table(history, 'Bạn chưa có đơn cũ nào') },
        ]}
      />
    </>
  )
}
