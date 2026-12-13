import { useEffect,useState } from 'react'
import { adminApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState,ErrorNotice,Loading } from '../components/PageState'
export default function AdminUsersPage(){
 const [filters,setFilters]=useState({role:'',active:'',search:''})
 const [state,setState]=useState({loading:true,error:'',page:null})
 const load=()=>{setState(o=>({...o,loading:true,error:''}));const params=Object.fromEntries(Object.entries(filters).filter(([,v])=>v!==''));adminApi.users({...params,page:0,size:25,sort:'createdAt,desc'}).then(page=>setState({loading:false,error:'',page})).catch(e=>setState(o=>({...o,loading:false,error:errorMessage(e)})))}
 useEffect(()=>{load()},[])
 const update=(k,v)=>setFilters(o=>({...o,[k]:v}))
 async function toggle(user){try{if(user.active)await adminApi.deactivateUser(user.id);else await adminApi.activateUser(user.id);await load()}catch(e){setState(o=>({...o,error:errorMessage(e)}))}}
 return <div><h1 className="text-3xl font-bold">User management</h1><p className="mt-2 text-sm text-slate-500">Review patient and doctor accounts and manage access.</p>
 <form onSubmit={e=>{e.preventDefault();load()}} className="card mt-6 grid gap-3 sm:grid-cols-3"><label className="text-sm font-semibold">Role<select className="input mt-1 w-full" value={filters.role} onChange={e=>update('role',e.target.value)}><option value="">Patients and doctors</option><option value="PATIENT">Patients</option><option value="DOCTOR">Doctors</option></select></label><label className="text-sm font-semibold">Account status<select className="input mt-1 w-full" value={filters.active} onChange={e=>update('active',e.target.value)}><option value="">All</option><option value="true">Active</option><option value="false">Inactive</option></select></label><label className="text-sm font-semibold">Search<input className="input mt-1 w-full" value={filters.search} onChange={e=>update('search',e.target.value)} placeholder="Name, email or phone"/></label><button className="btn-primary sm:col-span-3">Apply filters</button></form>
 <ErrorNotice message={state.error}/>{state.loading?<Loading label="Loading user accounts..."/>:state.page?.content?.length?<div className="mt-5 space-y-3">{state.page.content.map(u=><article key={u.id} className="card flex flex-wrap items-center justify-between gap-4"><div><h2 className="font-bold">{u.fullName}</h2><p className="text-sm text-slate-500">{u.email} · {u.phone}</p><p className="mt-1 text-xs font-semibold text-brand-700">{u.role} · {u.active?'ACTIVE':'INACTIVE'} · {u.emailVerified?'EMAIL VERIFIED':'EMAIL NOT VERIFIED'}</p></div><button className="btn-secondary" onClick={()=>toggle(u)}>{u.active?'Deactivate':'Activate'}</button></article>)}</div>:<div className="mt-6"><EmptyState title="No users found" message="No accounts match the selected filters."/></div>}</div>
}
