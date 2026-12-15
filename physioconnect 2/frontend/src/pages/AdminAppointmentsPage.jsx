import { useEffect, useRef, useState } from 'react'
import { adminApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

const statuses = ['', 'PENDING_PAYMENT', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'RESCHEDULED', 'NO_SHOW']

export default function AdminAppointmentsPage() {
  const requestId = useRef(0)
  const [state, setState] = useState({ loading: true, error: '', appointments: [], status: '', page: 0, totalPages: 0 })
  const load = async (status = state.status, pageNumber = state.page) => {
    const currentRequest = ++requestId.current
    setState((old) => ({ ...old, loading: true, error: '' }))
    try {
      const page = await adminApi.appointments({ status: status || undefined, page: pageNumber, size: 20, sort: 'createdAt,desc' })
      if (currentRequest === requestId.current) setState((old) => ({ ...old, loading: false, appointments: page.content || [], page: page.number || 0, totalPages: page.totalPages || 0 }))
    } catch (error) {
      if (currentRequest === requestId.current) setState((old) => ({ ...old, loading: false, error: errorMessage(error) }))
    }
  }
  useEffect(() => { load(''); return () => { requestId.current++ } }, [])
  return <div className="space-y-6">
    <div className="flex flex-wrap items-end justify-between gap-3"><div><p className="font-semibold text-brand-700">ADMINISTRATION</p><h1 className="mt-1 text-3xl font-bold">Appointments</h1><p className="mt-2 text-sm text-slate-500">Review bookings, patient visit context, and appointment progress.</p></div>
      <select className="field max-w-xs" value={state.status} onChange={(e) => { setState((old) => ({ ...old, status: e.target.value, page: 0 })); load(e.target.value, 0) }}>{statuses.map((s) => <option key={s} value={s}>{s ? s.replaceAll('_', ' ') : 'All statuses'}</option>)}</select>
    </div>
    <ErrorNotice message={state.error} />
    {state.loading ? <Loading label="Loading appointments..." /> : !state.appointments.length ? <EmptyState title="No appointments found" message="Appointments matching this filter will appear here." /> :
      <div className="space-y-4">{state.appointments.map((a) => <article className="card" key={a.appointmentId}>
        <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-xs font-bold uppercase tracking-wide text-brand-700">{a.referenceNo}</p><h2 className="mt-1 text-lg font-bold">{a.patientName} <span className="font-normal text-slate-500">with</span> {a.doctorName}</h2><p className="mt-1 text-sm text-slate-500">{a.slotDate} · {a.startTime?.slice(0, 5)}–{a.endTime?.slice(0, 5)} · {a.locationName}</p></div><span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-bold">{a.status.replaceAll('_', ' ')}</span></div>
        <div className="mt-4 grid gap-3 sm:grid-cols-2"><div><p className="text-xs font-semibold uppercase text-slate-400">Service / Amount</p><p className="mt-1 text-sm">{a.serviceName} · ₹{a.amount}</p></div><div><p className="text-xs font-semibold uppercase text-slate-400">Patient contact</p><p className="mt-1 text-sm">{a.patientPhone || 'Not provided'}</p></div></div>
        {a.reasonForVisit && <div className="mt-4"><p className="text-xs font-semibold uppercase text-slate-400">Reason for visit</p><p className="mt-1 text-sm text-slate-700">{a.reasonForVisit}</p></div>}
        {a.medicalHistoryNotes && <div className="mt-3 rounded-xl bg-amber-50 p-3"><p className="text-xs font-semibold uppercase text-amber-800">Medical history notes — restricted</p><p className="mt-1 whitespace-pre-wrap text-sm text-amber-950">{a.medicalHistoryNotes}</p></div>}
      </article>)}</div>}
    {!state.loading && state.totalPages > 1 && <div className="flex items-center justify-between gap-3">
      <p className="text-sm text-slate-500">Page {state.page + 1} of {state.totalPages}</p>
      <div className="flex gap-2">
        <button type="button" className="btn-secondary" disabled={state.page <= 0} onClick={() => load(state.status, state.page - 1)}>Previous</button>
        <button type="button" className="btn-secondary" disabled={state.page + 1 >= state.totalPages} onClick={() => load(state.status, state.page + 1)}>Next</button>
      </div>
    </div>}
  </div>
}