import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { App, Badge, Button, Col, Empty, Form, Input, InputNumber, Modal, Popconfirm, Row, Select, Table } from 'antd'
import { SearchOutlined, PlusOutlined } from '@ant-design/icons'
import PageHeader from '../../components/common/PageHeader'
import CodeText from '../../components/common/CodeText'
import LanguageBadge from '../../components/common/LanguageBadge'
import { FORMAT_LABEL, FORMAT_OPTIONS } from '../../constants/languages'
import { formatCurrency } from '../../utils/formatCurrency'
import useDebounce from '../../hooks/useDebounce'
import useApi from '../../hooks/useApi'
import adminApi from '../../api/adminApi'
import catalogApi from '../../api/catalogApi'
import styles from './CourseManagePage.module.scss'

const requiredMsg = (what) => [{ required: true, message: what }]

export default function CourseManagePage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [keyword, setKeyword] = useState('')
  const [language, setLanguage] = useState()
  const [level, setLevel] = useState()
  const [editing, setEditing] = useState(null) // null = closed, {} = create, course = edit
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()
  const debounced = useDebounce(keyword, 300)
  const formLanguage = Form.useWatch('languageId', form)

  const { data: languages } = useApi(() => catalogApi.languages(), [])
  const { data: page, loading, reload } = useApi(
    () => adminApi.courses({ keyword: debounced.trim() || undefined, languageId: language, levelId: level, size: 100 }),
    [debounced, language, level],
  )
  const data = page?.content ?? []
  const levelOptions = (languageId) =>
    (languages ?? [])
      .filter((l) => !languageId || l.id === languageId)
      .flatMap((l) => l.levels.map((lv) => ({ value: lv.id, label: languageId ? lv.name : `${l.name} - ${lv.name}` })))
  const LANGUAGE_OPTIONS = useMemo(() => (languages ?? []).map((l) => ({ value: l.id, label: l.name })), [languages])

  const isFiltering = !!(keyword || language || level)
  const clearFilters = () => {
    setKeyword('')
    setLanguage(undefined)
    setLevel(undefined)
  }
  const onLanguageFilter = (v) => {
    setLanguage(v)
    setLevel(undefined)
  }

  const openModal = (course) => {
    setEditing(course || {})
    form.resetFields()
    if (course) form.setFieldsValue(course)
  }
  const closeModal = () => setEditing(null)
  const isEdit = !!editing?.id

  const onSave = async (values) => {
    const payload = { ...values, code: values.code.trim(), name: values.name.trim(), description: (values.description || '').trim() }
    delete payload.languageId
    setSaving(true)
    try {
      if (isEdit) {
        await adminApi.updateCourse(editing.id, payload)
        message.success(`Đã cập nhật khóa học ${payload.code}`)
      } else {
        await adminApi.createCourse(payload)
        message.success(`Đã tạo khóa học ${payload.code}`)
      }
      closeModal()
      reload()
    } catch (err) {
      message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (course) => {
    try {
      await adminApi.deleteCourse(course.id)
      message.success(`Đã xóa khóa học ${course.code}`)
      reload()
    } catch (err) {
      message.error(err.message)
    }
  }

  const columns = [
    { title: 'Mã khóa', dataIndex: 'code', key: 'code', width: 150, render: (v) => <CodeText>{v}</CodeText> },
    { title: 'Tên khóa học', dataIndex: 'name', key: 'name', width: 280, render: (v) => <span className={styles.name}>{v}</span> },
    { title: 'Ngôn ngữ', key: 'language', width: 130, render: (_, c) => <LanguageBadge language={c.languageName} /> },
    { title: 'Trình độ', dataIndex: 'levelName', key: 'level', width: 120 },
    { title: 'Số buổi', dataIndex: 'totalSessions', key: 'sessions', width: 90, align: 'right', render: (v) => <span className={styles.num}>{v}</span> },
    { title: 'Thời gian học', dataIndex: 'durationMonths', key: 'duration', width: 120, render: (v) => `${v} tháng` },
    { title: 'Hình thức', dataIndex: 'format', key: 'format', width: 110, render: (v) => FORMAT_LABEL[v] || v },
    { title: 'Học phí', dataIndex: 'fee', key: 'fee', width: 130, align: 'right', render: (v) => <span className={styles.fee}>{formatCurrency(v)}</span> },
    {
      title: 'Số lớp đã mở',
      width: 110,
      key: 'classes',
      align: 'right',
      render: (_, c) => <Badge count={c.classCount || 0} showZero color="#EAF3FB" style={{ color: '#22689C', boxShadow: 'none' }} />,
    },
    {
      title: 'Thao tác',
      width: 190,
      key: 'actions',
      render: (_, c) => (
        <div className={styles.actions}>
          <Button type="link" size="small" onClick={() => navigate(`/admin/classes?courseId=${c.id}`)}>Xem các lớp</Button>
          <Button type="link" size="small" onClick={() => openModal(c)}>Sửa</Button>
          <Popconfirm
            title={`Xóa khóa học ${c.name}?`}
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
        title="Quản lý Khóa học"
        description="Tạo mới, chỉnh sửa và theo dõi số lớp đã mở của từng khóa học"
        extra={<Button type="primary" icon={<PlusOutlined />} onClick={() => openModal()}>Tạo khóa học</Button>}
      />

      <section className={styles.toolbar} aria-label="Bộ lọc khóa học">
        <Row gutter={[12, 12]} align="bottom">
          <Col xs={24} md={12} lg={10}>
            <label className={styles.label} htmlFor="course-search">Tìm kiếm khóa học</label>
            <Input id="course-search" allowClear prefix={<SearchOutlined />} placeholder="Nhập mã hoặc tên khóa học" value={keyword} onChange={(e) => setKeyword(e.target.value)} />
          </Col>
          <Col xs={12} lg={5}>
            <label className={styles.label} htmlFor="course-language">Ngôn ngữ</label>
            <Select id="course-language" className={styles.full} allowClear placeholder="Tất cả ngôn ngữ" options={LANGUAGE_OPTIONS} value={language} onChange={onLanguageFilter} />
          </Col>
          <Col xs={12} lg={5}>
            <label className={styles.label} htmlFor="course-level">Trình độ</label>
            <Select id="course-level" className={styles.full} allowClear placeholder="Tất cả trình độ" options={levelOptions(language)} value={level} onChange={setLevel} />
          </Col>
          <Col xs={24} lg={4}>
            <Button block onClick={clearFilters}>Đặt lại</Button>
          </Col>
        </Row>
      </section>

      <div className={styles.tableCard}>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          pagination={data.length > 10 ? { pageSize: 10, showSizeChanger: false } : false}
          scroll={{ x: 760 }} tableLayout="auto"
          locale={{
            emptyText: (
              <div className={styles.empty}>
                <Empty image={null} description={isFiltering ? 'Không có khóa học nào khớp bộ lọc. Thử từ khóa khác hoặc xóa bộ lọc.' : 'Chưa có khóa học nào. Tạo khóa học đầu tiên để bắt đầu mở lớp.'} />
                <div className={styles.emptyActions}>
                  {isFiltering ? <Button onClick={clearFilters}>Xóa bộ lọc</Button> : <Button type="primary" onClick={() => openModal()}>Tạo khóa học</Button>}
                </div>
              </div>
            ),
          }}
        />
      </div>

      <Modal
        title={isEdit ? 'Sửa khóa học' : 'Tạo khóa học mới'}
        open={!!editing}
        onCancel={closeModal}
        width={640}
        forceRender
        afterClose={() => form.resetFields()}
        footer={[
          <Button key="cancel" onClick={closeModal}>Hủy</Button>,
          <Button key="save" type="primary" loading={saving} onClick={() => form.submit()}>{isEdit ? 'Lưu thay đổi' : 'Tạo khóa học'}</Button>,
        ]}
      >
        <Form
          form={form}
          layout="vertical"
          validateTrigger="onBlur"
          scrollToFirstError={{ behavior: 'smooth', block: 'center' }}
          requiredMark={false}
          onFinish={onSave}
          initialValues={{ defaultMaxStudents: 20, totalSessions: 24 }}
        >
          <Row gutter={16}>
            <Col xs={24} sm={12}>
              <Form.Item
                name="code"
                label="Mã khóa học"
                rules={[
                  ...requiredMsg('Nhập mã khóa học, ví dụ ENG-IELTS-65'),
                  { pattern: /^[A-Za-z0-9-]+$/, message: 'Mã chỉ gồm chữ, số và dấu gạch ngang' },
                ]}
              >
                <Input placeholder="ENG-IELTS-65" autoComplete="off" />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="name" label="Tên khóa học" rules={requiredMsg('Nhập tên khóa học')}>
                <Input placeholder="Luyện thi IELTS Intensive 6.5" autoComplete="off" />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="languageId" label="Ngôn ngữ" rules={requiredMsg('Chọn ngôn ngữ của khóa học')} validateTrigger="onChange">
                <Select placeholder="Chọn ngôn ngữ" options={LANGUAGE_OPTIONS} onChange={() => form.setFieldValue('levelId', undefined)} />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="levelId" label="Trình độ" rules={requiredMsg('Chọn trình độ của khóa học')} validateTrigger="onChange">
                <Select placeholder="Chọn trình độ" options={levelOptions(formLanguage)} />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="totalSessions" label="Số buổi" rules={[...requiredMsg('Nhập số buổi từ 1 trở lên'), { type: 'number', min: 1, message: 'Nhập số buổi từ 1 trở lên' }]}>
                <InputNumber className={styles.full} min={1} placeholder="24" />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="durationMonths" label="Thời gian học (tháng)" rules={[...requiredMsg('Nhập thời gian học từ 1 đến 60 tháng'), { type: 'number', min: 1, max: 60, message: 'Nhập thời gian học từ 1 đến 60 tháng' }]}>
                <InputNumber className={styles.full} min={1} max={60} precision={0} placeholder="3" />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="format" label="Hình thức học" rules={requiredMsg('Chọn hình thức học')} validateTrigger="onChange">
                <Select placeholder="Chọn hình thức" options={FORMAT_OPTIONS} />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="defaultMaxStudents" label="Sĩ số tối đa mặc định" rules={[...requiredMsg('Nhập sĩ số tối đa từ 1 trở lên'), { type: 'number', min: 1, message: 'Nhập sĩ số tối đa từ 1 trở lên' }]}>
                <InputNumber className={styles.full} min={1} placeholder="20" />
              </Form.Item>
            </Col>
            <Col xs={24}>
              <Form.Item name="fee" label="Học phí (VNĐ)" rules={[...requiredMsg('Nhập học phí trọn khóa, ví dụ 4.500.000'), { type: 'number', min: 0, message: 'Học phí không được âm' },
                { validator: (_, v) => (v % 1000 ? Promise.reject(new Error('Học phí phải là bội số của 1.000')) : Promise.resolve()) }]}>
                <InputNumber
                  className={styles.full}
                  min={0}
                  step={100000}
                  placeholder="4.500.000"
                  formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                  parser={(v) => v.replace(/\./g, '')}
                />
              </Form.Item>
            </Col>
            <Col xs={24}>
              <Form.Item name="description" label="Mô tả">
                <Input.TextArea rows={3} placeholder="Mục tiêu đầu ra và lộ trình của khóa học" />
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>
    </div>
  )
}
