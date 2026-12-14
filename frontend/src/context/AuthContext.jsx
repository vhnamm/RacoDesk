import { createContext, useCallback, useContext, useMemo, useState } from 'react'
import authApi from '../api/authApi'
import { staffUsers } from '../mocks/mockData'
import { useStore } from './StoreContext'

const AuthContext = createContext(null)
const SESSION_KEY = 'lingocenter_session'

const readSession = () => {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY)) || null
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const store = useStore()
  const [session, setSession] = useState(readSession) // { id, role }

  const user = useMemo(() => {
    if (!session) return null
    if (session.role === 'STAFF') {
      const staff = staffUsers.find((s) => s.id === session.id)
      return staff ? { ...staff, role: 'STAFF' } : null
    }
    const student = store.students.find((s) => s.id === session.id)
    return student ? { ...student, role: 'STUDENT' } : null
  }, [session, store.students])

  const persist = (u) => {
    const next = { id: u.id, role: u.role }
    localStorage.setItem(SESSION_KEY, JSON.stringify(next))
    setSession(next)
    return u
  }

  const login = useCallback(async (payload) => persist(await authApi.login(store, payload)), [store])

  const quickLogin = useCallback(
    (role) => (role === 'STAFF' ? persist({ ...staffUsers[0], role: 'STAFF' }) : persist({ ...store.students[0], role: 'STUDENT' })),
    [store.students],
  )

  const logout = useCallback(() => {
    localStorage.removeItem(SESSION_KEY)
    setSession(null)
  }, [])

  const value = useMemo(() => ({ user, role: user?.role, login, quickLogin, logout }), [user, login, quickLogin, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  return useContext(AuthContext)
}
