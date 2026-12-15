import { useEffect, useState } from 'react'
import { adminApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

const blank = { name: '', addressLine: '', city: '', state: '', pincode: '', openingTime: '09:00', closingTime: '18:00' }

export default function AdminLocationsPage() {
  const [state, setState] = useState({ loading: true, error: '', locations: [], formOpen: false, updating: null })
  const [form, setForm] = useState(blank)
  const [saving, setSaving] = useState(false)
  const load = () => adminApi.locations().then((locations) => setState((old) => ({ ...old, loading: false, locations }))).catch((err) => setState((old) => ({ ...old, loading: false, error: errorMessage(err) })))
  useEffect(() => { load() }, [])
  async function submit(event) {
    event.preventDefault(); setSaving(true)
    try { await adminApi.createLocation(form); setState((old) => ({ ...old, formOpen: false })); setForm(blank); await load() }
    catch (err) { setState((old) => ({ ...old, error: errorMessage(err) })) }
    finally { setSaving(false) }
  }
  async function toggle(location) {
    setState((old) => ({ ...old, updating: location.id, error: '' }))
    try { await adminApi.updateLocationStatus(location.id, !location.isActive); await load() }
    catch (err) { setState((old) => ({ ...old, error: errorMessage(err) })) }
    finally { setState((old) => ({ ...old, updating: null })) }
  }
  if (state.loading) return <Loading label="Loading service locations..." />
  return <div className="space-y-7"><div className="flex flex-wrap items-end justify-between gap-3"><div><p className="font-semibold text-brand-700">ADMINISTRATION</p><h1 className="mt-1 text-3xl font-bold">Service locations</h1></div><button className="btn-primary" onClick={() => setState((old) => ({ ...old, formOpen: true }))}>Add location</button></div><ErrorNotice message={state.error} />
    {state.formOpen && <form onSubmit={submit} className="card"><div className="flex justify-between"><h2 className="text-xl font-bold">Create service location</h2><button type="button" onClick={() => setState((old) => ({ ...old, formOpen: false }))} className="text-sm font-semibold text-slate-500">Close</button></div><div className="mt-5 grid gap-4 sm:grid-cols-2">{[['name', 'Location name'], ['addressLine', 'Address'], ['city', 'City'], ['state', 'State'], ['pincode', 'Pincode']].map(([field, label]) => <label key={field}><span className="label">{label}</span><input className="field" required value={form[field]} onChange={(e) => setForm({ ...form, [field]: e.target.value })} /></label>)}<label><span className="label">Opening time</span><input className="field" required type="time" value={form.openingTime} onChange={(e) => setForm({ ...form, openingTime: e.target.value })} /></label><label><span className="label">Closing time</span><input className="field" required type="time" value={form.closingTime} onChange={(e) => setForm({ ...form, closingTime: e.target.value })} /></label></div><button disabled={saving} className="btn-primary mt-5">{saving ? 'Saving...' : 'Create location'}</button></form>}
    <div className="grid gap-4 md:grid-cols-2">{state.locations.map((location) => <article className="card" key={location.id}><div className="flex items-start justify-between gap-3"><div><h2 className="text-lg font-bold">{location.name}</h2><p className="mt-2 text-sm text-slate-600">{location.addressLine}, {location.city}, {location.state} {location.pincode}</p><p className="mt-3 text-sm font-semibold text-brand-700">{location.openingTime?.slice(0, 5)}–{location.closingTime?.slice(0, 5)}</p><span className={`mt-3 inline-block rounded-full px-3 py-1 text-xs font-bold ${location.isActive ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-500'}`}>{location.isActive ? 'Active' : 'Inactive'}</span></div><button disabled={state.updating === location.id} onClick={() => toggle(location)} className="btn border border-slate-200 bg-white text-slate-700">{state.updating === location.id ? 'Saving...' : location.isActive ? 'Deactivate' : 'Activate'}</button></div></article>)}</div>
  </div>
}