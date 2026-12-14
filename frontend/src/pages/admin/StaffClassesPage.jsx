import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { App, Alert, Button, Checkbox, Col, DatePicker, Drawer, Empty, Form, Input, InputNumber, Modal, Popconfirm, Row, Select, Table } from 'antd'
import { PlusOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import StatusTag from '../../components/common/StatusTag'
import { ROOM_OPTIONS } from '../../constants/rooms'
import { TIME_SLOTS, WEEK_DAYS } from '../../constants/schedule'
import { teachers } from '../../mocks/mockData'
import { formatDate, formatDateTime } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import useScheduleConflict from '../../hooks/useScheduleConflict'
import { useStore } from '../../context/StoreContext'
import styles from './StaffClassesPage.module.scss'

const TEACHER_OPTIONS = teachers.map((t) => ({ value: t.name, label: t.name }))
const STATUS_OPTIONS = [
  { value: 'ALL', label: 'Tất cả trạng thái' },
  { value: 'OPEN', label: 'Đang mở tuyển sinh' },
  { value: 'CLOSED', label: 'Tạm ngừng tuyển sinh' },
  { value: 'ENDED', label: 'Đã kết thúc' },
]
const statusOf = (c) => (c.ended ? 'ENDED' : c.isOpen ? 'OPEN' : 'CLOSED')
const shortSchedule = (c) => `${[...c.schedule.days].sort((a, b) => WEEK_DAYS.indexOf(a) - WEEK_DAYS.indexOf(b)).join('-')}, ${c.schedule.start}-${c.schedule.end}`
const required = (msg, trigger) => [{ required: true, message: msg, ...(trigger ? { validateTrigger: trigger } : {}) }]

function ClassFormModal({ editing, onClose }) {
  const { message } = App.useApp()
  const { courses, classes, getCourse, addClass, updateClass } = useStore()
  const [form] = Form.useForm()
  const [saving, setSaving] = useState(false)
  const alertRef = useRef(null)
  const teacherRef = useRef(null)
  const roomRef = useRef(null)
  const isEdit = !!editing?.id

  const teacher = Form.useWatch('teacher', form)
  const room = Form.useWatch('room', form)
  const days = Form.useWatch('days', form)
  const slot = Form.useWatch('slot', form)
  const conflict = useScheduleConflict({ id: editing?.id, teacher, room, days, slot })
  const teacherClash = conflict.teacher[0]
  const roomClash = conflict.room[0]
  const hasConflict = !!(teacherClash || roomClash)

  // The modal content mounts fresh per open (parent keys it per class), so seed values once.
  useEffect(() => {
    if (editing?.id) {
      form.setFieldsValue({
        code: editing.code,
        courseId: editing.courseId,
        teacher: editing.teacher,
        room: editing.room,
        startDate: dayjs(editing.startDate),
        maxStudents: editing.maxStudents,
        days: editing.schedule.days,
        slot: `${editing.schedule.start}-${editing.schedule.end}`,
      })
    }
  }, [editing, form])

  const onFinish = (values) => {
    if (hasConflict) {
      alertRef.current?.scrollIntoView({ behavior: 'smooth', block: 'center' })
      ;(teacherClash ? teacherRef : roomRef).current?.focus()
      return
    }
    const [start, end] = values.slot.split('-')
    const payload = {
      code: values.code.trim(),
      courseId: values.courseId,
      teacher: values.teacher,
      room: values.room,
      startDate: values.startDate.format('YYYY-MM-DD'),
      maxStudents: values.maxStudents,
      schedule: { days: WEEK_DAYS.filter((d) => values.days.includes(d)), start, end },
    }
    setSaving(true)
    try {
      if (isEdit) updateClass(editing.id, payload)
      else addClass(payload)
      message.success(isEdit ? `Đã cập nhật lớp ${payload.code}` : `Đã tạo lớp ${payload.code}`)
      onClose()
    } catch (err) {
      message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal
      title={isEdit ? 'Sửa lớp học' : 'Tạo lớp học mới'}
      open
      onCancel={onClose}
      width={640}
      centered
      footer={[
        <Button key="cancel" onClick={onClose}>Hủy</Button>,
        <Button key="save" type="primary" loading={saving} onClick={() => form.submit()}>Lưu lớp học</Button>,
      ]}
    >
      <Form
        form={form}
        layout="vertical"
        validateTrigger="onBlur"
        scrollToFirstError={{ behavior: 'smooth', block: 'center' }}
        requiredMark={false}
        onFinish={onFinish}
        initialValues={{ days: [], maxStudents: 25 }}
      >
        <Row gutter={16}>
          <Col xs={24} sm={12}>
            <Form.Item
              name="code"
              label="Mã lớp"
              rules={[
                ...required('Nhập mã lớp, ví dụ IELTS-K14-04'),
                {
                  validator: (_, v) =>
                    v && classes.some((c) => c.id !== editing?.id && c.code.toLowerCase() === v.trim().toLowerCase())
                      ? Promise.reject(new Error('Mã lớp đã tồn tại. Nhập mã khác'))
                      : Promise.resolve(),
                },
              ]}
            >
              <Input placeholder="IELTS-K14-04" autoComplete="off" />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="courseId" label="Khóa học" rules={required('Chọn khóa học của lớp', 'onChange')}>
              <Select
                placeholder="Chọn khóa học"
                options={courses.map((c) => ({ value: c.id, label: c.name }))}
                showSearch={{ optionFilterProp: 'label' }}
                onChange={(id) => {
                  if (!isEdit && !form.isFieldTouched('maxStudents')) form.setFieldValue('maxStudents', getCourse(id)?.maxStudents)
                }}
              />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="teacher" label="Giảng viên" rules={required('Chọn giảng viên phụ trách', 'onChange')}>
              <Select ref={teacherRef} placeholder="Chọn giảng viên" options={TEACHER_OPTIONS} status={teacherClash ? 'error' : undefined} />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="room" label="Phòng học" rules={required('Chọn phòng học', 'onChange')}>
              <Select ref={roomRef} placeholder="Chọn phòng học" options={ROOM_OPTIONS} status={roomClash ? 'error' : undefined} />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="startDate" label="Ngày khai giảng" rules={required('Chọn ngày khai giảng', 'onChange')}>
              <DatePicker className={styles.full} format="DD/MM/YYYY" placeholder="DD/MM/YYYY" />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item
              name="maxStudents"
              label="Sĩ số tối đa"
              rules={[...required('Nhập sĩ số tối đa từ 1 trở lên'), { type: 'number', min: 1, message: 'Nhập sĩ số tối đa từ 1 trở lên' }]}
            >
              <InputNumber className={styles.full} min={1} placeholder="25" />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item
              name="days"
              label="Thứ trong tuần"
              rules={[{ required: true, type: 'array', min: 1, message: 'Chọn ít nhất 1 ngày học trong tuần', validateTrigger: 'onChange' }]}
            >
              <Checkbox.Group className={styles.days} options={WEEK_DAYS} />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="slot" label="Khung giờ" rules={required('Chọn khung giờ học', 'onChange')}>
              <Select placeholder="Chọn khung giờ" options={TIME_SLOTS.map((s) => ({ value: s.value, label: s.label }))} status={hasConflict ? 'error' : undefined} />
            </Form.Item>
          </Col>
        </Row>
        {hasConflict && (
          <div ref={alertRef} className={styles.conflict}>
            {teacherClash && (
              <Alert
                type="error"
                role="alert"
                showIcon
                title={`Trùng lịch giảng viên ${teacher} với lớp ${teacherClash.code} (${shortSchedule(teacherClash)}). Đổi lịch hoặc chọn giảng viên khác.`}
              />
            )}
            {roomClash && (
              <Alert
                type="error"
                role="alert"
                showIcon
                style={teacherClash ? { marginTop: 8 } : undefined}
                title={`Trùng phòng học ${room} với lớp ${roomClash.code} (${shortSchedule(roomClash)}). Đổi lịch hoặc chọn phòng khác.`}
              />
            )}
          </div>
        )}
      </Form>
    </Modal>
  )
}

function StudentsDrawer({ cls, onClose }) {
  const { registrations, getStudent } = useStore()
  const rows = useMemo(
    () => (cls ? registrations.filter((r) => r.classId === cls.id).map((r) => ({ ...r, student: getStudent(r.studentId) })) : []),
    [cls, registrations, getStudent],
  )
  const columns = [
    { title: 'Mã HV', key: 'sid', width: 110, render: (_, r) => <CodeText>{r.studentId}</CodeText> },
    {
      title: 'Học viên',
      width: 180,
      key: 'name',
      render: (_, r) => (
        <>
          <span className={styles.strong}>{r.student?.name}</span>
          <span className={styles.muted}>{r.student?.phone}</span>
        </>
      ),
    },
    { title: 'Ngày đăng ký', key: 'created', width: 140, render: (_, r) => <span className={styles.num}>{formatDateTime(r.createdAt)}</span> },
    { title: 'Trạng thái', key: 'status', width: 130, render: (_, r) => <StatusTag status={r.status} /> },
  ]
  return (
    <Drawer open={!!cls} onClose={onClose} size={560} title="Danh sách học viên" destroyOnHidden>
      {cls && (
        <>
          <div className={styles.drawerHead}>
            <span className={styles.drawerTitle}><CodeText>{cls.code}</CodeText></span>
            <span className={styles.muted}>{`${rows.length} phiếu đăng ký`}</span>
          </div>
          <div className={styles.drawerTable}>
            <Table
              rowKey="id"
              size="small"
              columns={columns}
              dataSource={rows}
              pagination={false}
              scroll={{ x: 520 }}
              locale={{ emptyText: <div className={styles.empty}>Lớp này chưa có học viên đăng ký. Phiếu mới sẽ xuất hiện ở đây sau khi học viên đăng ký.</div> }}
            />
          </div>
        </>
      )}
    </Drawer>
  )
}

export default function StaffClassesPage() {
  const { message } = App.useApp()
  const [params, setParams] = useSearchParams()
  const { courses, classes, getCourse, confirmedCount, deleteClass } = useStore()
  const courseParam = params.get('course')
  const initialCourse = courses.find((c) => c.code === courseParam)?.id
  const [courseId, setCourseId] = useState(initialCourse)
  const [teacher, setTeacher] = useState()
  const [status, setStatus] = useState(initialCourse ? 'ALL' : 'OPEN')
  const [editing, setEditing] = useState(null)
  const [studentsOf, setStudentsOf] = useState(null)

  const data = useMemo(
    () =>
      classes.filter((c) => {
        if (courseId && c.courseId !== courseId) return false
        if (teacher && c.teacher !== teacher) return false
        if (status !== 'ALL' && statusOf(c) !== status) return false
        return true
      }),
    [classes, courseId, teacher, status],
  )

  const onCourseChange = (v) => {
    setCourseId(v)
    if (params.has('course')) setParams({}, { replace: true })
  }

  const onDelete = (c) => {
    try {
      deleteClass(c.id)
      message.success(`Đã xóa lớp ${c.code}`)
    } catch (err) {
      message.error(err.message)
    }
  }

  const clearFilters = () => {
    onCourseChange(undefined)
    setTeacher(undefined)
    setStatus('ALL')
  }

  const columns = [
    { title: 'Mã lớp', key: 'code', width: 140, render: (_, c) => <CodeText>{c.code}</CodeText> },
    { title: 'Khóa học', key: 'course', width: 260, render: (_, c) => <span className={styles.strong}>{getCourse(c.courseId)?.name}</span> },
    { title: 'Giảng viên', dataIndex: 'teacher', key: 'teacher', width: 190 },
    { title: 'Khai giảng', key: 'start', width: 120, render: (_, c) => <span className={styles.num}>{formatDate(c.startDate)}</span> },
    { title: 'Lịch học & Phòng', key: 'schedule', width: 280, render: (_, c) => <span className={styles.num}>{formatSchedule(c.schedule, { full: true, room: c.room })}</span> },
    {
      title: 'Sĩ số',
      width: 80,
      key: 'seats',
      align: 'right',
      render: (_, c) => <span className={styles.seats}>{`${confirmedCount(c.id)}/${c.maxStudents}`}</span>,
    },
    {
      title: 'Thao tác',
      width: 150,
      key: 'actions',
      align: 'right',
      render: (_, c) => (
        <div className={styles.actions}>
          <Button type="link" size="small" onClick={() => setEditing(c)}>Sửa</Button>
          <Button type="link" size="small" onClick={() => setStudentsOf(c)}>DS HV</Button>
          <Popconfirm
            title={`Xóa lớp ${c.code}?`}
            description="Thao tác này không thể hoàn tác."
            okText="Xóa"
            cancelText="Giữ lại"
            okButtonProps={{ danger: true }}
            onConfirm={() => onDelete(c)}
          >
            <Button type="link" size="small" danger>Xóa</Button>
          </Popconfirm>
        </div>
      ),
    },
  ]

  return (
    <div className={styles.page}>
      <PageHeader
        title="Quản lý Lớp học"
        description="Tạo mới, điều phối lịch giảng dạy, phòng học và sĩ số các lớp tuyển sinh"
        extra={<Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing({})}>Tạo lớp học</Button>}
      />

      <section className={styles.filterCard} aria-label="Bộ lọc lớp học">
        <Row gutter={[12, 12]}>
          <Col xs={24} md={8}>
            <label className={styles.label} htmlFor="cls-course">Khóa học</label>
            <Select
              id="cls-course"
              className={styles.full}
              allowClear
              placeholder="Tất cả khóa học"
              options={courses.map((c) => ({ value: c.id, label: c.name }))}
              showSearch={{ optionFilterProp: 'label' }}
              value={courseId}
              onChange={onCourseChange}
            />
          </Col>
          <Col xs={24} md={8}>
            <label className={styles.label} htmlFor="cls-teacher">Giảng viên</label>
            <Select id="cls-teacher" className={styles.full} allowClear placeholder="Tất cả giảng viên" options={TEACHER_OPTIONS} value={teacher} onChange={setTeacher} />
          </Col>
          <Col xs={24} md={8}>
            <label className={styles.label} htmlFor="cls-status">Trạng thái</label>
            <Select id="cls-status" className={styles.full} options={STATUS_OPTIONS} value={status} onChange={setStatus} />
          </Col>
        </Row>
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
                <Empty image={null} description="Không có lớp nào khớp bộ lọc. Đổi bộ lọc hoặc tạo lớp học mới." />
                <div className={styles.emptyActions}>
                  <Button onClick={clearFilters}>Xóa bộ lọc</Button>
                  <Button type="primary" style={{ marginLeft: 8 }} onClick={() => setEditing({})}>Tạo lớp học</Button>
                </div>
              </div>
            ),
          }}
        />
      </div>

      {editing && <ClassFormModal key={editing.id || 'new'} editing={editing} onClose={() => setEditing(null)} />}
      <StudentsDrawer cls={studentsOf} onClose={() => setStudentsOf(null)} />
    </div>
  )
}
