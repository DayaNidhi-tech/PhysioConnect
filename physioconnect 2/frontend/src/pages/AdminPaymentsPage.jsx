import { useEffect, useState } from 'react'
import { adminApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'

const statuses = ['', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED']

export default function AdminPaymentsPage() {
  const [state, setState] = useState({ loading: true, error: '', payments: [], status: '', settling: null })
  const load = async (status = state.status) => {
    setState((old) => ({ ...old, loading: true, error: '' }))
    try {
      const page = await adminApi.payments({ status: status || undefined, size: 50, sort: 'createdAt,desc' })
      setState((old) => ({ ...old, loading: false, payments: page.content || [] }))
    } catch (error) {
      setState((old) => ({ ...old, loading: false, error: errorMessage(error) }))
    }
  }
  useEffect(() => { load('') }, [])
  async function settle(paymentId) {
    setState((old) => ({ ...old, settling: paymentId, error: '' }))
    try { await adminApi.settlePayment(paymentId); await load() }
    catch (error) { setState((old) => ({ ...old, error: errorMessage(error) })) }
    finally { setState((old) => ({ ...old, settling: null })) }
  }
  return <div className="space-y-6">
    <div className="flex flex-wrap items-end justify-between gap-3"><div><p className="font-semibold text-brand-700">ADMINISTRATION</p><h1 className="mt-1 text-3xl font-bold">Payment records</h1><p className="mt-2 text-sm text-slate-500">Track online payments and settle pay-at-clinic collections.</p></div>
      <select className="field max-w-xs" value={state.status} onChange={(e) => { setState((old) => ({ ...old, status: e.target.value })); load(e.target.value) }}>{statuses.map((s) => <option key={s} value={s}>{s || 'All statuses'}</option>)}</select>
    </div>
    <ErrorNotice message={state.error} />
    {state.loading ? <Loading label="Loading payment records..." /> : !state.payments.length ? <EmptyState title="No payment records" message="Payments matching this filter will appear here." /> :
      <div className="overflow-x-auto rounded-2xl border border-slate-100 bg-white"><table className="w-full min-w-[850px] text-left text-sm"><thead className="bg-slate-50 text-xs uppercase text-slate-500"><tr><th className="p-4">Patient / Appointment</th><th className="p-4">Method</th><th className="p-4">Amount</th><th className="p-4">Status</th><th className="p-4">Action</th></tr></thead><tbody className="divide-y divide-slate-100">{state.payments.map((p) => <tr key={p.paymentId}><td className="p-4"><p className="font-semibold">{p.patientName}</p><p className="mt-1 text-xs text-slate-500">{p.appointmentReferenceNo} · {p.appointmentDate} {p.appointmentStartTime?.slice(0, 5)}</p></td><td className="p-4">{p.paymentMethod === 'PAY_AT_CLINIC' ? 'Pay at clinic' : 'Razorpay'}</td><td className="p-4 font-semibold">₹{p.amount}</td><td className="p-4">{p.paymentStatus}</td><td className="p-4">{p.paymentMethod === 'PAY_AT_CLINIC' && p.paymentStatus === 'PENDING' ? <button disabled={state.settling === p.paymentId} onClick={() => settle(p.paymentId)} className="btn-primary">{state.settling === p.paymentId ? 'Settling...' : 'Mark collected'}</button> : <span className="text-slate-400">—</span>}</td></tr>)}</tbody></table></div>}
  </div>
}