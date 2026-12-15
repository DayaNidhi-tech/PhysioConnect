import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { adminApi, catalogApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

export default function AdminDashboardPage() {
  const [state, setState] = useState({ loading: true, error: '', doctors: [], services: [], locations: [], appointments: 0, payments: 0, warnings: [] })
  useEffect(() => {
    let active = true
    const safe = (request, fallback, label) => request
      .then((value) => ({ value, warning: '' }))
      .catch(() => ({ value: fallback, warning: `Could not load ${label}.` }))
    Promise.all([
      safe(adminApi.doctors(), [], 'doctors'),
      safe(catalogApi.services(), [], 'services'),
      safe(adminApi.locations(), [], 'locations'),
      safe(adminApi.appointments({ size: 1 }), { totalElements: 0 }, 'appointments'),
      safe(adminApi.payments({ size: 1 }), { totalElements: 0 }, 'payments'),
    ]).then(([doctors, services, locations, appointments, payments]) => {
      if (!active) return
      setState({
        loading: false, error: '', doctors: doctors.value, services: services.value,
        locations: locations.value, appointments: appointments.value.totalElements || 0,
        payments: payments.value.totalElements || 0,
        warnings: [doctors, services, locations, appointments, payments].map((item) => item.warning).filter(Boolean),
      })
    }).catch((err) => {
      if (active) setState((old) => ({ ...old, loading: false, error: errorMessage(err) }))
    })
    return () => { active = false }
  }, [])
  if (state.loading) return <Loading label="Loading administration workspace..." />
  const activeDoctors = state.doctors.filter((doctor) => doctor.user.active).length
  const cards = [
    ['Active doctors', activeDoctors, '/admin/doctors'], ['Appointments', state.appointments, '/admin/appointments'],
    ['Payment records', state.payments, '/admin/payments'], ['Services', state.services.length, '/admin/services'],
    ['Service locations', state.locations.length, '/admin/locations'],
  ]
  return <div><section className="rounded-3xl bg-ink px-6 py-8 text-white"><p className="font-semibold text-brand-100">ADMINISTRATION</p><h1 className="mt-2 text-3xl font-bold text-white">PhysioConnect operations</h1><p className="mt-2 text-slate-200">Manage clinicians, bookings, payments, services, and service locations.</p></section><ErrorNotice message={state.error || state.warnings.join(' ')} /><div className="mt-7 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">{cards.map(([label, value, route]) => <Link className="card transition hover:border-brand-200" to={route} key={label}><p className="text-sm font-semibold text-slate-500">{label}</p><p className="mt-2 text-3xl font-bold">{value}</p><p className="mt-2 text-sm font-semibold text-brand-700">Manage →</p></Link>)}</div></div>
}