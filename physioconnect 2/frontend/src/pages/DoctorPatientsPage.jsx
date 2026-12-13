import { useEffect,useState } from 'react'
import { Link } from 'react-router-dom'
import { doctorApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState,ErrorNotice,Loading } from '../components/PageState'
export default function DoctorPatientsPage(){
 const [state,setState]=useState({loading:true,error:'',page:null})
 useEffect(()=>{doctorApi.patients({page:0,size:25,sort:'user.fullName,asc'}).then(page=>setState({loading:false,error:'',page})).catch(e=>setState({loading:false,error:errorMessage(e),page:null}))},[])
 if(state.loading)return <Loading label="Loading your patients..."/>
 return <div><h1 className="text-3xl font-bold">My patients</h1><p className="mt-2 text-sm text-slate-500">Patients who have appointments assigned to you.</p><ErrorNotice message={state.error}/>{state.page?.content?.length?<div className="mt-6 grid gap-3 sm:grid-cols-2">{state.page.content.map(p=><Link key={p.patientId} to={`/doctor/patients/${p.patientId}`} className="card hover:border-brand-200"><h2 className="font-bold">{p.fullName}</h2><p className="mt-1 text-sm text-slate-500">{p.email}</p><p className="text-sm text-slate-500">{p.phone||'No phone number'}</p><p className="mt-3 text-sm font-semibold text-brand-700">View appointment history →</p></Link>)}</div>:<div className="mt-6"><EmptyState title="No patients yet" message="Your patients will appear here after appointments are assigned to you."/></div>}</div>
}
