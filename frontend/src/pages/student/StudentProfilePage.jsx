import { Alert, App, Avatar, Button, Card, Col, DatePicker, Divider, Form, Input, Row, Skeleton } from 'antd'
import dayjs from 'dayjs'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import authApi from '../../api/authApi'
import useApi from '../../hooks/useApi'
import CodeText from '../../components/common/CodeText'
import PageHeader from '../../components/common/PageHeader'
import { useAuth } from '../../context/AuthContext'
import { getInitials } from '../../utils/getInitials'
import styles from './StudentProfilePage.module.scss'

const DATE_FORMAT = 'DD/MM/YYYY'

/** Clears a field's error as soon as the user edits it (errors are only raised on blur). */
const clearErrorOnChange = (form) => (changed) => {
  form.setFields(Object.keys(changed).map((name) => ({ name, errors: [] })))
}

export default function StudentProfilePage() {
  const { logout, refreshUser } = useAuth()
  const navigate = useNavigate()
  const { message } = App.useApp()
  const { data: profile, error, reload } = useApi(() => authApi.profile(), [])
  const [profileForm] = Form.useForm()
  const [passwordForm] = Form.useForm()
  const [savingProfile, setSavingProfile] = useState(false)
  const [savingPassword, setSavingPassword] = useState(false)

  if (error) return <Alert type="error" showIcon title="Không tải được hồ sơ" description={error.message} action={<Button size="small" onClick={reload}>Thử lại</Button>} />
  if (!profile) return <Skeleton active paragraph={{ rows: 8 }} />

  const saveProfile = async (values) => {
    setSavingProfile(true)
    try {
      await authApi.updateProfile({
        fullName: values.name.trim(),
        phone: values.phone,
        email: values.email.trim(),
        dateOfBirth: values.birthDate ? values.birthDate.format('YYYY-MM-DD') : null,
      })
      await refreshUser()
      reload()
      message.success('Đã lưu thay đổi')
    } catch (err) {
      message.error(err.message)
    } finally {
      setSavingProfile(false)
    }
  }

  const savePassword = async (values) => {
    setSavingPassword(true)
    try {
      await authApi.changePassword({ oldPassword: values.currentPassword, newPassword: values.newPassword })
      message.success('Đã cập nhật mật khẩu. Vui lòng đăng nhập lại')
      logout()
      navigate('/login', { replace: true })
    } catch (err) {
      message.error(err.message)
    } finally {
      setSavingPassword(false)
    }
  }

  return (
    <>
      <PageHeader title="Hồ sơ học viên" description="Quản lý thông tin liên hệ cá nhân và bảo mật tài khoản cổng học viên" />
      <Row gutter={[24, 24]} align="top">
        <Col xs={24} lg={8}>
          <Card className={styles.card}>
            <div className={styles.summary}>
              <Avatar size={80} className={styles.avatar}>{getInitials(profile.fullName)}</Avatar>
              <h2 className={styles.name}>{profile.fullName}</h2>
              <CodeText className={styles.code}>{profile.code}</CodeText>
              <p className={styles.email}>{profile.email}</p>
            </div>
            <div className={styles.stats}>
              <div>
                <strong className={styles.statPrimary}>{profile.activeClasses}</strong>
                <span>lớp đang học</span>
              </div>
              <div>
                <strong>{profile.completedRegistrations}</strong>
                <span>đơn đã hoàn tất</span>
              </div>
            </div>
          </Card>
        </Col>

        <Col xs={24} lg={16}>
          <Card className={styles.card}>
            <h2 className={styles.sectionTitle}>Thông tin cá nhân</h2>
            <p className={styles.sectionDesc}>Thông tin này được dùng để liên hệ lịch khai giảng và cấp chứng nhận hoàn thành khóa học</p>
            <Form
              form={profileForm}
              layout="vertical"
              requiredMark={false}
              validateTrigger="onBlur"
              scrollToFirstError
              initialValues={{ name: profile.fullName, phone: profile.phone, email: profile.email, birthDate: profile.dateOfBirth ? dayjs(profile.dateOfBirth) : null }}
              onValuesChange={clearErrorOnChange(profileForm)}
              onFinish={saveProfile}
            >
              <Row gutter={16}>
                <Col xs={24} md={12}>
                  <Form.Item name="name" label="Họ và tên" rules={[{ required: true, whitespace: true, message: 'Nhập họ và tên của bạn' }]}>
                    <Input autoComplete="name" />
                  </Form.Item>
                </Col>
                <Col xs={24} md={12}>
                  <Form.Item
                    name="phone"
                    label="Số điện thoại"
                    rules={[
                      { required: true, message: 'Nhập số điện thoại gồm 10 chữ số' },
                      { pattern: /^0\d{9}$/, message: 'Nhập số điện thoại gồm 10 chữ số, bắt đầu bằng số 0' },
                    ]}
                  >
                    <Input autoComplete="tel" inputMode="tel" maxLength={10} />
                  </Form.Item>
                </Col>
                <Col xs={24} md={12}>
                  <Form.Item
                    name="email"
                    label="Email"
                    rules={[
                      { required: true, message: 'Nhập email dạng ten@domain.com' },
                      { type: 'email', message: 'Nhập email dạng ten@domain.com' },
                    ]}
                  >
                    <Input autoComplete="email" inputMode="email" />
                  </Form.Item>
                </Col>
                <Col xs={24} md={12}>
                  <Form.Item
                    name="birthDate"
                    label="Ngày sinh"
                    rules={[{ validator: (_, v) => (v && v.isAfter(dayjs()) ? Promise.reject(new Error('Chọn ngày sinh trước ngày hôm nay')) : Promise.resolve()) }]}
                  >
                    <DatePicker className={styles.full} format={DATE_FORMAT} placeholder="DD/MM/YYYY" autoComplete="bday" />
                  </Form.Item>
                </Col>
              </Row>
              <div className={styles.submitRow}>
                <Button type="primary" htmlType="submit" loading={savingProfile}>Lưu thay đổi</Button>
              </div>
            </Form>

            <Divider />

            <h2 className={styles.sectionTitle}>Đổi mật khẩu</h2>
            <p className={styles.sectionDesc}>Nên sử dụng mật khẩu tối thiểu 8 ký tự gồm chữ hoa, chữ thường và số</p>
            <Form
              form={passwordForm}
              layout="vertical"
              requiredMark={false}
              validateTrigger="onBlur"
              scrollToFirstError
              onValuesChange={clearErrorOnChange(passwordForm)}
              onFinish={savePassword}
            >
              <Row gutter={16}>
                <Col xs={24} md={8}>
                  <Form.Item name="currentPassword" label="Mật khẩu hiện tại" rules={[{ required: true, message: 'Nhập mật khẩu hiện tại của bạn' }]}>
                    <Input.Password autoComplete="current-password" />
                  </Form.Item>
                </Col>
                <Col xs={24} md={8}>
                  <Form.Item
                    name="newPassword"
                    label="Mật khẩu mới"
                    rules={[
                      { required: true, message: 'Nhập mật khẩu mới gồm ít nhất 8 ký tự' },
                      { min: 8, message: 'Nhập mật khẩu mới gồm ít nhất 8 ký tự' },
                    ]}
                  >
                    <Input.Password placeholder="Nhập mật khẩu mới" autoComplete="new-password" />
                  </Form.Item>
                </Col>
                <Col xs={24} md={8}>
                  <Form.Item
                    name="confirmPassword"
                    label="Xác nhận mật khẩu mới"
                    dependencies={['newPassword']}
                    rules={[
                      { required: true, message: 'Nhập lại mật khẩu mới để xác nhận' },
                      ({ getFieldValue }) => ({
                        validator: (_, v) => (!v || getFieldValue('newPassword') === v ? Promise.resolve() : Promise.reject(new Error('Mật khẩu xác nhận chưa khớp, hãy nhập lại giống mật khẩu mới'))),
                      }),
                    ]}
                  >
                    <Input.Password placeholder="Nhập lại mật khẩu mới" autoComplete="new-password" />
                  </Form.Item>
                </Col>
              </Row>
              <div className={styles.submitRow}>
                <Button htmlType="submit" loading={savingPassword}>Cập nhật mật khẩu</Button>
              </div>
            </Form>
          </Card>
        </Col>
      </Row>
    </>
  )
}
