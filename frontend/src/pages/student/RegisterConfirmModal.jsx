import { Alert, Modal } from 'antd'
import { useAuth } from '../../context/AuthContext'
import { useStore } from '../../context/StoreContext'
import { formatCurrency } from '../../utils/formatCurrency'
import { formatDate } from '../../utils/formatDate'
import { formatSchedule } from '../../utils/scheduleHelper'
import styles from './RegisterConfirmModal.module.scss'

export default function RegisterConfirmModal({ cls, onCancel, onConfirm }) {
  const { getCourse, findStudentConflicts } = useStore()
  const { user } = useAuth()
  const course = cls ? getCourse(cls.courseId) : null
  const conflicts = cls ? findStudentConflicts(user.id, cls.id) : []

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
          {conflicts.length > 0 && (
            <Alert
              className={styles.alert}
              type="warning"
              showIcon
              title={`Lớp này trùng lịch với ${conflicts.map((c) => `${c.code} (${formatSchedule(c.schedule, { full: true })})`).join(', ')}`}
              description="Bạn vẫn có thể gửi đăng ký, nhưng nên đổi sang lớp có lịch khác để không bị lỡ buổi học."
            />
          )}
          <dl className={styles.list}>
            <dt>Lớp</dt>
            <dd>{`${cls.code} · ${course.name}`}</dd>
            <dt>Lịch học</dt>
            <dd>{formatSchedule(cls.schedule, { full: true, room: cls.room })}</dd>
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
