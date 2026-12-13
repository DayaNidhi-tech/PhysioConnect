import { useEffect,useMemo,useState } from 'react'
import { Link } from 'react-router-dom'
import { appointmentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice,Loading } from '../components/PageState'
function isoDate(date){return [date.getFullYear(),String(date.getMonth()+1).padStart(2,'0'),String(date.getDate()).padStart(2,'0')].join('-')}
export default function DoctorCalendarPage(){
 const [month,setMonth]=useState(()=>new Date(new Date().getFullYear(),new Date().getMonth(),1))
 const [selected,setSelected]=useState(isoDate(new Date()))
 const [state,setState]=useState({loading:true,error:'',appointments:[]})
 const fromDate=isoDate(month);const toDate=isoDate(new Date(month.getFullYear(),month.getMonth()+1,0))
 useEffect(()=>{setState(o=>({...o,loading:true,error:''}));appointmentApi.doctorMine({fromDate,toDate,page:0,size:200,sort:'slot.slotDate,asc'}).then(page=>setState({loading:false,error:'',appointments:page.content||[]})).catch(e=>setState({loading:false,error:errorMessage(e),appointments:[]}))},[fromDate,toDate])
 const grouped=useMemo(()=>state.appointments.reduce((map,a)=>{(map[a.slotDate]??=[]).push(a);return map},{}),[state.appointments])
 const firstDay=month.getDay(),days=new Date(month.getFullYear(),month.getMonth()+1,0).getDate()
 const cells=[...Array(firstDay).fill(null),...Array.from({length:days},(_,i)=>i+1)]
 const selectedAppointments=grouped[selected]||[]
 return <div><div className="flex flex-wrap items-end justify-between gap-3"><div><p className="font-semibold text-brand-700">DOCTOR WORKSPACE</p><h1 className="mt-1 text-3xl font-bold">Appointment calendar</h1></div><div className="flex gap-2"><button className="btn-secondary" onClick={()=>setMonth(new Date(month.getFullYear(),month.getMonth()-1,1))}>Previous</button><button className="btn-secondary" onClick={()=>{const now=new Date();setMonth(new Date(now.getFullYear(),now.getMonth(),1));setSelected(isoDate(now))}}>Today</button><button className="btn-secondary" onClick={()=>setMonth(new Date(month.getFullYear(),month.getMonth()+1,1))}>Next</button></div></div>
 <h2 className="mt-6 text-xl font-bold">{month.toLocaleDateString(undefined,{month:'long',year:'numeric'})}</h2><ErrorNotice message={state.error}/>
 {state.loading?<Loading label="Loading calendar appointments..."/>:<div className="mt-4 grid gap-5 lg:grid-cols-[1fr_320px]"><section className="card"><div className="grid grid-cols-7 gap-1 text-center text-xs font-bold uppercase text-slate-400">{['Sun','Mon','Tue','Wed','Thu','Fri','Sat'].map(d=><div key={d} className="py-2">{d}</div>)}</div><div className="grid grid-cols-7 gap-1">{cells.map((day,index)=>{if(!day)return <div key={'blank'+index} className="min-h-20 rounded-lg bg-slate-50/60"/>;const date=isoDate(new Date(month.getFullYear(),month.getMonth(),day));const count=grouped[date]?.length||0;return <button key={date} onClick={()=>setSelected(date)} className={`min-h-20 rounded-lg border p-2 text-left transition ${selected===date?'border-brand-500 bg-brand-50':'border-slate-100 hover:bg-slate-50'}`}><span className="text-sm font-semibold">{day}</span>{count>0&&<span className="mt-2 block rounded-full bg-brand-600 px-2 py-1 text-center text-xs font-bold text-white">{count} appt{count>1?'s':''}</span>}</button>})}</div></section><aside className="card h-fit"><h2 className="font-bold">{new Date(selected+'T00:00:00').toLocaleDateString(undefined,{weekday:'long',day:'numeric',month:'long'})}</h2>{selectedAppointments.length?<div className="mt-4 space-y-3">{selectedAppointments.map(a=><Link key={a.appointmentId} to={`/doctor/appointments/${a.appointmentId}`} className="block rounded-xl bg-slate-50 p-3 hover:bg-brand-50"><p className="font-bold">{a.startTime?.slice(0,5)} · {a.patientName}</p><p className="mt-1 text-sm text-slate-500">{a.serviceName} · {a.locationName}</p><p className="mt-2 text-xs font-bold text-brand-700">{a.status.replaceAll('_',' ')}</p></Link>)}</div>:<p className="mt-3 text-sm text-slate-500">No appointments scheduled for this day.</p>}</aside></div>}
 </div>
}
