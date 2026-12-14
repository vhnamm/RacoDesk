import { Badge } from 'antd'
import styles from './SectionHeader.module.scss'

export default function SectionHeader({ title, count, extra }) {
  return (
    <div className={styles.header}>
      <div className={styles.left}>
        <h2 className={styles.title}>{title}</h2>
        {count != null && <Badge count={count} showZero color="#F1F5F9" style={{ color: '#4A5E73', boxShadow: 'none' }} />}
      </div>
      {extra && <div className={styles.extra}>{extra}</div>}
    </div>
  )
}
