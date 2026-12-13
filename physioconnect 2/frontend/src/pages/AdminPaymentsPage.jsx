import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { paymentApi, adminApi, catalogApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState, ErrorNotice, Loading } from '../components/PageState'
const statuses = ['', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED']
const methods = ['', 'RAZORPAY', 'PAY_AT_CLINIC']
export default function AdminPaymentsPage() {
  const [filters,setFilters] = useState({status:'',method:'',fromDate:'',toDate:'',doctorId:'',locationId:''})
 const [catalog,setCatalog]=useState({doctors:[],locations:[]})
  const [state,setState] = useState({loading:true,error:'',page:null})
  const load = () => { setState(o=>({...o,loading:true,error:''})); const params=Object.fromEntries(Object.entries(filters).filter(([,v])=>v)); paymentApi.adminSearch({...params,page:0,size:25,sort:'createdAt,desc'}).then(page=>setState({loading:false,error:'',page})).catch(e=>setState(o=>({...o,loading:false,error:errorMessage(e)}))) }
  useEffect(()=>{load();Promise.all([adminApi.doctors(),catalogApi.locations()]).then(([doctors,locations])=>setCatalog({doctors,locations})).catch(()=>{})},[])
  const update=(key,value)=>setFilters(o=>({...o,[key]:value}))
  return <div><section className="rounded-3xl bg-ink px-6 py-8 text-white"><p className="font-semibold text-brand-100">ADMINISTRATION</p><h1 className="mt-2 text-3xl font-bold">Payment management</h1><p className="mt-2 text-slate-200">Review payment records and clinic settlements.</p></section>
    <form onSubmit={e=>{e.preventDefault();load()}} className="card mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
      <label className="text-sm font-semibold">Status<select className="input mt-1 w-full" value={filters.status} onChange={e=>update('status',e.target.value)}>{statuses.map(s=><option key={s} value={s}>{s||'All statuses'}</option>)}</select></label>
      <label className="text-sm font-semibold">Method<select className="input mt-1 w-full" value={filters.method} onChange={e=>update('method',e.target.value)}>{methods.map(m=><option key={m} value={m}>{m?m.replaceAll('_',' '):'All methods'}</option>)}</select></label>
      <label className="text-sm font-semibold">Doctor<select className="input mt-1 w-full" value={filters.doctorId} onChange={e=>update('doctorId',e.target.value)}><option value="">All doctors</option>{catalog.doctors.map(d=><option key={d.id} value={d.id}>{d.user?.fullName||`Doctor #${d.id}`}</option>)}</select></label><label className="text-sm font-semibold">Location<select className="input mt-1 w-full" value={filters.locationId} onChange={e=>update('locationId',e.target.value)}><option value="">All locations</option>{catalog.locations.map(l=><option key={l.id} value={l.id}>{l.name}, {l.city}</option>)}</select></label><label className="text-sm font-semibold">From<input className="input mt-1 w-full" type="date" value={filters.fromDate} onChange={e=>update('fromDate',e.target.value)}/></label>
      <label className="text-sm font-semibold">To<input className="input mt-1 w-full" type="date" value={filters.toDate} onChange={e=>update('toDate',e.target.value)}/></label>
      <button className="btn-primary self-end">Apply filters</button>
    </form><ErrorNotice message={state.error}/>
    {state.loading?<Loading label="Loading payment records..."/>:state.page?.content?.length?<div className="mt-5 space-y-3"><p className="text-sm text-slate-500">{state.page.totalElements} payment(s)</p>{state.page.content.map(p=><Link key={p.paymentId} to={`/admin/payments/${p.paymentId}`} className="card block hover:border-brand-200"><div className="flex flex-wrap justify-between gap-3"><div><p className="text-xs font-bold text-brand-700">{p.appointmentReferenceNo}</p><h2 className="mt-1 font-bold">{p.patientName}</h2><p className="text-sm text-slate-500">{p.paymentMethod.replaceAll('_',' ')} · {p.doctorName}</p></div><div className="text-right"><p className="font-bold">₹{p.amount}</p><span className="text-xs font-bold text-brand-700">{p.status}</span></div></div><p className="mt-3 border-t pt-3 text-sm font-semibold text-brand-700">View payment →</p></Link>)}</div>:<div className="mt-5"><EmptyState title="No payments found" message="No payment records match these filters."/></div>}
  </div>
}
