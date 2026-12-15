import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { catalogApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

export default function DoctorsPage() {
  const [catalog, setCatalog] = useState({ services: [], locations: [], doctors: [] })
  const [filters, setFilters] = useState({ serviceId: '', locationId: '' })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const catalogRequest = useRef(0)
  const doctorsRequest = useRef(0)

  useEffect(() => {
    let active = true
    const requestId = ++catalogRequest.current
    Promise.all([catalogApi.services(), catalogApi.locations()])
      .then(([services, locations]) => {
        if (active && requestId === catalogRequest.current) {
          setCatalog((previous) => ({ ...previous, services, locations }))
        }
      })
      .catch((err) => {
        if (active && requestId === catalogRequest.current) setError(errorMessage(err))
      })
    return () => { active = false; catalogRequest.current++ }
  }, [])

  useEffect(() => {
    let active = true
    const requestId = ++doctorsRequest.current
    const params = {}
    if (filters.serviceId) params.serviceId = filters.serviceId
    if (filters.locationId) params.locationId = filters.locationId

    setLoading(true)
    setError('')
    catalogApi.doctors(params)
      .then((doctors) => {
        if (active && requestId === doctorsRequest.current) {
          setCatalog((previous) => ({ ...previous, doctors }))
        }
      })
      .catch((err) => {
        if (active && requestId === doctorsRequest.current) setError(errorMessage(err))
      })
      .finally(() => {
        if (active && requestId === doctorsRequest.current) setLoading(false)
      })
    return () => { active = false }
  }, [filters])

  return <div><div className="mb-7"><p className="font-semibold text-brand-700">FIND THE RIGHT CARE</p><h1 className="mt-1 text-3xl font-bold">Physiotherapists near you</h1><p className="mt-2 text-slate-500">Choose a service and location to view available specialists.</p></div><div className="card mb-7 grid gap-4 md:grid-cols-2"><label><span className="label">Physiotherapy service</span><select className="field" value={filters.serviceId} onChange={(e) => setFilters({ ...filters, serviceId: e.target.value })}><option value="">All services</option>{catalog.services.map((service) => <option key={service.id} value={service.id}>{service.name}</option>)}</select></label><label><span className="label">Service location</span><select className="field" value={filters.locationId} onChange={(e) => setFilters({ ...filters, locationId: e.target.value })}><option value="">All locations</option>{catalog.locations.map((location) => <option key={location.id} value={location.id}>{location.name}, {location.city}</option>)}</select></label></div><ErrorNotice message={error} />{loading ? <Loading label="Finding physiotherapists..." /> : catalog.doctors.length === 0 ? <EmptyState title="No doctors found" message="Try changing your selected service or location." /> : <div className="grid gap-5 md:grid-cols-2">{catalog.doctors.map((doctor) => <article key={doctor.id} className="card flex flex-col justify-between"><div><div className="flex items-start justify-between gap-4"><div><h2 className="text-xl font-bold">{doctor.fullName}</h2><p className="mt-1 text-sm font-semibold text-brand-700">{doctor.specialization}</p></div><span className="rounded-full bg-amber-50 px-3 py-1 text-sm font-semibold text-amber-700">★ {doctor.averageRating ?? '0.0'}</span></div><p className="mt-4 text-sm text-slate-500">{doctor.qualification} · {doctor.experienceYears} years experience</p><p className="mt-3 line-clamp-2 text-sm leading-6 text-slate-600">{doctor.bio || 'Dedicated physiotherapy care tailored to your recovery goals.'}</p></div><div className="mt-5 flex items-center justify-between border-t pt-4"><span className="font-semibold text-ink">₹{doctor.consultationFee}</span><Link className="btn-secondary" to={`/doctors/${doctor.id}?serviceId=${filters.serviceId}&locationId=${filters.locationId}`}>View profile</Link></div></article>)}</div>}</div>
}
