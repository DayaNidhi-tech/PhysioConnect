import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

const statuses = ['', 'PENDING_PAYMENT', 'CONFIRMED', 'COMPLETED', 'NO_SHOW', 'CANCELLED']

function formatDate(value) {
  if (!value) return 'Date unavailable'
  return new Date(`${value}T00:00:00`).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })
}

export default function DoctorAppointmentsPage() {
  const [filters, setFilters] = useState({ status: '', fromDate: '', toDate: '' })
  const [state, setState] = useState({ loading: true, error: '', page: null })
  const load = () => {
    setState((old) => ({ ...old, loading: true, error: '' }))
    appointmentApi.doctorMine({ ...filters, page: 0, size: 20, sort: 'slot.slotDate,desc' })
      .then((page) => setState({ loading: false, error: '', page }))
      .catch((error) => setState((old) => ({ ...old, loading: false, error: errorMessage(error) })))
  }
  useEffect(() => { load() }, [])
  function submit(event) { event.preventDefault(); load() }

  return <div>
    <section className="rounded-3xl bg-brand-600 px-6 py-8 text-white">
      <p className="font-semibold text-brand-100">CLINICAL WORKSPACE</p>
      <h1 className="mt-2 text-3xl font-bold text-white">Assigned appointments</h1>
      <p className="mt-2 text-brand-50">Review your patients and appointment details.</p>
    </section>
    <form onSubmit={submit} className="card mt-6 grid gap-3 sm:grid-cols-4">
      <label className="text-sm font-semibold text-slate-600">Status
        <select className="input mt-1 w-full" value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
          {statuses.map((status) => <option key={status} value={status}>{status ? status.replaceAll('_', ' ') : 'All statuses'}</option>)}
        </select>
      </label>
      <label className="text-sm font-semibold text-slate-600">From
        <input className="input mt-1 w-full" type="date" value={filters.fromDate} onChange={(e) => setFilters({ ...filters, fromDate: e.target.value })} />
      </label>
      <label className="text-sm font-semibold text-slate-600">To
        <input className="input mt-1 w-full" type="date" value={filters.toDate} onChange={(e) => setFilters({ ...filters, toDate: e.target.value })} />
      </label>
      <button className="btn-primary self-end" type="submit">Apply filters</button>
    </form>
    <ErrorNotice message={state.error} />
    {state.loading ? <Loading label="Loading assigned appointments..." /> : state.page?.content?.length ? <div className="mt-5 space-y-3">
      <p className="text-sm text-slate-500">{state.page.totalElements} appointment(s)</p>
      {state.page.content.map((appointment) => <Link key={appointment.appointmentId} to={`/doctor/appointments/${appointment.appointmentId}`} className="card block transition hover:border-brand-200">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div><p className="text-xs font-bold text-brand-700">{appointment.referenceNo}</p><h2 className="mt-1 text-lg font-bold">{appointment.patientName}</h2><p className="mt-1 text-sm text-slate-500">{appointment.serviceName} · {appointment.locationName}</p></div>
          <span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">{appointment.status.replaceAll('_', ' ')}</span>
        </div>
        <div className="mt-4 flex flex-wrap gap-x-6 gap-y-2 border-t pt-3 text-sm text-slate-600"><span>{formatDate(appointment.slotDate)}</span><span>{appointment.startTime?.slice(0, 5)}–{appointment.endTime?.slice(0, 5)}</span><span>{appointment.patientPhone || 'No phone'}</span></div>
        <p className="mt-3 text-sm font-semibold text-brand-700">View appointment →</p>
      </Link>)}
    </div> : <div className="mt-5"><EmptyState title="No appointments found" message="Appointments assigned to you will appear here. Try changing the filters." /></div>}
  </div>
}
