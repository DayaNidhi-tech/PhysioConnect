import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { Loading } from './PageState'

export default function RoleRoute({ roles }) {
  const { user, loading } = useAuth()
  if (loading) return <Loading label="Restoring your session..." />
  if (!user) return <Navigate to="/login" replace />
  if (roles.includes(user.role)) return <Outlet />
  const homeByRole = { PATIENT: '/dashboard', DOCTOR: '/doctor', ADMIN: '/admin' }
  return <Navigate to={homeByRole[user.role] || '/'} replace />
}
