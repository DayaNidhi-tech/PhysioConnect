import { useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { catalogApi, reviewApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

export default function DoctorProfilePage() {
  const { doctorId } = useParams(); const [params] = useSearchParams(); const [state, setState] = useState({ loading: true, error: '', doctor: null, services: [], locations: [], reviews: [] })
  useEffect(() => {
    Promise.all([
      catalogApi.doctor(doctorId),
      catalogApi.services(),
      catalogApi.locations(),
      reviewApi.doctorReviews(doctorId, { size: 8, sort: 'createdAt,desc' }).catch(() => ({ content: [] })),
    ]).then(([doctor, services, locations, reviewPage]) => {
      setState({ loading: false, error: '', doctor, services, locations, reviews: reviewPage.content || [] })
    }).catch((err) => setState((old) => ({ ...old, loading: false, error: errorMessage(err) })))
  }, [doctorId])
  if (state.loading) return <Loading label="Loading doctor profile..." />
  if (state.error) return <ErrorNotice message={state.error} />
  const { doctor, services, locations, reviews } = state; const serviceNames = services.filter((item) => doctor.serviceIds.includes(item.id)).map((item) => item.name); const locationNames = locations.filter((item) => doctor.locationIds.includes(item.id)).map((item) => `${item.name}, ${item.city}`); const bookingQuery = new URLSearchParams(); if (params.get('serviceId')) bookingQuery.set('serviceId', params.get('serviceId')); if (params.get('locationId')) bookingQuery.set('locationId', params.get('locationId'))
  return <div className="grid gap-6 lg:grid-cols-[1fr_340px]"><section className="card"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="font-semibold text-brand-700">PHYSIOTHERAPIST</p><h1 className="mt-1 text-3xl font-bold">{doctor.fullName}</h1><p className="mt-2 font-medium text-slate-600">{doctor.specialization} · {doctor.qualification}</p></div><span className="rounded-full bg-amber-50 px-3 py-1 text-sm font-semibold text-amber-700">★ {doctor.averageRating ?? '0.0'}</span></div><p className="mt-7 leading-7 text-slate-600">{doctor.bio || 'A committed physiotherapist focused on thoughtful, evidence-based recovery support.'}</p><div className="mt-8 grid gap-5 border-t pt-6 sm:grid-cols-2"><div><h2 className="font-bold">Services offered</h2><ul className="mt-3 space-y-2 text-sm text-slate-600">{serviceNames.map((name) => <li key={name}>• {name}</li>)}</ul></div><div><h2 className="font-bold">Available locations</h2><ul className="mt-3 space-y-2 text-sm text-slate-600">{locationNames.map((name) => <li key={name}>• {name}</li>)}</ul></div></div><div className="mt-8 border-t pt-6"><h2 className="font-bold">Patient reviews</h2>{reviews.length ? <div className="mt-3 space-y-3">{reviews.map((review) => <article key={review.reviewId} className="rounded-xl bg-slate-50 p-3"><p className="font-semibold text-amber-700">{'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)}</p>{review.comment && <p className="mt-2 text-sm text-slate-600">{review.comment}</p>}<p className="mt-2 text-xs text-slate-400">{new Date(review.createdAt).toLocaleDateString()}</p></article>)}</div> : <p className="mt-3 text-sm text-slate-500">No reviews yet.</p>}</div></section><aside className="card h-fit"><p className="text-sm font-semibold text-brand-700">CONSULTATION</p><p className="mt-2 text-3xl font-bold">₹{doctor.consultationFee}</p><p className="mt-1 text-sm text-slate-500">{doctor.experienceYears} years of experience</p><Link className="btn-primary mt-6 w-full" to={`/book/${doctor.id}?${bookingQuery.toString()}`}>Book appointment</Link></aside></div>
}
