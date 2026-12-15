import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { authApi } from '../api/physioApi'
import { tokenStore } from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const handleSessionExpired = () => setUser(null)
    window.addEventListener('physioconnect:session-expired', handleSessionExpired)
    authApi.refresh()
      .then((session) => { tokenStore.set(session.accessToken); setUser({ ...session.profile, role: session.role }) })
      .catch(() => tokenStore.clear())
      .finally(() => setLoading(false))
    return () => window.removeEventListener('physioconnect:session-expired', handleSessionExpired)
  }, [])

  const value = useMemo(() => ({
    user, loading,
    async login(credentials) {
      const session = await authApi.login(credentials)
      tokenStore.set(session.accessToken)
      setUser({ ...session.profile, role: session.role })
      return session
    },
    async logout() {
      try { await authApi.logout() } finally { tokenStore.clear(); setUser(null) }
    },
  }), [user, loading])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
