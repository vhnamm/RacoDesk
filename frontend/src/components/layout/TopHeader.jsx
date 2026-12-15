import { LogoutOutlined, MenuOutlined } from '@ant-design/icons'
import { Avatar, Breadcrumb, Button, Tooltip } from 'antd'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import catalogApi from '../../api/catalogApi'
import useApi from '../../hooks/useApi'
import { getInitials } from '../../utils/getInitials'
import CodeText from '../common/CodeText'
import { PAGE_TITLES } from './navConfig'
import styles from './TopHeader.module.scss'

function CourseCode({ id }) {
  const { data: course } = useApi(() => catalogApi.course(id), [id])
  return course?.code || 'Chi tiết'
}

function useBreadcrumb(pathname, role) {
  const homePath = role === 'STAFF' ? '/admin/dashboard' : '/student/home'
  if (pathname === '/student/home') return null // the home page shows a plain title

  const detail = pathname.match(/^\/student\/courses\/([^/]+)$/)
  if (detail) {
    return [
      { title: <Link to={homePath}>Trang chủ</Link> },
      { title: <Link to="/student/courses">{PAGE_TITLES['/student/courses']}</Link> },
      { title: <CourseCode id={detail[1]} /> },
    ]
  }
  return [{ title: <Link to={homePath}>Trang chủ</Link> }, { title: PAGE_TITLES[pathname] || '' }]
}

export default function TopHeader({ role, showMenuButton, onOpenMenu }) {
  const { user, logout } = useAuth()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const breadcrumb = useBreadcrumb(pathname, role)

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <header className={styles.header}>
      <div className={styles.left}>
        {showMenuButton && <Button type="text" icon={<MenuOutlined />} aria-label="Mở menu" onClick={onOpenMenu} />}
        {breadcrumb ? <Breadcrumb items={breadcrumb} /> : <span className={styles.pageTitle}>Trang chủ</span>}
      </div>
      <div className={styles.right}>
        <Avatar size={32} style={{ background: '#EAF3FB', color: '#22689C', fontSize: 12, fontWeight: 600 }}>
          {getInitials(user?.fullName, role)}
        </Avatar>
        <span className={styles.userLabel}>
          <CodeText className={styles.code}>{user?.code}</CodeText> - {user?.fullName}
        </span>
        <Tooltip title="Đăng xuất">
          <Button icon={<LogoutOutlined />} aria-label="Đăng xuất" onClick={handleLogout} style={{ width: 32, height: 32, padding: 0 }} />
        </Tooltip>
      </div>
    </header>
  )
}
