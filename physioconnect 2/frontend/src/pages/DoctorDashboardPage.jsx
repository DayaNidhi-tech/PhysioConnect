import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { catalogApi, doctorApi, appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

const hasAppointmentStarted = (appointment) => new Date(\`${appointment.slotDate}T${appointment.startTime}\`) <= new Date()\n\nexport default function DoctorDashboardPage() {
  const [state, setState] = useState({ loading: true, error: '', availability: [], breaks: [], holidays: [], locations: [], appointments: [], updating: null })
  const load = async () => {
    try {
      const [availability, breaks, holidays, locations, page] = await Promise.all([
        doctorApi.availability(), doctorApi.breaks(), doctorApi.holidays(), catalogApi.locations(),
        doctorApi.appointments({ size: 50, sort: 'createdAt,desc' }),
      ])
      setState((old) => ({ ...old, loading: false, error: '', availability, breaks, holidays, locations, appointments: page.content || [] }))
    } catch (err) { setState((old) => ({ ...old, loading: false, error: errorMessage(err) })) }
  }
  useEffect(() => { load() }, [])
  async function updateStatus(id, status) {
    setState((old) => ({ ...old, updating: id, error: '' }))
    try { await appointmentApi.updateStatus(id, status); await load() }
    catch (err) { setState((old) => ({ ...old, error: errorMessage(err) })) }
    finally { setState((old) => ({ ...old, updating: null })) }
  }
  if (state.loading) return <Loading label="Loading your clinical workspace..." />
  const supportedLocationIds = [...new Set(state.availability.map((entry) => entry.locationId))]
  const supportedLocations = state.locations.filter((location) => supportedLocationIds.includes(location.id))
  return <div className="space-y-7">
    <section className="rounded-3xl bg-brand-600 px-6 py-8 text-white"><p className="font-semibold text-brand-100">DOCTOR WORKSPACE</p><h1 className="mt-2 text-3xl font-bold text-white">Your clinical workspace</h1><p className="mt-2 text-brand-50">Review assigned appointments and keep your schedule up to date.</p><Link className="btn mt-6 bg-white text-brand-700 hover:bg-brand-50" to="/doctor/schedule">Manage schedule</Link></section>
    <ErrorNotice message={state.error} />
    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">{[['Appointments', state.appointments.length], ['Weekly availability', state.availability.length], ['Break periods', state.breaks.length], ['Future leave dates', state.holidays.length]].map(([label, value]) => <article className="card" key={label}><p className="text-sm font-semibold text-slate-500">{label}</p><p className="mt-2 text-3xl font-bold">{value}</p></article>)}</div>
    <section className="space-y-4"><div><h2 className="text-xl font-bold">Assigned appointments</h2><p className="mt-1 text-sm text-slate-500">Patient and medical-history details are visible only to the assigned doctor and authorized administrators.</p></div>
      {!state.appointments.length ? <EmptyState title="No assigned appointments" message="Appointments assigned to you will appear here." /> : state.appointments.map((a) => <article className="card" key={a.appointmentId}>
        <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-xs font-bold uppercase text-brand-700">{a.referenceNo}</p><h3 className="mt-1 text-lg font-bold">{a.patientName}</h3><p className="mt-1 text-sm text-slate-500">{a.serviceName} · {a.slotDate} · {a.startTime?.slice(0, 5)}–{a.endTime?.slice(0, 5)}</p><p className="mt-1 text-sm text-slate-500">{a.locationName} · {a.patientPhone || 'No phone provided'}</p></div><span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-bold">{a.status.replaceAll('_', ' ')}</span></div>
        {a.reasonForVisit && <p className="mt-4 text-sm"><strong>Reason for visit:</strong> {a.reasonForVisit}</p>}
        {a.medicalHistoryNotes && <div className="mt-3 rounded-xl bg-amber-50 p-3"><p className="text-xs font-bold uppercase text-amber-800">Medical history notes</p><p className="mt-1 whitespace-pre-wrap text-sm text-amber-950">{a.medicalHistoryNotes}</p></div>}
        {a.status === 'CONFIRMED' && hasAppointmentStarted(a) && <div className="mt-4 flex flex-wrap gap-2"><button disabled={state.updating === a.appointmentId} onClick={() => updateStatus(a.appointmentId, 'COMPLETED')} className="btn-primary">Mark completed</button><button disabled={state.updating === a.appointmentId} onClick={() => updateStatus(a.appointmentId, 'NO_SHOW')} className="btn border border-slate-200 bg-white text-slate-700">Mark no-show</button></div>}
      </article>)}
    </section>
    <section className="card"><h2 className="text-xl font-bold">Supported service locations</h2>{supportedLocations.length ? <div className="mt-4 flex flex-wrap gap-2">{supportedLocations.map((location) => <span key={location.id} className="rounded-full bg-brand-50 px-3 py-2 text-sm font-semibold text-brand-700">{location.name}, {location.city}</span>)}</div> : <p className="mt-3 text-sm text-slate-500">Configure weekly availability to display your supported locations.</p>}</section>
  </div>
}