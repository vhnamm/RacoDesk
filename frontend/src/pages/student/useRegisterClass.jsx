import { App } from 'antd'
import { useState } from 'react'
import { useAuth } from '../../context/AuthContext'
import { useStore } from '../../context/StoreContext'
import RegisterConfirmModal from './RegisterConfirmModal'

/**
 * Shared register flow for CourseDetailPage (FRONTEND.md 5.B.3).
 * getAction(cls) -> { kind: 'open' | 'full' | 'registered', disabled }.
 * openRegister(cls) opens the confirm modal (conflict warning included).
 */
export default function useRegisterClass({ onRegistered } = {}) {
  const { user } = useAuth()
  const { classSeats, hasActiveRegistration, createRegistration } = useStore()
  const { message } = App.useApp()
  const [target, setTarget] = useState(null)

  const getAction = (cls) => {
    if (hasActiveRegistration(user.id, cls.id)) return { kind: 'registered', disabled: true }
    const { state } = classSeats(cls)
    if (state === 'FULL' || state === 'CLOSED') return { kind: 'full', disabled: true }
    return { kind: 'open', disabled: false }
  }

  const confirm = () => {
    try {
      const reg = createRegistration(user.id, target.id)
      message.success(`Đã gửi đăng ký. Mã đăng ký: ${reg.code}`)
      setTarget(null)
      onRegistered?.(reg, target)
    } catch (err) {
      message.error(err.message)
      setTarget(null)
    }
  }

  const registerModal = <RegisterConfirmModal cls={target} onCancel={() => setTarget(null)} onConfirm={confirm} />

  return { getAction, openRegister: setTarget, registerModal }
}
