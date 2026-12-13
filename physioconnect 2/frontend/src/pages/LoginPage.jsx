import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { errorMessage } from '../api/client'
import { ErrorNotice } from '../components/PageState'

export default function LoginPage() {
  const { login } = useAuth(); const navigate = useNavigate(); const location = useLocation()
  const [form, setForm] = useState({ email: '', password: '' }); const [error, setError] = useState(''); const [submitting, setSubmitting] = useState(false)
  async function submit(event) { event.preventDefault(); setError(''); setSubmitting(true); try { const session = await login(form); const home = session.role === 'ADMIN' ? '/admin' : session.role === 'DOCTOR' ? '/doctor' : '/dashboard'; navigate(location.state?.from?.pathname || home, { replace: true }) } catch (err) { setError(errorMessage(err)) } finally { setSubmitting(false) } }
  return <div className="mx-auto max-w-md"><div className="card"><h1 className="text-2xl font-bold">Welcome back</h1><p className="mt-2 text-sm text-slate-500">Sign in to manage your physiotherapy care.</p><form onSubmit={submit} className="mt-7 space-y-4"><ErrorNotice message={error} /><label className="block"><span className="label">Email address</span><input className="field" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></label><label className="block"><span className="label">Password</span><input className="field" type="password" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></label><button disabled={submitting} className="btn-primary w-full">{submitting ? 'Signing in...' : 'Sign in'}</button></form><p className="mt-6 text-center text-sm text-slate-500">New to PhysioConnect? <Link className="font-semibold text-brand-700" to="/register">Create an account</Link></p></div></div>
}
