import styles from './CodeText.module.scss'

export default function CodeText({ children, className = '' }) {
  return <span className={`${styles.code} ${className}`}>{children}</span>
}
