import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { App, Button, Empty, Input, Modal, Radio, Select, Table, Tabs } from 'antd'
import { SearchOutlined } from '@ant-design/icons'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import StatusTag from '../../components/common/StatusTag'
import SeatBadge from '../../components/common/SeatBadge'
import { REJECT_REASONS } from '../../constants/statuses'
import { formatDate, formatDateTime } from '../../utils/formatDate'
import useDebounce from '../../hooks/useDebounce'
import adminApi from '../../api/adminApi'
import useApi from '../../hooks/useApi'
import styles from './StaffRegistrationsPage.module.scss'

const OTHER = 'Lý do khác'
const TAB_KEYS = ['PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED', 'COMPLETED', 'ALL']

function RejectModal({ reg, onClose, onSubmit }) {
  const [reason, setReason] = useState(REJECT_REASONS[0])
  const [note, setNote] = useState('')
  const [error, setError] = useState('')

  const submit = () => {
    if (reason === OTHER && !note.trim()) {
      setError('Nhập lý do từ chối để học viên biết cần sửa gì')
      return
    }
    onSubmit(reason === OTHER ? note.trim() : reason)
  }

  return (
    <Modal
      open
      title="Từ chối đơn đăng ký"
      width={480}
      onCancel={onClose}
      footer={[
        <Button key="cancel" onClick={onClose}>Hủy</Button>,
        <Button key="ok" type="primary" danger onClick={submit}>Từ chối đơn</Button>,
      ]}
    >
      <p className={styles.modalIntro}>{`Đơn ${reg.code} của ${reg.studentName ?? 'học viên'} sẽ chuyển sang Từ chối. Học viên sẽ thấy lý do bên dưới.`}</p>
      <Radio.Group value={reason} onChange={(e) => { setReason(e.target.value); setError('') }} aria-label="Lý do từ chối">
        <div className={styles.reasons}>
          {REJECT_REASONS.map((r) => <Radio key={r} value={r}>{r}</Radio>)}
        </div>
      </Radio.Group>
      {reason === OTHER && (
        <div className={styles.reasonNote}>
          <Input.TextArea
            rows={3}
            value={note}
            maxLength={300}
            autoFocus
            status={error ? 'error' : undefined}
            placeholder="Nhập lý do từ chối"
            aria-label="Lý do khác"
            aria-invalid={!!error}
            onChange={(e) => { setNote(e.target.value); setError('') }}
          />
          {error && <div role="alert" style={{ color: '#DC2626', fontSize: 13, marginTop: 4 }}>{error}</div>}
        </div>
      )}
    </Modal>
  )
}

function TransferModal({ reg, onClose, onSubmit }) {
  const [target, setTarget] = useState(null)
  const [saving, setSaving] = useState(false)
  // lớp cùng khóa, chưa khai giảng; lớp đã đủ sĩ số vẫn hiện nhưng không chọn được
  const classes = useApi(() => adminApi.classes({ courseId: reg.courseId, status: 'UPCOMING', size: 100, sort: 'startDate,asc' }), [reg.courseId])
  const options = (classes.data?.content || [])
    .filter((c) => c.id !== reg.classId)
    .map((c) => ({
      value: c.id,
      disabled: c.remainingSeats <= 0,
      label: `${c.code} · khai giảng ${formatDate(c.startDate)} · ${c.confirmedCount}/${c.maxStudents}${c.remainingSeats <= 0 ? ' (đã đủ)' : ''}`,
    }))

  const submit = async () => {
    setSaving(true)
    await onSubmit(target)
    setSaving(false)
  }

  return (
    <Modal
      open
      title="Chuyển lớp học"
      width={520}
      onCancel={onClose}
      footer={[
        <Button key="cancel" onClick={onClose}>Hủy</Button>,
        <Button key="ok" type="primary" disabled={!target} loading={saving} onClick={submit}>Chuyển lớp</Button>,
      ]}
    >
      <p className={styles.modalIntro}>{`Chuyển ${reg.studentName} (đơn ${reg.code}) từ lớp ${reg.classCode} sang một lớp khác của khóa ${reg.courseName}. Chỉ hiện các lớp chưa khai giảng.`}</p>
      <Select
        style={{ width: '100%' }}
        placeholder="Chọn lớp mới"
        aria-label="Lớp mới"
        loading={classes.loading}
        options={options}
        value={target}
        onChange={setTarget}
        notFoundContent="Không có lớp nào khác của khóa này chưa khai giảng"
      />
    </Modal>
  )
}

export default function StaffRegistrationsPage() {
  const { message } = App.useApp()
  const [params, setParams] = useSearchParams()
  const tabParam = (params.get('tab') || '').toUpperCase()
  const [tab, setTab] = useState(TAB_KEYS.includes(tabParam) ? tabParam : 'PENDING')
  const [keyword, setKeyword] = useState('')
  const [pageState, setPageState] = useState({ key: null, page: 0 })
  const [rejecting, setRejecting] = useState(null)
  const [transferring, setTransferring] = useState(null)
  const debounced = useDebounce(keyword, 300)
  const kw = debounced.trim()
  const filterKey = `${tab}|${kw}`
  const page = pageState.key === filterKey ? pageState.page : 0 // đổi bộ lọc thì về trang đầu

  const list = useApi(
    () => adminApi.registrations({ status: tab === 'ALL' ? undefined : tab, keyword: kw || undefined, page, size: 20, sort: tab === 'PENDING' ? 'registeredAt,asc' : 'registeredAt,desc' }),
    [tab, kw, page],
  )
  const countsApi = useApi(() => adminApi.registrationCounts(), [])
  const counts = countsApi.data || {}
  const data = list.data?.content || []
  const total = list.data?.page?.totalElements ?? 0

  const refresh = () => {
    list.reload()
    countsApi.reload()
    window.dispatchEvent(new Event('registrations:changed'))
  }

  const onTab = (key) => {
    setTab(key)
    if (params.has('tab')) setParams({}, { replace: true })
  }

  const onConfirm = async (r) => {
    try {
      await adminApi.confirm(r.id)
      message.success(`Đã xác nhận đơn ${r.code} của ${r.studentName}`)
    } catch (err) {
      message.error(err.message)
    }
    refresh()
  }

  const onReject = async (reason) => {
    try {
      await adminApi.reject(rejecting.id, reason)
      message.success(`Đã từ chối đơn ${rejecting.code}`)
    } catch (err) {
      message.error(err.message)
    }
    setRejecting(null)
    refresh()
  }

  const onTransfer = async (targetClassId) => {
    try {
      const updated = await adminApi.transfer(transferring.id, targetClassId)
      message.success(`Đã chuyển ${transferring.studentName} từ lớp ${transferring.classCode} sang ${updated.classCode}`)
      setTransferring(null)
      refresh()
    } catch (err) {
      message.error(err.message) // giữ hộp thoại để chọn lớp khác
    }
  }

  const columns = [
    { title: 'Mã đăng ký', key: 'code', width: 160, render: (_, r) => <CodeText>{r.code}</CodeText> },
    {
      title: 'Học viên',
      width: 160,
      key: 'student',
      render: (_, r) => (
        <>
          <span className={styles.strong}>{r.studentName}</span>
          <span className={styles.muted}>{r.studentPhone}</span>
        </>
      ),
    },
    {
      title: 'Lớp & Khóa học',
      width: 230,
      key: 'class',
      render: (_, r) => (
        <>
          <span className={styles.strong}>{r.classCode}</span>
          <span className={styles.muted}>{r.courseName}</span>
        </>
      ),
    },
    {
      title: 'Sĩ số lớp',
      width: 130,
      key: 'seats',
      render: (_, r) => <SeatBadge variant="fill" cls={{ remainingSeats: r.maxStudents - r.confirmedCount, maxStudents: r.maxStudents, confirmedCount: r.confirmedCount, open: true, status: 'UPCOMING' }} />,
    },
    { title: 'Thời gian đăng ký', key: 'created', width: 150, render: (_, r) => <span className={styles.num}>{formatDateTime(r.registeredAt)}</span> },
    {
      title: 'Trạng thái',
      width: 130,
      key: 'status',
      render: (_, r) => (
        <>
          <StatusTag status={r.status} />
          {r.status === 'REJECTED' && r.rejectReason && <span className={styles.muted}>{r.rejectReason}</span>}
        </>
      ),
    },
    {
      title: 'Thao tác',
      width: 170,
      key: 'actions',
      align: 'right',
      render: (_, r) =>
        r.status === 'PENDING' ? (
          <div className={styles.actions}>
            <Button type="primary" size="small" onClick={() => onConfirm(r)}>Xác nhận</Button>
            <Button danger size="small" onClick={() => setRejecting(r)}>Từ chối</Button>
          </div>
        ) : r.status === 'CONFIRMED' ? (
          <div className={styles.actions}>
            <Button size="small" onClick={() => setTransferring(r)}>Chuyển lớp</Button>
          </div>
        ) : (
          <span className={styles.dash}>—</span>
        ),
    },
  ]

  const items = [
    { key: 'PENDING', label: `Chờ xác nhận (${counts.pending || 0})` },
    { key: 'CONFIRMED', label: 'Đã xác nhận' },
    { key: 'REJECTED', label: 'Từ chối' },
    { key: 'CANCELLED', label: 'Đã hủy' },
    { key: 'COMPLETED', label: 'Hoàn thành' },
    { key: 'ALL', label: `Tất cả (${counts.all || 0})` },
  ]

  return (
    <div className={styles.page}>
      <PageHeader title="Duyệt Đăng ký học" description="Kiểm tra sĩ số lớp và xác nhận hoặc từ chối phiếu đăng ký khóa học của học viên" />

      <Tabs className={styles.tabs} activeKey={tab} onChange={onTab} items={items} />

      <div className={styles.toolbar}>
        <Input
          className={styles.search}
          allowClear
          prefix={<SearchOutlined />}
          placeholder="Tìm theo mã đăng ký, tên học viên hoặc mã lớp..."
          aria-label="Tìm phiếu đăng ký"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
        />
        <span className={styles.count} aria-live="polite">{`${total} phiếu`}</span>
      </div>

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
                <Empty
                  image={null}
                  description={
                    keyword
                      ? 'Không có phiếu nào khớp từ khóa. Kiểm tra lại mã đăng ký, tên học viên hoặc mã lớp.'
                      : tab === 'PENDING'
                        ? 'Không còn phiếu nào chờ xác nhận. Xem các phiếu đã xử lý ở tab Tất cả.'
                        : 'Chưa có phiếu nào ở trạng thái này.'
                  }
                />
                <div className={styles.emptyActions}>
                  {keyword ? <Button onClick={() => setKeyword('')}>Xóa từ khóa</Button> : tab !== 'ALL' && <Button onClick={() => onTab('ALL')}>Xem tất cả phiếu</Button>}
                </div>
              </div>
            ),
          }}
        />
      </div>

      {transferring && <TransferModal key={transferring.id} reg={transferring} onClose={() => setTransferring(null)} onSubmit={onTransfer} />}
      {rejecting && <RejectModal key={rejecting.id} reg={rejecting} onClose={() => setRejecting(null)} onSubmit={onReject} />}
    </div>
  )
}
