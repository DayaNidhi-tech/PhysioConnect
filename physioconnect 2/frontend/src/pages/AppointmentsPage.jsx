import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

export default function AppointmentsPage() {
  const [state, setState] = useState({ loading: true, error: '', appointments: [] })
  useEffect(() => { appointmentApi.mine({ size: 50, sort: 'createdAt,desc' }).then((page) => setState({ loading: false, error: '', appointments: page.content || [] })).catch((err) => setState({ loading: false, error: errorMessage(err), appointments: [] })) }, [])
  return <div><div className="mb-7"><p className="font-semibold text-brand-700">YOUR CARE</p><h1 className="mt-1 text-3xl font-bold">Appointment history</h1></div>{state.loading ? <Loading label="Loading appointments..." /> : <><ErrorNotice message={state.error} />{!state.error && (!state.appointments.length ? <EmptyState title="No appointments yet" message="Your confirmed and previous appointments will appear here." /> : <div className="space-y-4">{state.appointments.map((appointment) => <Link key={appointment.appointmentId} to={`/appointments/${appointment.appointmentId}`} className="card flex flex-col gap-4 transition hover:border-brand-200 sm:flex-row sm:items-center sm:justify-between"><div><p className="text-sm font-semibold text-brand-700">{appointment.slotDate} · {appointment.startTime?.slice(0, 5)}</p><h2 className="mt-1 text-lg font-bold">{appointment.serviceName} with {appointment.doctorName}</h2><p className="mt-1 text-sm text-slate-500">{appointment.locationName} · {appointment.referenceNo}</p></div><span className="w-fit rounded-full bg-slate-100 px-3 py-1 text-xs font-bold text-slate-600">{appointment.status.replaceAll('_', ' ')}</span></Link>)}</div>)}</>}</div>
}
