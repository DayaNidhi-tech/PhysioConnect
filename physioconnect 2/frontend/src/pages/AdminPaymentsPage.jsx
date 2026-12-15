import { useEffect, useRef, useState } from 'react'
import { adminApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

const statuses = ['', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED']

export default function AdminPaymentsPage() {
  const requestId = useRef(0)
  const [state, setState] = useState({ loading: true, error: '', payments: [], status: '', page: 0, totalPages: 0, actionId: null })
  const load = async (status = state.status, pageNumber = state.page) => {
    const currentRequest = ++requestId.current
    setState((old) => ({ ...old, loading: true, error: '' }))
    try {
      const page = await adminApi.payments({ status: status || undefined, page: pageNumber, size: 20, sort: 'createdAt,desc' })
      if (currentRequest === requestId.current) setState((old) => ({ ...old, loading: false, payments: page.content || [], page: page.number || 0, totalPages: page.totalPages || 0 }))
    } catch (error) {
      if (currentRequest === requestId.current) setState((old) => ({ ...old, loading: false, error: errorMessage(error) }))
    }
  }
  useEffect(() => { load(''); return () => { requestId.current++ } }, [])
  async function runAction(payment, action) {
    const message = action === 'refund'
      ? 'Initiate a full refund through Razorpay for this cancelled appointment?'
      : 'Mark this completed appointment as paid at the clinic?'
    if (!window.confirm(message)) return
    setState((old) => ({ ...old, actionId: payment.paymentId, error: '' }))
    try {
      if (action === 'refund') await adminApi.refundPayment(payment.paymentId)
      else await adminApi.settlePayment(payment.paymentId)
      await load()
    } catch (error) {
      setState((old) => ({ ...old, error: errorMessage(error) }))
    } finally {
      setState((old) => ({ ...old, actionId: null }))
    }
  }
  return <div className="space-y-6">
    <div className="flex flex-wrap items-end justify-between gap-3"><div><p className="font-semibold text-brand-700">ADMINISTRATION</p><h1 className="mt-1 text-3xl font-bold">Payment records</h1><p className="mt-2 text-sm text-slate-500">Settle completed clinic visits and initiate refunds for cancelled online bookings.</p></div>
      <select className="field max-w-xs" value={state.status} onChange={(e) => { setState((old) => ({ ...old, status: e.target.value, page: 0 })); load(e.target.value, 0) }}>{statuses.map((s) => <option key={s} value={s}>{s || 'All statuses'}</option>)}</select>
    </div>
    <ErrorNotice message={state.error} />
    {state.loading ? <Loading label="Loading payment records..." /> : !state.payments.length ? <EmptyState title="No payment records" message="Payments matching this filter will appear here." /> :
      <div className="overflow-x-auto rounded-2xl border border-slate-100 bg-white"><table className="w-full min-w-[1050px] text-left text-sm"><thead className="bg-slate-50 text-xs uppercase text-slate-500"><tr><th className="p-4">Patient / Appointment</th><th className="p-4">Method</th><th className="p-4">Amount</th><th className="p-4">Appointment</th><th className="p-4">Payment</th><th className="p-4">Action</th></tr></thead><tbody className="divide-y divide-slate-100">{state.payments.map((p) => {
        const clinicDue = p.paymentMethod === 'PAY_AT_CLINIC' && p.paymentStatus === 'PENDING' && p.appointmentStatus === 'COMPLETED'
        const refundDue = p.paymentMethod === 'RAZORPAY' && p.paymentStatus === 'SUCCESS' && p.appointmentStatus === 'CANCELLED'
        return <tr key={p.paymentId}><td className="p-4"><p className="font-semibold">{p.patientName}</p><p className="mt-1 text-xs text-slate-500">{p.appointmentReferenceNo} · {p.appointmentDate} {p.appointmentStartTime?.slice(0, 5)}</p></td><td className="p-4">{p.paymentMethod === 'PAY_AT_CLINIC' ? 'Pay at clinic' : 'Razorpay'}</td><td className="p-4 font-semibold">₹{p.amount}</td><td className="p-4">{p.appointmentStatus?.replaceAll('_', ' ')}</td><td className="p-4"><p>{p.paymentStatus}</p>{p.refundStatus && <p className="mt-1 text-xs text-slate-500">Refund: {p.refundStatus}</p>}</td><td className="p-4">{clinicDue ? <button disabled={state.actionId === p.paymentId} onClick={() => runAction(p, 'settle')} className="btn-primary">{state.actionId === p.paymentId ? 'Saving...' : 'Mark collected'}</button> : refundDue ? <button disabled={state.actionId === p.paymentId} onClick={() => runAction(p, 'refund')} className="btn-primary">{state.actionId === p.paymentId ? 'Processing...' : p.refundId ? 'Refresh refund' : 'Initiate refund'}</button> : <span className="text-slate-400">—</span>}</td></tr>
      })}</tbody></table></div>}
    {!state.loading && state.totalPages > 1 && <div className="flex items-center justify-between gap-3">
      <p className="text-sm text-slate-500">Page {state.page + 1} of {state.totalPages}</p>
      <div className="flex gap-2">
        <button type="button" className="btn-secondary" disabled={state.page <= 0} onClick={() => load(state.status, state.page - 1)}>Previous</button>
        <button type="button" className="btn-secondary" disabled={state.page + 1 >= state.totalPages} onClick={() => load(state.status, state.page + 1)}>Next</button>
      </div>
    </div>}
  </div>
}