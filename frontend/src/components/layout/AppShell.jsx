import { Drawer, Grid } from 'antd'
import { useState } from 'react'
import { Outlet } from 'react-router-dom'
import Sidebar from './Sidebar'
import TopHeader from './TopHeader'
import styles from './AppShell.module.scss'

/** Shared shell: fixed 240px sidebar (Drawer below lg), sticky header, content container. */
export default function AppShell({ role }) {
  const screens = Grid.useBreakpoint()
  const isDesktop = screens.lg !== false && (screens.lg || screens.xl || screens.xxl)
  const [drawerOpen, setDrawerOpen] = useState(false)

  return (
    <div className={styles.shell}>
      {isDesktop ? (
        <aside className={styles.sidebar}>
          <Sidebar role={role} />
        </aside>
      ) : (
        <Drawer placement="left" size={240} open={drawerOpen} onClose={() => setDrawerOpen(false)} closable={false} styles={{ body: { padding: 0 } }}>
          <Sidebar role={role} onNavigate={() => setDrawerOpen(false)} />
        </Drawer>
      )}
      <div className={isDesktop ? styles.mainDesktop : styles.main}>
        <TopHeader role={role} showMenuButton={!isDesktop} onOpenMenu={() => setDrawerOpen(true)} />
        <main className={styles.content}>
          <Outlet />
        </main>
      </div>
    </div>
  )
}
