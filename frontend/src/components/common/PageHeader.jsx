import styles from './PageHeader.module.scss'

/** H1 + one-line description, optional action on the right. */
export default function PageHeader({ title, description, extra }) {
  return (
    <div className={styles.header}>
      <div>
        <h1 className={styles.title}>{title}</h1>
        {description && <p className={styles.description}>{description}</p>}
      </div>
      {extra && <div className={styles.extra}>{extra}</div>}
    </div>
  )
}
