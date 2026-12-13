import { useEffect,useState } from 'react'
import { Link,useParams } from 'react-router-dom'
import { doctorApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState,ErrorNotice,Loading } from '../components/PageState'
export default function DoctorPatientHistoryPage(){
 const {patientId}=useParams();const [state,setState]=useState({loading:true,error:'',page:null})
 useEffect(()=>{doctorApi.patientHistory(patientId,{page:0,size:50,sort:'slot.slotDate,desc'}).then(page=>setState({loading:false,error:'',page})).catch(e=>setState({loading:false,error:errorMessage(e),page:null}))},[patientId])
 if(state.loading)return <Loading label="Loading patient appointment history..."/>
 const appointments=state.page?.content||[];const patient=appointments[0]
 return <div><Link className="text-sm font-semibold text-brand-700" to="/doctor/patients">← Back to patients</Link><h1 className="mt-3 text-3xl font-bold">{patient?.patientName||'Patient history'}</h1><p className="mt-2 text-sm text-slate-500">Appointment history visible only for your assigned patients.</p><ErrorNotice message={state.error}/>{appointments.length?<div className="mt-6 space-y-3">{appointments.map(a=><Link key={a.appointmentId} to={`/doctor/appointments/${a.appointmentId}`} className="card block hover:border-brand-200"><div className="flex flex-wrap justify-between gap-2"><strong>{a.serviceName}</strong><span className="text-xs font-bold text-brand-700">{a.status.replaceAll('_',' ')}</span></div><p className="mt-2 text-sm text-slate-600">{a.slotDate} · {a.startTime?.slice(0,5)} · {a.locationName}</p><p className="mt-2 text-sm text-brand-700">View clinical notes →</p></Link>)}</div>:<div className="mt-6"><EmptyState title="No appointments found" message="This patient has no appointment history with you."/></div>}</div>
}
