import { Spin } from 'antd'
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import authApi from '../api/authApi'
import { tokenStore } from '../api/axiosClient'

const AuthContext = createContext(null)

/** Người dùng đăng nhập = UserResponse của BE { id, code, fullName, email, phone, role } (học viên thêm dateOfBirth). */
async function loadUser() {
  const me = await authApi.me()
  if (me.role === 'STUDENT') me.dateOfBirth = (await authApi.profile()).dateOfBirth ?? null
  return me
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [ready, setReady] = useState(!tokenStore.get())

  // Mở lại trang: còn token thì lấy lại thông tin người dùng
  useEffect(() => {
    if (!tokenStore.get()) return
    loadUser()
      .then(setUser)
      .catch(() => tokenStore.clear())
      .finally(() => setReady(true))
  }, [])

  // Refresh token cũng hết hạn: đưa về trang đăng nhập
  useEffect(() => {
    const onExpired = () => setUser(null)
    window.addEventListener('auth:expired', onExpired)
    return () => window.removeEventListener('auth:expired', onExpired)
  }, [])

  const login = useCallback(async (payload) => {
    const { accessToken } = await authApi.login(payload)
    tokenStore.set(accessToken)
    const u = await loadUser()
    setUser(u)
    return u
  }, [])

  const refreshUser = useCallback(async () => setUser(await loadUser()), [])

  const logout = useCallback(() => {
    authApi.logout().catch(() => {})
    tokenStore.clear()
    setUser(null)
  }, [])

  const value = useMemo(() => ({ user, role: user?.role, login, logout, refreshUser }), [user, login, logout, refreshUser])
  if (!ready) return <Spin fullscreen />
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  return useContext(AuthContext)
}
