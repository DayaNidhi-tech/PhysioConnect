import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export function Logo() { return <NavLink to="/" className="flex items-center gap-2 font-bold text-ink"><span className="grid h-9 w-9 place-items-center rounded-xl bg-brand-600 text-lg text-white">+</span><span>Physio<span className="text-brand-600">Connect</span></span></NavLink> }

export function PublicLayout() {
  const { user } = useAuth()
  return <><header className="border-b border-slate-100 bg-white"><div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-4"><Logo /><nav className="flex items-center gap-2 text-sm font-medium"><NavLink className="px-3 py-2 text-slate-600" to="/doctors">Find a doctor</NavLink><NavLink className="btn-primary" to={user ? '/dashboard' : '/login'}>{user ? 'Dashboard' : 'Sign in'}</NavLink></nav></div></header><main className="mx-auto max-w-6xl px-4 py-8"><Outlet /></main></>
}

export function AppLayout() {
  const { user, logout } = useAuth()
  const links = user?.role === 'DOCTOR'
    ? [{ to: '/doctor', label: 'Dashboard' }, { to: '/doctor/schedule', label: 'Schedule' }, { to: '/doctor/calendar', label: 'Calendar' }, { to: '/doctor/appointments', label: 'Appointments' }, { to: '/doctor/patients', label: 'Patients' }, { to: '/doctor/earnings', label: 'Earnings' }, { to: '/doctor/reviews', label: 'Reviews' }]
    : user?.role === 'ADMIN'
      ? [{ to: '/admin', label: 'Dashboard' }, { to: '/admin/doctors', label: 'Doctors' }, { to: '/admin/appointments', label: 'Appointments' }, { to: '/admin/payments', label: 'Payments' }, { to: '/admin/reviews', label: 'Reviews' }, { to: '/admin/users', label: 'Users' }, { to: '/admin/reports', label: 'Reports' }, { to: '/admin/services', label: 'Services' }, { to: '/admin/locations', label: 'Locations' }]
      : [{ to: '/dashboard', label: 'Dashboard' }, { to: '/doctors', label: 'Find a doctor' }, { to: '/appointments', label: 'Appointments' }, { to: '/payments', label: 'Payments' }, { to: '/profile', label: 'Profile' }]
  return <div className="min-h-screen bg-slate-50"><header className="sticky top-0 z-10 border-b border-slate-100 bg-white/95 backdrop-blur"><div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-4"><Logo /><nav className="hidden items-center gap-1 md:flex">{links.map((link) => <NavLink key={link.to} to={link.to} className={({ isActive }) => `rounded-lg px-3 py-2 text-sm font-semibold ${isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-50'}`}>{link.label}</NavLink>)}</nav><div className="flex items-center gap-3"><span className="hidden text-sm text-slate-500 sm:block">Hi, {user?.fullName?.split(' ')[0]}</span><button onClick={logout} className="text-sm font-semibold text-slate-600 hover:text-brand-700">Sign out</button></div></div></header><main className="mx-auto max-w-6xl px-4 py-8"><Outlet /></main><nav className="fixed inset-x-0 bottom-0 flex justify-around border-t bg-white p-2 md:hidden">{links.map((link) => <NavLink key={link.to} to={link.to} className="rounded-lg px-3 py-2 text-xs font-semibold text-slate-600">{link.label}</NavLink>)}</nav></div>
}
