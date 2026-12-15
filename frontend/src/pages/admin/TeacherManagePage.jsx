import { useState } from 'react'
import { App, Badge, Button, Col, Empty, Form, Input, Modal, Popconfirm, Row, Select, Switch, Table } from 'antd'
import { PlusOutlined, SearchOutlined } from '@ant-design/icons'
import PageHeader from '../../components/common/PageHeader'
import StatusTag from '../../components/common/StatusTag'
import useDebounce from '../../hooks/useDebounce'
import useApi from '../../hooks/useApi'
import adminApi from '../../api/adminApi'
import styles from './TeacherManagePage.module.scss'

const PAGE_SIZE = 20
const STATUS_OPTIONS = [
  { value: 'true', label: 'Đang làm việc' },
  { value: 'false', label: 'Đã nghỉ' },
]

export default function TeacherManagePage() {
  const { message } = App.useApp()
  const [keyword, setKeyword] = useState('')
  const [active, setActive] = useState() // 'true' | 'false' | undefined
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState(null) // null = đóng, {} = tạo mới, teacher = sửa
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()
  const kw = useDebounce(keyword, 300).trim()

  const { data, loading, reload } = useApi(
    () => adminApi.teachers({ keyword: kw || undefined, active, page, size: PAGE_SIZE, sort: 'fullName,asc' }),
    [kw, active, page],
  )
  const rows = data?.content ?? []
  const isEdit = !!editing?.id
  const isFiltering = !!(keyword || active)

  const changeKeyword = (v) => {
    setKeyword(v)
    setPage(0)
  }
  const changeActive = (v) => {
    setActive(v)
    setPage(0)
  }
  const clearFilters = () => {
    setKeyword('')
    setActive(undefined)
    setPage(0)
  }

  const openModal = (teacher) => {
    setEditing(teacher || {})
    form.resetFields()
    form.setFieldsValue(teacher ? { ...teacher } : { active: true })
  }
  const closeModal = () => setEditing(null)

  const onSave = async (values) => {
    const payload = {
      fullName: values.fullName.trim(),
      email: (values.email || '').trim(),
      phone: (values.phone || '').trim(),
      active: values.active,
    }
    setSaving(true)
    try {
      if (isEdit) {
        await adminApi.updateTeacher(editing.id, payload)
        message.success(`Đã cập nhật giảng viên ${payload.fullName}`)
      } else {
        await adminApi.createTeacher(payload)
        message.success(`Đã thêm giảng viên ${payload.fullName}`)
      }
      closeModal()
      reload()
    } catch (err) {
      message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (teacher) => {
    try {
      await adminApi.deleteTeacher(teacher.id)
      message.success(`Đã xóa giảng viên ${teacher.fullName}`)
      if (rows.length === 1 && page > 0) setPage(page - 1)
      else reload()
    } catch (err) {
      message.error(err.message)
    }
  }

  const columns = [
    { title: 'Họ và tên', dataIndex: 'fullName', key: 'fullName', width: 260, render: (v) => <span className={styles.name}>{v}</span> },
    { title: 'Email', dataIndex: 'email', key: 'email', width: 240, render: (v) => v || <span className={styles.muted}>—</span> },
    { title: 'Số điện thoại', dataIndex: 'phone', key: 'phone', width: 140, render: (v) => v || <span className={styles.muted}>—</span> },
    {
      title: 'Trạng thái',
      dataIndex: 'active',
      key: 'active',
      width: 140,
      render: (v) => <StatusTag tone={v ? 'success' : 'neutral'}>{v ? 'Đang làm việc' : 'Đã nghỉ'}</StatusTag>,
    },
    {
      title: 'Số lớp',
      dataIndex: 'classCount',
      key: 'classCount',
      width: 90,
      align: 'right',
      render: (v) => <Badge count={v || 0} showZero color="#EAF3FB" style={{ color: '#22689C', boxShadow: 'none' }} />,
    },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 130,
      render: (_, t) => (
        <div className={styles.actions}>
          <Button type="link" size="small" onClick={() => openModal(t)}>Sửa</Button>
          <Popconfirm
            title={`Xóa giảng viên ${t.fullName}?`}
            description={t.classCount > 0 ? 'Giảng viên đang có lớp nên không xóa được. Hãy chuyển sang "Đã nghỉ".' : 'Thao tác này không thể hoàn tác.'}
            okText="Xóa"
            cancelText="Giữ lại"
            okButtonProps={{ danger: true }}
            onConfirm={() => onDelete(t)}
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
        title="Quản lý Giảng viên"
        description="Thêm, chỉnh sửa giảng viên và theo dõi số lớp được phân công"
        extra={<Button type="primary" icon={<PlusOutlined />} onClick={() => openModal()}>Thêm giảng viên</Button>}
      />

      <section className={styles.toolbar} aria-label="Bộ lọc giảng viên">
        <Row gutter={[12, 12]} align="bottom">
          <Col xs={24} md={12} lg={12}>
            <label className={styles.label} htmlFor="teacher-search">Tìm kiếm giảng viên</label>
            <Input id="teacher-search" allowClear prefix={<SearchOutlined />} placeholder="Nhập tên, email hoặc số điện thoại" value={keyword} onChange={(e) => changeKeyword(e.target.value)} />
          </Col>
          <Col xs={12} lg={8}>
            <label className={styles.label} htmlFor="teacher-status">Trạng thái</label>
            <Select id="teacher-status" className={styles.full} allowClear placeholder="Tất cả" options={STATUS_OPTIONS} value={active} onChange={changeActive} />
          </Col>
          <Col xs={12} lg={4}>
            <Button block onClick={clearFilters}>Đặt lại</Button>
          </Col>
        </Row>
      </section>

      <div className={styles.tableCard}>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={rows}
          loading={loading}
          scroll={{ x: 760 }}
          tableLayout="auto"
          pagination={{
            current: (data?.page?.number ?? 0) + 1,
            pageSize: PAGE_SIZE,
            total: data?.page?.totalElements ?? 0,
            showSizeChanger: false,
            hideOnSinglePage: true,
            onChange: (p) => setPage(p - 1),
          }}
          locale={{
            emptyText: (
              <div className={styles.empty}>
                <Empty image={null} description={isFiltering ? 'Không có giảng viên nào khớp bộ lọc.' : 'Chưa có giảng viên nào. Thêm giảng viên đầu tiên để bắt đầu phân công lớp.'} />
              </div>
            ),
          }}
        />
      </div>

      <Modal
        title={isEdit ? 'Sửa giảng viên' : 'Thêm giảng viên mới'}
        open={!!editing}
        onCancel={closeModal}
        width={520}
        forceRender
        afterClose={() => form.resetFields()}
        footer={[
          <Button key="cancel" onClick={closeModal}>Hủy</Button>,
          <Button key="save" type="primary" loading={saving} onClick={() => form.submit()}>{isEdit ? 'Lưu thay đổi' : 'Thêm giảng viên'}</Button>,
        ]}
      >
        <Form form={form} layout="vertical" validateTrigger="onBlur" requiredMark={false} onFinish={onSave} initialValues={{ active: true }}>
          <Form.Item
            name="fullName"
            label="Họ và tên (kèm học vị nếu có)"
            rules={[{ required: true, whitespace: true, message: 'Nhập họ và tên giảng viên' }, { max: 100, message: 'Tối đa 100 ký tự' }]}
          >
            <Input placeholder="ThS. Nguyễn Văn A" autoComplete="off" />
          </Form.Item>
          <Form.Item name="email" label="Email" rules={[{ type: 'email', message: 'Nhập email dạng ten@domain.com' }, { max: 150, message: 'Tối đa 150 ký tự' }]}>
            <Input placeholder="ten@domain.com" autoComplete="off" />
          </Form.Item>
          <Form.Item name="phone" label="Số điện thoại" rules={[{ pattern: /^0\d{9}$/, message: 'Số điện thoại gồm 10 chữ số, bắt đầu bằng 0' }]}>
            <Input placeholder="0901234567" autoComplete="off" inputMode="numeric" />
          </Form.Item>
          <Form.Item name="active" label="Đang làm việc" valuePropName="checked" extra="Giảng viên đã nghỉ sẽ không xuất hiện khi tạo lớp mới.">
            <Switch />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
