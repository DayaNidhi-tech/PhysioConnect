import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'
import { useAuth } from '../context/AuthContext'

export default function DashboardPage() {
  const { user } = useAuth(); const [state, setState] = useState({ loading: true, error: '', appointments: [] })
  useEffect(() => { appointmentApi.mine({ status: 'upcoming', size: 3, sort: 'createdAt,desc' }).then((page) => setState({ loading: false, error: '', appointments: page.content || [] })).catch((err) => setState({ loading: false, error: errorMessage(err), appointments: [] })) }, [])
  return <div><section className="rounded-3xl bg-brand-600 px-6 py-8 text-white md:px-9"><p className="font-semibold text-brand-100">PATIENT DASHBOARD</p><h1 className="mt-2 text-3xl font-bold text-white">Hello, {user?.fullName?.split(' ')[0]}.</h1><p className="mt-2 text-brand-50">Your next step toward better movement starts here.</p><Link className="btn mt-6 bg-white text-brand-700 hover:bg-brand-50" to="/doctors">Book an appointment</Link></section><section className="mt-8"><div className="mb-4 flex items-center justify-between"><h2 className="text-xl font-bold">Upcoming appointments</h2><Link className="text-sm font-semibold text-brand-700" to="/appointments">View all</Link></div>{state.loading ? <Loading /> : <><ErrorNotice message={state.error} />{!state.error && (state.appointments.length ? <div className="grid gap-4 md:grid-cols-3">{state.appointments.map((appointment) => <Link to={`/appointments/${appointment.appointmentId}`} key={appointment.appointmentId} className="card transition hover:-translate-y-0.5"><p className="text-sm font-semibold text-brand-700">{appointment.slotDate}</p><h3 className="mt-2 font-bold">{appointment.doctorName}</h3><p className="mt-1 text-sm text-slate-500">{appointment.serviceName} · {appointment.startTime?.slice(0, 5)}</p><span className="mt-4 inline-block rounded-full bg-brand-50 px-2 py-1 text-xs font-semibold text-brand-700">{appointment.status.replace('_', ' ')}</span></Link>)}</div> : <EmptyState title="No upcoming appointments" message="Find a physiotherapist and book a time that suits you." />)}</>}</section></div>
}
