import { Alert, App, Button, Form, Input } from 'antd'
import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { BRAND } from '../../constants/brand'
import { useAuth } from '../../context/AuthContext'
import { homePathOf } from '../../routes/homePath'
import styles from './AuthPage.module.scss'

export default function LoginPage() {
  const { user, login, quickLogin } = useAuth()
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  if (user) return <Navigate to={homePathOf(user.role)} replace />

  const handleFinish = async (values) => {
    setSubmitting(true)
    setError('')
    try {
      const signedIn = await login(values)
      message.success(`Xin chào ${signedIn.name}`)
      navigate(homePathOf(signedIn.role), { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const handleDemo = (role) => {
    const demoUser = quickLogin(role)
    navigate(homePathOf(demoUser.role), { replace: true })
  }

  return (
    <div className={styles.page}>
      <section className={styles.intro} aria-label="Giới thiệu LingoCenter">
        <img src={BRAND.logo} alt={BRAND.name} width={64} height={64} />
        <h1 className={styles.brandName}>{BRAND.name}</h1>
        <p className={styles.introText}>
          Trung tâm ngoại ngữ đào tạo Tiếng Anh, Nhật, Hàn, Trung, Đức. Tìm lớp phù hợp, đăng ký và theo dõi lịch học trong một nơi.
        </p>
      </section>

      <section className={styles.formSide}>
        <div className={styles.card}>
          <h2 className={styles.cardTitle}>Đăng nhập</h2>
          <p className={styles.cardHint}>Dùng email hoặc số điện thoại đã đăng ký.</p>

          {error && <Alert type="error" showIcon message={error} role="alert" className={styles.alert} />}

          <Form layout="vertical" requiredMark={false} validateTrigger="onBlur" scrollToFirstError onFinish={handleFinish}>
            <Form.Item
              name="identifier"
              label="Email hoặc Số điện thoại"
              rules={[{ required: true, message: 'Nhập email hoặc số điện thoại đã đăng ký' }]}
            >
              <Input autoComplete="username" placeholder="ten@domain.com hoặc 0912345678" />
            </Form.Item>
            <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, message: 'Nhập mật khẩu của bạn' }]}>
              <Input.Password autoComplete="current-password" placeholder="Nhập mật khẩu" />
            </Form.Item>
            <Button type="primary" htmlType="submit" block loading={submitting}>
              Đăng nhập
            </Button>
          </Form>

          <p className={styles.switch}>
            Chưa có tài khoản? <Link to="/register">Tạo tài khoản</Link>
          </p>

          <div className={styles.demo}>
            <Button block onClick={() => handleDemo('STUDENT')}>
              Vào nhanh vai trò Học viên (Demo)
            </Button>
            <Button block onClick={() => handleDemo('STAFF')}>
              Vào nhanh vai trò Nhân viên (Demo)
            </Button>
          </div>
        </div>
      </section>
    </div>
  )
}
