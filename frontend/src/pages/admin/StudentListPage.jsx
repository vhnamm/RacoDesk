import { useMemo, useState } from 'react'
import { Avatar, Button, Drawer, Empty, Input, Table } from 'antd'
import { SearchOutlined } from '@ant-design/icons'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import StatusTag from '../../components/common/StatusTag'
import { formatDate } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import { getInitials } from '../../utils/getInitials'
import useDebounce from '../../hooks/useDebounce'
import { useStore } from '../../context/StoreContext'
import styles from './StudentListPage.module.scss'

const normalize = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').toLowerCase()

export default function StudentListPage() {
  const { students, registrations, getClass, getCourse } = useStore()
  const [keyword, setKeyword] = useState('')
  const [selected, setSelected] = useState(null)
  const debounced = useDebounce(keyword, 300)

  const countByStudent = useMemo(() => {
    const m = {}
    registrations.forEach((r) => {
      m[r.studentId] = (m[r.studentId] || 0) + 1
    })
    return m
  }, [registrations])

  const data = useMemo(() => {
    const k = normalize(debounced.trim())
    return students.filter((s) => !k || normalize(s.name).includes(k) || normalize(s.email).includes(k) || s.phone.includes(k.replace(/\s/g, '')))
  }, [students, debounced])

  const studentRegs = useMemo(
    () =>
      selected
        ? registrations
            .filter((r) => r.studentId === selected.id)
            .map((r) => ({ ...r, cls: getClass(r.classId) }))
            .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
        : [],
    [selected, registrations, getClass],
  )

  const columns = [
    { title: 'Mã HV', key: 'code', width: 120, render: (_, s) => <CodeText>{s.code}</CodeText> },
    { title: 'Họ và tên', dataIndex: 'name', key: 'name', width: 200, render: (v) => <span className={styles.strong}>{v}</span> },
    { title: 'Email', dataIndex: 'email', key: 'email', width: 260 },
    { title: 'Số điện thoại', dataIndex: 'phone', key: 'phone', width: 150, render: (v) => <span className={styles.num}>{v}</span> },
    { title: 'Số lớp đã đăng ký', key: 'count', width: 160, align: 'right', render: (_, s) => <span className={styles.num}>{countByStudent[s.id] || 0}</span> },
    {
      title: 'Thao tác',
      key: 'actions',
      align: 'right',
      render: (_, s) => <Button type="link" size="small" onClick={() => setSelected(s)}>Xem chi tiết</Button>,
    },
  ]

  const regColumns = [
    {
      title: 'Lớp & Khóa học',
      key: 'class',
      render: (_, r) => (
        <>
          <CodeText>{r.cls?.code}</CodeText>
          <span className={styles.muted}>{getCourse(r.cls?.courseId)?.name}</span>
        </>
      ),
    },
    {
      title: 'Lịch học',
      key: 'schedule',
      render: (_, r) => <span className={styles.num}>{r.cls ? formatSchedule(r.cls.schedule) : ''}</span>,
    },
    { title: 'Ngày đăng ký', key: 'created', width: 120, render: (_, r) => <span className={styles.num}>{formatDate(r.createdAt)}</span> },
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
          pagination={data.length > 10 ? { pageSize: 10, showSizeChanger: false } : false}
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

      <Drawer open={!!selected} onClose={() => setSelected(null)} size={560} title="Chi tiết học viên" destroyOnHidden>
        {selected && (
          <>
            <div className={styles.profile}>
              <Avatar size={56} className={styles.avatar}>{getInitials(selected.name)}</Avatar>
              <div>
                <h3 className={styles.name}>{selected.name}</h3>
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
                scroll={{ x: 650 }}
                locale={{ emptyText: <div className={styles.empty}>Học viên này chưa đăng ký lớp nào. Phiếu đăng ký mới sẽ hiển thị tại đây.</div> }}
              />
            </div>
          </>
        )}
      </Drawer>
    </div>
  )
}
