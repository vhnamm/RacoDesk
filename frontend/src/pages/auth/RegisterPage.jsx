import { Alert, App, Button, Form, Input } from 'antd'
import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import authApi from '../../api/authApi'
import { BRAND } from '../../constants/brand'
import { useAuth } from '../../context/AuthContext'
import { useStore } from '../../context/StoreContext'
import { homePathOf } from '../../routes/homePath'
import styles from './AuthPage.module.scss'

export default function RegisterPage() {
  const { user } = useAuth()
  const store = useStore()
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  if (user) return <Navigate to={homePathOf(user.role)} replace />

  const handleFinish = async ({ name, email, phone, password }) => {
    setSubmitting(true)
    setError('')
    try {
      await authApi.register(store, { name: name.trim(), email: email.trim(), phone, password })
      message.success('Đã tạo tài khoản. Đăng nhập để bắt đầu đăng ký lớp')
      navigate('/login', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className={styles.page}>
      <section className={styles.intro} aria-label="Giới thiệu LingoCenter">
        <img src={BRAND.logo} alt={BRAND.name} width={64} height={64} />
        <h1 className={styles.brandName}>{BRAND.name}</h1>
        <p className={styles.introText}>Tạo tài khoản học viên để đăng ký lớp, xem lịch học và theo dõi trạng thái đăng ký.</p>
      </section>

      <section className={styles.formSide}>
        <div className={styles.card}>
          <h2 className={styles.cardTitle}>Tạo tài khoản</h2>
          <p className={styles.cardHint}>Điền thông tin liên hệ để trung tâm xác nhận đăng ký của bạn.</p>

          {error && <Alert type="error" showIcon message={error} role="alert" className={styles.alert} />}

          <Form layout="vertical" requiredMark={false} validateTrigger="onBlur" scrollToFirstError onFinish={handleFinish}>
            <Form.Item name="name" label="Họ và tên" rules={[{ required: true, whitespace: true, message: 'Nhập họ và tên đầy đủ' }]}>
              <Input autoComplete="name" placeholder="Nguyễn Minh Anh" />
            </Form.Item>
            <Form.Item
              name="email"
              label="Email"
              rules={[
                { required: true, message: 'Nhập email dạng ten@domain.com' },
                { type: 'email', message: 'Nhập email dạng ten@domain.com' },
              ]}
            >
              <Input autoComplete="email" placeholder="ten@domain.com" />
            </Form.Item>
            <Form.Item
              name="phone"
              label="Số điện thoại"
              rules={[
                { required: true, message: 'Nhập số điện thoại gồm 10 chữ số' },
                { pattern: /^\d{10}$/, message: 'Nhập số điện thoại gồm 10 chữ số' },
              ]}
            >
              <Input autoComplete="tel" inputMode="numeric" maxLength={10} placeholder="0912345678" />
            </Form.Item>
            <Form.Item
              name="password"
              label="Mật khẩu"
              rules={[
                { required: true, message: 'Nhập mật khẩu từ 8 ký tự trở lên' },
                { min: 8, message: 'Nhập mật khẩu từ 8 ký tự trở lên' },
              ]}
            >
              <Input.Password autoComplete="new-password" placeholder="Tối thiểu 8 ký tự" />
            </Form.Item>
            <Form.Item
              name="confirm"
              label="Xác nhận mật khẩu"
              dependencies={['password']}
              rules={[
                { required: true, message: 'Nhập lại mật khẩu để xác nhận' },
                ({ getFieldValue }) => ({
                  validator: (_, value) => (!value || getFieldValue('password') === value ? Promise.resolve() : Promise.reject(new Error('Mật khẩu nhập lại chưa khớp'))),
                }),
              ]}
            >
              <Input.Password autoComplete="new-password" placeholder="Nhập lại mật khẩu" />
            </Form.Item>
            <Button type="primary" htmlType="submit" block loading={submitting}>
              Tạo tài khoản
            </Button>
          </Form>

          <p className={styles.switch}>
            Đã có tài khoản? <Link to="/login">Đăng nhập</Link>
          </p>
        </div>
      </section>
    </div>
  )
}
