import { Modal } from 'antd'
import { formatCurrency } from '../../utils/formatCurrency'
import { formatDate } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import styles from './RegisterConfirmModal.module.scss'

export default function RegisterConfirmModal({ cls, course, onCancel, onConfirm }) {
  return (
    <Modal
      open={!!cls}
      title="Xác nhận đăng ký lớp"
      okText="Xác nhận đăng ký"
      cancelText="Hủy"
      onOk={onConfirm}
      onCancel={onCancel}
      destroyOnHidden
    >
      {cls && course && (
        <>
          <dl className={styles.list}>
            <dt>Lớp</dt>
            <dd>{`${cls.code} · ${course.name}`}</dd>
            <dt>Lịch học</dt>
            <dd>{formatSchedule(cls.schedules, { full: true, room: cls.roomName })}</dd>
            <dt>Khai giảng</dt>
            <dd>{formatDate(cls.startDate)}</dd>
            <dt>Học phí</dt>
            <dd className={styles.fee}>{formatCurrency(course.fee)}</dd>
          </dl>
        </>
      )}
    </Modal>
  )
}
