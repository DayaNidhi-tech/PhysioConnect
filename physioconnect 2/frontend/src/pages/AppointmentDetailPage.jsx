import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { appointmentApi, catalogApi, reviewApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'
import PaymentPanel from '../components/PaymentPanel'

const localDate = () => {
  const now = new Date()
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}
const scheduledAt = (appointment) => new Date(`${appointment.slotDate}T${appointment.startTime}`)

export default function AppointmentDetailPage() {
  const { appointmentId } = useParams()
  const navigate = useNavigate()
  const slotRequest = useRef(0)
  const loadRequest = useRef(0)
  const [state, setState] = useState({
    loading: true, error: '', appointment: null, cancelling: false,
    rescheduleOpen: false, date: '', slots: [], selectedSlot: '', loadingSlots: false, rescheduling: false, review: null, reviewLoading: false, reviewRating: 5, reviewComment: '', reviewSaving: false,
  })
  const load = async () => {
    const requestId = ++loadRequest.current
    try {
      const appointment = await appointmentApi.get(appointmentId)
      if (requestId !== loadRequest.current) return
      let review = null
      if (appointment.status === 'COMPLETED') {
        setState((previous) => ({ ...previous, reviewLoading: true }))
        try {
          review = await reviewApi.mineForAppointment(appointmentId)
          if (requestId !== loadRequest.current) return
        } catch {
          // Review loading must not prevent the appointment details from rendering.
          review = null
        }
      }
      if (requestId === loadRequest.current) setState((previous) => ({ ...previous, loading: false, appointment, review, reviewLoading: false, error: '' }))
    } catch (err) {
      if (requestId === loadRequest.current) setState((previous) => ({ ...previous, loading: false, error: errorMessage(err) }))
    }
  }
  useEffect(() => { load(); return () => { slotRequest.current++; loadRequest.current++ } }, [appointmentId])

  async function cancel() {
    if (!window.confirm('Cancel this appointment?')) return
    setState((previous) => ({ ...previous, cancelling: true, error: '' }))
    try { await appointmentApi.cancel(appointmentId); navigate('/appointments') }
    catch (err) { setState((previous) => ({ ...previous, cancelling: false, error: errorMessage(err) })) }
  }

  async function findSlots(date) {
    const requestId = ++slotRequest.current
    setState((previous) => ({ ...previous, date, slots: [], selectedSlot: '', loadingSlots: true, error: '' }))
    try {
      const slots = await catalogApi.slots(state.appointment.doctorId, {
        date, locationId: state.appointment.locationId,
      })
      if (requestId === slotRequest.current) setState((previous) => ({ ...previous, slots, loadingSlots: false }))
    } catch (err) {
      if (requestId === slotRequest.current) setState((previous) => ({ ...previous, loadingSlots: false, error: errorMessage(err) }))
    }
  }

  async function submitReview(event) {
    event.preventDefault()
    setState((previous) => ({ ...previous, reviewSaving: true, error: '' }))
    try {
      const review = await reviewApi.createForAppointment(appointmentId, { rating: Number(state.reviewRating), comment: state.reviewComment })
      setState((previous) => ({ ...previous, review, reviewSaving: false }))
    } catch (err) {
      setState((previous) => ({ ...previous, reviewSaving: false, error: errorMessage(err) }))
    }
  }

  async function reschedule() {
    if (!state.selectedSlot) return
    setState((previous) => ({ ...previous, rescheduling: true, error: '' }))
    try {
      await appointmentApi.reschedule(appointmentId, Number(state.selectedSlot))
      setState((previous) => ({ ...previous, rescheduleOpen: false, selectedSlot: '', slots: [], rescheduling: false }))
      await load()
    } catch (err) {
      setState((previous) => ({ ...previous, rescheduling: false, error: errorMessage(err) }))
    }
  }

  if (state.loading) return <Loading label="Loading appointment..." />
  if (state.error && !state.appointment) return <ErrorNotice message={state.error} />
  const appointment = state.appointment
  const canCancel = ['PENDING_PAYMENT', 'CONFIRMED'].includes(appointment.status)
    && scheduledAt(appointment) > new Date(Date.now() + 4 * 60 * 60 * 1000)
  const canReschedule = canCancel && (appointment.rescheduleCount || 0) < 2
  const holdExpired = appointment.status === 'PENDING_PAYMENT'
    && (!appointment.holdExpiresAt || new Date(appointment.holdExpiresAt) <= new Date())

  return <div className="mx-auto max-w-2xl">
    <Link className="text-sm font-semibold text-brand-700" to="/appointments">← Back to appointments</Link>
    <section className="card mt-4">
      <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-sm font-semibold text-brand-700">{appointment.referenceNo}</p><h1 className="mt-1 text-2xl font-bold">{appointment.serviceName}</h1></div><span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">{appointment.status.replaceAll('_', ' ')}</span></div>
      <dl className="mt-7 grid gap-5 border-t pt-6 sm:grid-cols-2">
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">Physiotherapist</dt><dd className="mt-1 font-semibold">{appointment.doctorName}</dd></div>
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">When</dt><dd className="mt-1 font-semibold">{appointment.slotDate} · {appointment.startTime?.slice(0, 5)}–{appointment.endTime?.slice(0, 5)}</dd></div>
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">Location</dt><dd className="mt-1 font-semibold">{appointment.locationName}</dd></div>
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-slate-400">Amount</dt><dd className="mt-1 font-semibold">₹{appointment.amount}</dd></div>
      </dl>
      {appointment.reasonForVisit && <div className="mt-6 border-t pt-5"><h2 className="text-sm font-bold">Reason for visit</h2><p className="mt-2 text-sm text-slate-600">{appointment.reasonForVisit}</p></div>}
      {appointment.medicalHistoryNotes && <div className="mt-5 rounded-xl bg-amber-50 p-4"><h2 className="text-sm font-bold text-amber-900">Medical history notes</h2><p className="mt-2 whitespace-pre-wrap text-sm text-amber-950">{appointment.medicalHistoryNotes}</p></div>}
      {canReschedule && <div className="mt-6 border-t pt-5"><p className="text-sm text-slate-500">Reschedules remaining: {2 - (appointment.rescheduleCount || 0)}</p><button onClick={() => { setState((previous) => ({ ...previous, rescheduleOpen: !previous.rescheduleOpen, date: appointment.slotDate })); if (!state.rescheduleOpen) findSlots(appointment.slotDate) }} className="btn-secondary mt-3">{state.rescheduleOpen ? 'Close rescheduling' : 'Reschedule appointment'}</button></div>}
      {state.rescheduleOpen && <div className="mt-5 rounded-2xl border border-slate-200 p-4"><h2 className="font-bold">Choose a new date and time</h2><label className="mt-4 block"><span className="label">New appointment date</span><input className="field" type="date" min={localDate()} value={state.date} onChange={(event) => findSlots(event.target.value)} /></label><div className="mt-4"><p className="label">Available times</p>{state.loadingSlots ? <p className="mt-2 text-sm text-slate-500">Loading available times...</p> : state.slots.length ? <div className="mt-2 flex flex-wrap gap-2">{state.slots.filter((slot) => slot.id !== appointment.slotId).map((slot) => <button type="button" key={slot.id} onClick={() => setState((previous) => ({ ...previous, selectedSlot: String(slot.id) }))} className={`rounded-xl border px-4 py-2 text-sm font-semibold ${state.selectedSlot === String(slot.id) ? 'border-brand-600 bg-brand-600 text-white' : 'border-slate-200 bg-white text-slate-600'}`}>{slot.startTime?.slice(0, 5)}</button>)}</div> : <p className="mt-2 text-sm text-slate-500">No available slots on this date.</p>}</div><button disabled={!state.selectedSlot || state.rescheduling || state.loadingSlots} onClick={reschedule} className="btn-primary mt-5">{state.rescheduling ? 'Updating...' : 'Confirm new time'}</button></div>}
      <ErrorNotice message={state.error} />
      {appointment.status === 'COMPLETED' && <div className="mt-6 border-t pt-5"><h2 className="font-bold">Your review</h2>{state.reviewLoading ? <p className="mt-2 text-sm text-slate-500">Loading review...</p> : state.review ? <div className="mt-3 rounded-xl bg-slate-50 p-4"><p className="font-semibold text-amber-700">{'★'.repeat(state.review.rating)}{'☆'.repeat(5 - state.review.rating)}</p>{state.review.comment && <p className="mt-2 text-sm text-slate-600">{state.review.comment}</p>}<p className="mt-2 text-xs text-slate-400">Submitted {new Date(state.review.createdAt).toLocaleDateString()}</p></div> : <form onSubmit={submitReview} className="mt-3 space-y-3"><label className="block"><span className="label">Rating</span><select className="field" value={state.reviewRating} onChange={(event) => setState((previous) => ({ ...previous, reviewRating: event.target.value }))}>{[5,4,3,2,1].map((rating) => <option key={rating} value={rating}>{rating} / 5 stars</option>)}</select></label><label className="block"><span className="label">Comment (optional)</span><textarea className="field min-h-24" maxLength="3000" value={state.reviewComment} onChange={(event) => setState((previous) => ({ ...previous, reviewComment: event.target.value }))} /></label><button disabled={state.reviewSaving} className="btn-primary">{state.reviewSaving ? 'Submitting...' : 'Submit review'}</button></form>}</div>}
      {appointment.status === 'PENDING_PAYMENT' && !holdExpired && <div className="mt-6 border-t pt-5"><PaymentPanel appointment={appointment} onComplete={load} /></div>}
      {appointment.status === 'PENDING_PAYMENT' && holdExpired && <p className="mt-6 rounded-xl bg-amber-50 p-3 text-sm text-amber-900">Your temporary booking hold has expired. Please contact the clinic or book an available slot again.</p>}
      {canCancel && <button disabled={state.cancelling} onClick={cancel} className="btn-danger mt-7">{state.cancelling ? 'Cancelling...' : 'Cancel appointment'}</button>}
    </section>
  </div>
}