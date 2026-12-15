import { useState } from 'react'
import { Avatar, Button, Drawer, Empty, Input, Skeleton, Table } from 'antd'
import { SearchOutlined } from '@ant-design/icons'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import StatusTag from '../../components/common/StatusTag'
import { formatDate } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import { getInitials } from '../../utils/getInitials'
import useDebounce from '../../hooks/useDebounce'
import adminApi from '../../api/adminApi'
import useApi from '../../hooks/useApi'
import styles from './StudentListPage.module.scss'

export default function StudentListPage() {
  const [keyword, setKeyword] = useState('')
  const [pageState, setPageState] = useState({ key: null, page: 0 })
  const [selectedId, setSelectedId] = useState(null)
  const debounced = useDebounce(keyword, 300)
  const kw = debounced.trim()
  const filterKey = kw
  const page = pageState.key === filterKey ? pageState.page : 0 // đổi bộ lọc thì về trang đầu

  const list = useApi(() => adminApi.students({ keyword: kw || undefined, page, size: 20 }), [kw, page])
  const data = list.data?.content || []
  const total = list.data?.page?.totalElements ?? 0

  const detail = useApi(() => (selectedId ? adminApi.studentDetail(selectedId) : Promise.resolve(null)), [selectedId])
  const selected = detail.data?.profile
  const studentRegs = detail.data?.registrations || []

  const columns = [
    { title: 'Mã HV', key: 'code', width: 120, render: (_, s) => <CodeText>{s.code}</CodeText> },
    { title: 'Họ và tên', dataIndex: 'fullName', key: 'name', width: 200, render: (v) => <span className={styles.strong}>{v}</span> },
    { title: 'Email', dataIndex: 'email', key: 'email', width: 260 },
    { title: 'Số điện thoại', dataIndex: 'phone', key: 'phone', width: 150, render: (v) => <span className={styles.num}>{v}</span> },
    { title: 'Số lớp đã đăng ký', key: 'count', width: 160, align: 'right', render: (_, s) => <span className={styles.num}>{s.totalRegistrations}</span> },
    {
      title: 'Thao tác',
      key: 'actions',
      align: 'right',
      render: (_, s) => <Button type="link" size="small" onClick={() => setSelectedId(s.id)}>Xem chi tiết</Button>,
    },
  ]

  const regColumns = [
    {
      title: 'Lớp & Khóa học',
      key: 'class',
      render: (_, r) => (
        <>
          <CodeText>{r.classCode}</CodeText>
          <span className={styles.muted}>{r.courseName}</span>
        </>
      ),
    },
    {
      title: 'Lịch học',
      key: 'schedule',
      render: (_, r) => <span className={styles.num}>{formatSchedule(r.schedules)}</span>,
    },
    { title: 'Ngày đăng ký', key: 'created', width: 120, render: (_, r) => <span className={styles.num}>{formatDate(r.registeredAt)}</span> },
    { title: 'Trạng thái', key: 'status', width: 130, render: (_, r) => <StatusTag status={r.status} /> },
  ]

  return (
    <div className={styles.page}>
      <PageHeader title="Danh sách Học viên" description="Tra cứu học viên theo họ tên, email hoặc số điện thoại và xem các lớp đã đăng ký" />

      <section className={styles.toolbar} aria-label="Tìm kiếm học viên">
        <label className={styles.label} htmlFor="student-search">Tìm kiếm học viên</label>
        <Input
          id="student-search"
          className={styles.search}
          allowClear
          prefix={<SearchOutlined />}
          placeholder="Nhập họ tên, email hoặc số điện thoại"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
        />
      </section>

      <div className={styles.tableCard}>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={list.loading}
          pagination={{ current: page + 1, pageSize: 20, total, showSizeChanger: false, hideOnSinglePage: true, onChange: (p) => setPageState({ key: filterKey, page: p - 1 }) }}
          scroll={{ x: 760 }} tableLayout="auto"
          locale={{
            emptyText: (
              <div className={styles.empty}>
                <Empty image={null} description="Không tìm thấy học viên nào khớp từ khóa. Kiểm tra lại họ tên, email hoặc số điện thoại." />
                <div className={styles.emptyActions}>
                  <Button onClick={() => setKeyword('')}>Xóa từ khóa</Button>
                </div>
              </div>
            ),
          }}
        />
      </div>

      <Drawer open={!!selectedId} onClose={() => setSelectedId(null)} size={560} title="Chi tiết học viên" destroyOnHidden>
        {selected ? (
          <>
            <div className={styles.profile}>
              <Avatar size={56} className={styles.avatar}>{getInitials(selected.fullName)}</Avatar>
              <div>
                <h3 className={styles.name}>{selected.fullName}</h3>
                <p className={styles.contact}><CodeText>{selected.code}</CodeText></p>
                <p className={styles.contact}>{`${selected.email} • ${selected.phone}`}</p>
              </div>
            </div>
            <h3 className={styles.sectionTitle}>{`Lớp đã đăng ký (${studentRegs.length})`}</h3>
            <div className={styles.drawerTable}>
              <Table
                rowKey="id"
                size="small"
                columns={regColumns}
                dataSource={studentRegs}
                pagination={false}
                loading={detail.loading}
                scroll={{ x: 650 }}
                locale={{ emptyText: <div className={styles.empty}>Học viên này chưa đăng ký lớp nào. Phiếu đăng ký mới sẽ hiển thị tại đây.</div> }}
              />
            </div>
          </>
        ) : (
          <Skeleton active />
        )}
      </Drawer>
    </div>
  )
}
