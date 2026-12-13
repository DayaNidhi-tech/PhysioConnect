import { useEffect,useState } from 'react'
import { Link } from 'react-router-dom'
import { paymentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState,ErrorNotice,Loading } from '../components/PageState'
export default function PatientPaymentsPage(){
 async function downloadInvoice(id){try{const response=await paymentApi.invoice(id);const url=URL.createObjectURL(response.data);const a=document.createElement('a');a.href=url;a.download=`physioconnect-invoice-${id}.pdf`;a.click();URL.revokeObjectURL(url)}catch(error){window.alert(errorMessage(error))}}
 const [state,setState]=useState({loading:true,error:'',page:null})
 useEffect(()=>{paymentApi.mine({page:0,size:20,sort:'createdAt,desc'}).then(page=>setState({loading:false,error:'',page})).catch(e=>setState({loading:false,error:errorMessage(e),page:null}))},[])
 if(state.loading)return <Loading label="Loading your payments..."/>
 return <div><h1 className="text-3xl font-bold">Payment history</h1><p className="mt-2 text-sm text-slate-500">View payments associated with your appointments.</p><ErrorNotice message={state.error}/>{state.page?.content?.length?<div className="mt-6 space-y-3">{state.page.content.map(p=><Link to={`/appointments/${p.appointmentId}`} key={p.paymentId} className="card block hover:border-brand-200"><div className="flex flex-wrap justify-between gap-3"><div><p className="text-xs font-bold text-brand-700">{p.appointmentReferenceNo}</p><h2 className="mt-1 font-bold">{p.doctorName}</h2><p className="mt-1 text-sm text-slate-500">{p.paymentMethod.replaceAll('_',' ')}</p></div><div className="text-right"><p className="font-bold">₹{p.amount}</p><p className="text-xs font-bold text-brand-700">{p.status}</p></div></div><div className="mt-3 border-t pt-3">{p.status==='SUCCESS'&&<button onClick={(e)=>{e.preventDefault();downloadInvoice(p.paymentId)}} className="text-sm font-semibold text-brand-700">Download invoice PDF</button>}</div></Link>)}</div>:<div className="mt-6"><EmptyState title="No payment history yet" message="Payments for your appointments will appear here."/></div>}</div>
}
