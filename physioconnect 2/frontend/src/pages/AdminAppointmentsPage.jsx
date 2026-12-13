import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { appointmentApi, adminApi, catalogApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

const statuses = ['', 'PENDING_PAYMENT', 'CONFIRMED', 'COMPLETED', 'NO_SHOW', 'CANCELLED']
export default function AdminAppointmentsPage() {
  const [filters, setFilters] = useState({ status: '', doctorId: '', patientId: '', locationId: '', fromDate: '', toDate: '' })
  const [catalog, setCatalog] = useState({ doctors: [], locations: [] })
  const [state, setState] = useState({ loading: true, error: '', page: null })
  useEffect(() => {
    Promise.all([adminApi.doctors(), catalogApi.locations()])
      .then(([doctors, locations]) => setCatalog({ doctors, locations }))
      .catch((e) => setState((old) => ({ ...old, error: errorMessage(e) })))
  }, [])
  const load = () => {
    setState((old) => ({ ...old, loading: true, error: '' }))
    const params = Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== ''))
    appointmentApi.adminSearch({ ...params, page: 0, size: 25, sort: 'createdAt,desc' })
      .then((page) => setState({ loading: false, error: '', page }))
      .catch((e) => setState((old) => ({ ...old, loading: false, error: errorMessage(e) })))
  }
  useEffect(() => { load() }, [])
  const update = (key, value) => setFilters((old) => ({ ...old, [key]: value }))
  return <div>
    <section className="rounded-3xl bg-ink px-6 py-8 text-white"><p className="font-semibold text-brand-100">ADMINISTRATION</p><h1 className="mt-2 text-3xl font-bold text-white">Appointment management</h1><p className="mt-2 text-slate-200">Search and review appointments across the platform.</p></section>
    <form onSubmit={(e) => { e.preventDefault(); load() }} className="card mt-6 grid gap-3 sm:grid-cols-3 lg:grid-cols-6">
      <label className="text-sm font-semibold">Status<select className="input mt-1 w-full" value={filters.status} onChange={(e) => update('status', e.target.value)}>{statuses.map((s) => <option key={s} value={s}>{s ? s.replaceAll('_', ' ') : 'All'}</option>)}</select></label>
      <label className="text-sm font-semibold">Doctor<select className="input mt-1 w-full" value={filters.doctorId} onChange={(e) => update('doctorId', e.target.value)}><option value="">All doctors</option>{catalog.doctors.map((d) => <option key={d.doctorId} value={d.doctorId}>{d.user?.fullName || d.fullName || `Doctor #${d.doctorId}`}</option>)}</select></label>
      <label className="text-sm font-semibold">Patient ID<input className="input mt-1 w-full" type="number" min="1" value={filters.patientId} onChange={(e) => update('patientId', e.target.value)} /></label>
      <label className="text-sm font-semibold">Location<select className="input mt-1 w-full" value={filters.locationId} onChange={(e) => update('locationId', e.target.value)}><option value="">All locations</option>{catalog.locations.map((l) => <option key={l.id} value={l.id}>{l.name}, {l.city}</option>)}</select></label>
      <label className="text-sm font-semibold">From<input className="input mt-1 w-full" type="date" value={filters.fromDate} onChange={(e) => update('fromDate', e.target.value)} /></label>
      <label className="text-sm font-semibold">To<input className="input mt-1 w-full" type="date" value={filters.toDate} onChange={(e) => update('toDate', e.target.value)} /></label>
      <button className="btn-primary sm:col-span-3 lg:col-span-6" type="submit">Apply filters</button>
    </form>
    <ErrorNotice message={state.error} />
    {state.loading ? <Loading label="Loading appointments..." /> : state.page?.content?.length ? <div className="mt-5 space-y-3">
      <p className="text-sm text-slate-500">{state.page.totalElements} appointment(s)</p>
      {state.page.content.map((a) => <Link key={a.appointmentId} to={`/admin/appointments/${a.appointmentId}`} className="card block transition hover:border-brand-200">
        <div className="flex flex-wrap justify-between gap-3"><div><p className="text-xs font-bold text-brand-700">{a.referenceNo}</p><h2 className="mt-1 text-lg font-bold">{a.patientName}</h2><p className="mt-1 text-sm text-slate-500">{a.doctorName} · {a.serviceName}</p></div><span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">{a.status.replaceAll('_', ' ')}</span></div>
        <p className="mt-3 border-t pt-3 text-sm text-slate-600">{a.slotDate} · {a.startTime?.slice(0,5)}–{a.endTime?.slice(0,5)} · {a.locationName}</p>
        <p className="mt-2 text-sm font-semibold text-brand-700">Review appointment →</p>
      </Link>)}
    </div> : <div className="mt-5"><EmptyState title="No appointments found" message="Try changing the filters." /></div>}
  </div>
}
