import { Badge, Menu } from 'antd'
import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { BRAND } from '../../constants/brand'
import adminApi from '../../api/adminApi'
import useApi from '../../hooks/useApi'
import { ADMIN_NAV, STUDENT_NAV } from './navConfig'
import styles from './Sidebar.module.scss'

export default function Sidebar({ role, onNavigate }) {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  // Số đơn chờ duyệt: nạp lại mỗi khi đổi trang hoặc khi trang duyệt báo có thay đổi
  const [version, setVersion] = useState(0)
  const { data: counts } = useApi(() => (role === 'STAFF' ? adminApi.registrationCounts() : Promise.resolve(null)), [role, pathname, version])
  useEffect(() => {
    const bump = () => setVersion((v) => v + 1)
    window.addEventListener('registrations:changed', bump)
    return () => window.removeEventListener('registrations:changed', bump)
  }, [])
  const nav = role === 'STAFF' ? ADMIN_NAV : STUDENT_NAV
  const pendingTotal = counts?.pending ?? 0

  const items = nav.items.map(({ pendingBadge, label, ...item }) => ({
    ...item,
    label: pendingBadge ? (
      <span className={styles.itemWithBadge}>
        {label}
        <Badge count={pendingTotal} color="#FEF3C7" style={{ color: '#92400E', boxShadow: 'none', fontWeight: 500 }} />
      </span>
    ) : (
      label
    ),
  }))
  const menuItems = nav.groupLabel ? [{ type: 'group', label: nav.groupLabel, children: items }] : items
  const selected = nav.items.find((i) => pathname.startsWith(i.key))?.key

  return (
    <div className={styles.sidebar}>
      <Link to={role === 'STAFF' ? '/admin/dashboard' : '/student/home'} className={styles.brand} onClick={onNavigate}>
        <img src={BRAND.logo} alt={BRAND.name} width={40} height={40} />
        <span className={styles.brandName}>{BRAND.name} {role === 'STAFF' ? 'Admin' : 'Portal'}</span>
      </Link>
      <nav aria-label="Điều hướng chính" className={styles.nav}>
        <Menu
          mode="inline"
          className={styles.menu}
          style={{ borderInlineEnd: 'none' }}
          items={menuItems}
          selectedKeys={selected ? [selected] : []}
          onClick={({ key }) => {
            navigate(key)
            onNavigate?.()
          }}
        />
      </nav>
    </div>
  )
}
