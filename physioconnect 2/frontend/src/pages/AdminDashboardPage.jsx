import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { adminApi, catalogApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

export default function AdminDashboardPage() {
  const [state, setState] = useState({ loading: true, error: '', doctors: [], services: [], locations: [] })
  useEffect(() => { Promise.all([adminApi.doctors(), catalogApi.services(), catalogApi.locations()]).then(([doctors, services, locations]) => setState({ loading: false, error: '', doctors, services, locations })).catch((err) => setState((old) => ({ ...old, loading: false, error: errorMessage(err) }))) }, [])
  if (state.loading) return <Loading label="Loading administration workspace..." />
  const activeDoctors = state.doctors.filter((doctor) => doctor.user.active).length
  return <div><section className="rounded-3xl bg-ink px-6 py-8 text-white"><p className="font-semibold text-brand-100">ADMINISTRATION</p><h1 className="mt-2 text-3xl font-bold text-white">PhysioConnect operations</h1><p className="mt-2 text-slate-200">Manage the clinician directory, services, and service locations.</p></section><ErrorNotice message={state.error} /><div className="mt-7 grid gap-5 md:grid-cols-3">{[['Active doctors', activeDoctors, '/admin/doctors'], ['Services', state.services.length, '/admin/services'], ['Service locations', state.locations.length, '/admin/locations']].map(([label, value, route]) => <Link className="card transition hover:border-brand-200" to={route} key={label}><p className="text-sm font-semibold text-slate-500">{label}</p><p className="mt-2 text-3xl font-bold">{value}</p><p className="mt-2 text-sm font-semibold text-brand-700">Manage →</p></Link>)}</div><section className="card mt-7"><h2 className="text-xl font-bold">Operational data</h2><p className="mt-3 text-sm leading-6 text-slate-500">The current backend does not provide admin appointment listing, appointment management, analytics, or platform payment-record APIs. These dashboard capabilities will appear when their documented backend endpoints are implemented.</p></section></div>
}
