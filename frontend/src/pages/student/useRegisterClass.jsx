import { App } from 'antd'
import { useState } from 'react'
import studentApi from '../../api/studentApi'
import RegisterConfirmModal from './RegisterConfirmModal'

/**
 * Shared register flow for CourseDetailPage.
 * getAction(cls) -> { kind: 'open' | 'full' | 'registered', disabled }.
 * openRegister(cls) checks eligibility; if blocked (trùng lịch, cùng khóa, hết chỗ...) it sets `blocked`
 * (the page shows it as a red alert), otherwise opens the confirm modal.
 */
export default function useRegisterClass({ course, onRegistered } = {}) {
  const { message } = App.useApp()
  const [target, setTarget] = useState(null)
  const [blocked, setBlocked] = useState(null)

  const getAction = (cls) => {
    if (cls.myRegistrationStatus) return { kind: 'registered', disabled: true }
    if (cls.remainingSeats <= 0 || !cls.acceptingRegistration) return { kind: 'full', disabled: true }
    return { kind: 'open', disabled: false }
  }

  const openRegister = async (cls) => {
    setBlocked(null)
    try {
      const eligibility = await studentApi.eligibility(cls.id)
      if (!eligibility.canRegister) {
        setBlocked(eligibility.message)
        return
      }
      setTarget(cls)
    } catch (err) {
      message.error(err.message)
    }
  }

  const confirm = async () => {
    const cls = target
    try {
      const result = await studentApi.register(cls.id)
      message.success(`Đã gửi đăng ký. Mã đăng ký: ${result.code}`)
      setTarget(null)
      onRegistered?.(result, cls)
    } catch (err) {
      setTarget(null)
      setBlocked(err.message)
    }
  }

  const registerModal = <RegisterConfirmModal cls={target} course={course} onCancel={() => setTarget(null)} onConfirm={confirm} />

  return { getAction, openRegister, registerModal, blocked, clearBlocked: () => setBlocked(null) }
}
