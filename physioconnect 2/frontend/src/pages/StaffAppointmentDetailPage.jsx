import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

export default function StaffAppointmentDetailPage() {
  const { appointmentId } = useParams()
  const location = useLocation()
  const backPath = location.pathname.startsWith('/admin/') ? '/admin/appointments' : '/doctor/appointments'
  const [state, setState] = useState({ loading: true, saving: false, error: '', appointment: null, history: [] })
  const load = () => Promise.all([appointmentApi.get(appointmentId), appointmentApi.history(appointmentId)])
    .then(([appointment, history]) => setState((old) => ({ ...old, loading: false, appointment, history })))
    .catch((error) => setState((old) => ({ ...old, loading: false, error: errorMessage(error) })))
  useEffect(() => { load() }, [appointmentId])

  async function adminCancel() { if (!window.confirm('Override and cancel this appointment?')) return; setState(o=>({...o,saving:true,error:''})); try { const appointment=await appointmentApi.adminCancel(appointmentId,'Cancelled by administrator'); setState(o=>({...o,saving:false,appointment})); } catch(error) { setState(o=>({...o,saving:false,error:errorMessage(error)})); } }

  async function updateStatus(status) {
    if (!window.confirm(`Mark this appointment as ${status.replaceAll('_', ' ')}?`)) return
    setState((old) => ({ ...old, saving: true, error: '' }))
    try {
      const appointment = await appointmentApi.updateStatus(appointmentId, status)
      setState((old) => ({ ...old, saving: false, appointment }))
    } catch (error) {
      setState((old) => ({ ...old, saving: false, error: errorMessage(error) }))
    }
  }

  if (state.loading) return <Loading label="Loading patient appointment..." />
  if (!state.appointment) return <><ErrorNotice message={state.error} /><Link to={backPath}>← Back to appointments</Link></>
  const a = state.appointment
  const canUpdate = a.status === 'CONFIRMED' && new Date(`${a.slotDate}T${a.startTime}`) < new Date()
  return <div className="mx-auto max-w-3xl">
    <Link className="text-sm font-semibold text-brand-700" to="/doctor/appointments">← Back to appointments</Link>
    <section className="card mt-4">
      <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-xs font-bold text-brand-700">{a.referenceNo}</p><h1 className="mt-1 text-2xl font-bold">{a.patientName}</h1><p className="mt-1 text-sm text-slate-500">{a.patientPhone}</p></div><span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">{a.status.replaceAll('_', ' ')}</span></div>
      <dl className="mt-6 grid gap-5 border-t pt-5 sm:grid-cols-2">
        <div><dt className="text-xs font-bold uppercase text-slate-400">Service</dt><dd className="mt-1 font-semibold">{a.serviceName}</dd></div>
        <div><dt className="text-xs font-bold uppercase text-slate-400">Date & time</dt><dd className="mt-1 font-semibold">{a.slotDate} · {a.startTime?.slice(0,5)}–{a.endTime?.slice(0,5)}</dd></div>
        <div><dt className="text-xs font-bold uppercase text-slate-400">Location</dt><dd className="mt-1 font-semibold">{a.locationName}</dd></div>
        <div><dt className="text-xs font-bold uppercase text-slate-400">Appointment amount</dt><dd className="mt-1 font-semibold">₹{a.amount}</dd></div>
      </dl>
      <div className="mt-6 border-t pt-5"><h2 className="font-bold">Reason for visit</h2><p className="mt-2 whitespace-pre-wrap text-sm text-slate-600">{a.reasonForVisit || 'Not provided'}</p></div>
      <div className="mt-5 rounded-xl bg-amber-50 p-4"><h2 className="font-bold text-amber-900">Medical history notes</h2><p className="mt-2 whitespace-pre-wrap text-sm text-amber-900">{a.medicalHistoryNotes || 'No medical history notes provided.'}</p></div>
      <ErrorNotice message={state.error} />
      <div className="mt-6 border-t pt-5"><h2 className="font-bold">Appointment activity</h2>{state.history?.length?<ol className="mt-3 space-y-3">{state.history.map(item=><li key={item.historyId} className="rounded-lg bg-slate-50 p-3"><p className="text-sm font-semibold">{item.action.replaceAll('_',' ')}</p><p className="mt-1 text-xs text-slate-500">{item.previousStatus||'—'} → {item.newStatus||'—'} · {item.createdAt?.replace('T',' ').slice(0,16)}</p>{item.notes&&<p className="mt-1 text-sm text-slate-600">{item.notes}</p>}</li>)}</ol>:<p className="mt-2 text-sm text-slate-500">No activity recorded yet.</p>}</div>
      {location.pathname.startsWith('/admin/') && ['PENDING_PAYMENT','CONFIRMED'].includes(a.status) && <button disabled={state.saving} onClick={adminCancel} className="btn-danger mt-6">Cancel appointment (admin override)</button>}{canUpdate && <div className="mt-6 flex flex-wrap gap-3"><button disabled={state.saving} onClick={() => updateStatus('COMPLETED')} className="btn-primary">{state.saving ? 'Saving...' : 'Mark completed'}</button><button disabled={state.saving} onClick={() => updateStatus('NO_SHOW')} className="btn-secondary">Mark no-show</button></div>}
      {a.status === 'CONFIRMED' && !canUpdate && <p className="mt-5 text-sm text-slate-500">Completion and no-show actions become available after the scheduled appointment time.</p>}
    </section>
  </div>
}
