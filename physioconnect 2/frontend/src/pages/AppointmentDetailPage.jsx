import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

export default function AppointmentDetailPage() {
  const { appointmentId } = useParams()
  const navigate = useNavigate()
  const [state, setState] = useState({ loading: true, error: '', appointment: null, cancelling: false })
  const load = () => appointmentApi.get(appointmentId).then((appointment) => setState((previous) => ({ ...previous, loading: false, appointment }))).catch((err) => setState((previous) => ({ ...previous, loading: false, error: errorMessage(err) })))
  useEffect(load, [appointmentId])
  async function cancel() {
    if (!window.confirm('Cancel this appointment?')) return
    setState((previous) => ({ ...previous, cancelling: true, error: '' }))
    try { await appointmentApi.cancel(appointmentId); navigate('/appointments') }
    catch (err) { setState((previous) => ({ ...previous, cancelling: false, error: errorMessage(err) })) }
  }
  if (state.loading) return <Loading label="Loading appointment..." />
  if (state.error && !state.appointment) return <ErrorNotice message={state.error} />
  const appointment = state.appointment
  const canCancel = ['PENDING_PAYMENT', 'CONFIRMED'].includes(appointment.status)
  return <div className="mx-auto max-w-2xl"><Link className="text-sm font-semibold text-brand-700" to="/appointments">← Back to appointments</Link><section className="card mt-4">
    <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-sm font-semibold text-brand-700">{appointment.referenceNo}</p><h1 className="mt-1 text-2xl font-bold">{appointment.serviceName}</h1></div><span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">{appointment.status.replaceAll('_', ' ')}</span></div>
    <dl className="mt-7 grid gap-5 border-t pt-6 sm:grid-cols-2"><div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">Physiotherapist</dt><dd className="mt-1 font-semibold">{appointment.doctorName}</dd></div><div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">When</dt><dd className="mt-1 font-semibold">{appointment.slotDate} · {appointment.startTime?.slice(0, 5)}–{appointment.endTime?.slice(0, 5)}</dd></div><div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">Location</dt><dd className="mt-1 font-semibold">{appointment.locationName}</dd></div><div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">Amount</dt><dd className="mt-1 font-semibold">₹{appointment.amount}</dd></div></dl>
    {appointment.reasonForVisit && <div className="mt-6 border-t pt-5"><h2 className="text-sm font-bold">Reason for visit</h2><p className="mt-2 text-sm text-slate-600">{appointment.reasonForVisit}</p></div>}
    {appointment.medicalHistoryNotes && <div className="mt-5 rounded-xl bg-amber-50 p-4"><h2 className="text-sm font-bold text-amber-900">Medical history notes</h2><p className="mt-2 whitespace-pre-wrap text-sm text-amber-950">{appointment.medicalHistoryNotes}</p></div>}
    <ErrorNotice message={state.error} />
    {canCancel && <button disabled={state.cancelling} onClick={cancel} className="btn-danger mt-7">{state.cancelling ? 'Cancelling...' : 'Cancel appointment'}</button>}
  </section></div>
}