import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { authApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

export default function VerifyEmailPage() {
  const [params] = useSearchParams(); const [state, setState] = useState({ loading: true, error: '', profile: null })
  useEffect(() => { const token = params.get('token'); if (!token) { setState({ loading: false, error: 'The verification link is missing its token.', profile: null }); return } authApi.verifyEmail(token).then((profile) => setState({ loading: false, error: '', profile })).catch((err) => setState({ loading: false, error: errorMessage(err), profile: null })) }, [params])
  if (state.loading) return <Loading label="Verifying your email..." />
  return <div className="mx-auto max-w-md card text-center">{state.error ? <><ErrorNotice message={state.error} /><Link className="btn-secondary mt-5" to="/register">Register again</Link></> : <><div className="mx-auto grid h-12 w-12 place-items-center rounded-full bg-brand-100 text-xl text-brand-700">✓</div><h1 className="mt-4 text-2xl font-bold">Email verified</h1><p className="mt-3 text-sm text-slate-500">Thanks, {state.profile?.fullName}. Your account is ready.</p><Link className="btn-primary mt-6" to="/login">Sign in to continue</Link></>}</div>
}
