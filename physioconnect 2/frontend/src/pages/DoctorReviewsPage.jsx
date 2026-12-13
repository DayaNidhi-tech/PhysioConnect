import { useEffect,useState } from 'react'
import { reviewApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState,ErrorNotice,Loading } from '../components/PageState'
export default function DoctorReviewsPage(){
 const [state,setState]=useState({loading:true,error:'',reviews:[]})
 useEffect(()=>{reviewApi.myReviews({page:0,size:50,sort:'createdAt,desc'}).then(page=>setState({loading:false,error:'',reviews:page.content||[]})).catch(e=>setState({loading:false,error:errorMessage(e),reviews:[]}))},[])
 if(state.loading)return <Loading label="Loading patient feedback..."/>
 return <div><h1 className="text-3xl font-bold">Patient reviews</h1><p className="mt-2 text-sm text-slate-500">Feedback submitted after completed appointments.</p><ErrorNotice message={state.error}/>{state.reviews.length?<div className="mt-6 space-y-3">{state.reviews.map(r=><article key={r.reviewId} className="card"><div className="flex justify-between gap-3"><h2 className="font-bold">{r.patientName}</h2><span className="text-amber-600">{'★'.repeat(r.rating)} ({r.rating}/5)</span></div><p className="mt-3 text-sm text-slate-600">{r.comment||'No written feedback.'}</p><p className="mt-3 text-xs text-slate-400">{r.createdAt?.slice(0,10)}</p></article>)}</div>:<div className="mt-6"><EmptyState title="No reviews yet" message="Patient feedback will appear here after completed appointments."/></div>}</div>
}
