import { useEffect,useState } from 'react'
import { reviewApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { EmptyState,ErrorNotice,Loading } from '../components/PageState'
export default function AdminReviewsPage(){
 const [state,setState]=useState({loading:true,error:'',reviews:[]})
 const load=()=>reviewApi.adminReviews({page:0,size:50,sort:'createdAt,desc'}).then(page=>setState({loading:false,error:'',reviews:page.content||[]})).catch(e=>setState(o=>({...o,loading:false,error:errorMessage(e)})))
 useEffect(()=>{load()},[])
 async function toggle(r){try{await reviewApi.setVisibility(r.reviewId,!r.visible);await load()}catch(e){setState(o=>({...o,error:errorMessage(e)}))}}
 if(state.loading)return <Loading label="Loading patient reviews..."/>
 return <div><h1 className="text-3xl font-bold">Review moderation</h1><p className="mt-2 text-sm text-slate-500">Hide or restore reviews displayed on doctor profiles.</p><ErrorNotice message={state.error}/>{state.reviews.length?<div className="mt-6 space-y-3">{state.reviews.map(r=><article key={r.reviewId} className="card"><div className="flex flex-wrap justify-between gap-3"><div><h2 className="font-bold">{r.patientName} → {r.doctorName}</h2><p className="mt-1 text-sm text-amber-600">{'★'.repeat(r.rating)} ({r.rating}/5)</p><p className="mt-2 text-sm text-slate-600">{r.comment||'No written feedback.'}</p></div><button onClick={()=>toggle(r)} className="btn-secondary self-start">{r.visible?'Hide review':'Restore review'}</button></div></article>)}</div>:<div className="mt-6"><EmptyState title="No reviews" message="Patient reviews will appear here."/></div>}</div>
}
