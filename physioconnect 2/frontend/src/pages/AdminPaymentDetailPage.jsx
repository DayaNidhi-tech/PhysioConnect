import { useEffect,useState } from 'react'
import { Link,useParams } from 'react-router-dom'
import { paymentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice,Loading } from '../components/PageState'
export default function AdminPaymentDetailPage(){
 const {paymentId}=useParams(); const [state,setState]=useState({loading:true,error:'',payment:null,saving:false})
 const load=()=>paymentApi.get(paymentId).then(payment=>setState(o=>({...o,loading:false,payment}))).catch(e=>setState(o=>({...o,loading:false,error:errorMessage(e)})))
 useEffect(()=>{load()},[paymentId])
 async function settle(){setState(o=>({...o,saving:true,error:''}));try{const payment=await paymentApi.markPayAtClinicPaid(paymentId);setState(o=>({...o,saving:false,payment}))}catch(e){setState(o=>({...o,saving:false,error:errorMessage(e)}))}}
 if(state.loading)return <Loading label="Loading payment..."/>
 if(!state.payment)return <><ErrorNotice message={state.error}/><Link to="/admin/payments">Back to payments</Link></>
 const p=state.payment
 return <div className="mx-auto max-w-2xl"><Link className="text-sm font-semibold text-brand-700" to="/admin/payments">← Back to payments</Link><section className="card mt-4"><p className="text-xs font-bold text-brand-700">{p.appointmentReferenceNo}</p><h1 className="mt-1 text-2xl font-bold">Payment #{p.paymentId}</h1><p className="mt-2 text-3xl font-bold">₹{p.amount}</p><dl className="mt-6 grid gap-4 border-t pt-5 sm:grid-cols-2"><div><dt className="text-xs uppercase text-slate-400">Patient</dt><dd className="mt-1 font-semibold">{p.patientName}</dd></div><div><dt className="text-xs uppercase text-slate-400">Doctor</dt><dd className="mt-1 font-semibold">{p.doctorName}</dd></div><div><dt className="text-xs uppercase text-slate-400">Method</dt><dd className="mt-1 font-semibold">{p.paymentMethod.replaceAll('_',' ')}</dd></div><div><dt className="text-xs uppercase text-slate-400">Status</dt><dd className="mt-1 font-semibold">{p.status}</dd></div><div><dt className="text-xs uppercase text-slate-400">Razorpay order</dt><dd className="mt-1 break-all text-sm">{p.razorpayOrderId||'—'}</dd></div><div><dt className="text-xs uppercase text-slate-400">Razorpay payment</dt><dd className="mt-1 break-all text-sm">{p.razorpayPaymentId||'—'}</dd></div></dl><ErrorNotice message={state.error}/>{p.paymentMethod==='PAY_AT_CLINIC'&&p.status==='PENDING'&&<button disabled={state.saving} onClick={settle} className="btn-primary mt-6">{state.saving?'Saving...':'Mark as paid'}</button>}</section></div>
}
