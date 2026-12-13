import { useEffect, useState } from 'react'
import { adminApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice, Loading } from '../components/PageState'

const blank = { name: '', addressLine: '', city: '', state: '', pincode: '', openingTime: '09:00', closingTime: '18:00' }
export default function AdminLocationsPage() {
  const [state, setState] = useState({ loading: true, error: '', locations: [], formOpen: false, editingId: null })
  const [form, setForm] = useState(blank)
  const [saving, setSaving] = useState(false)
  const load = () => adminApi.locations().then((locations) => setState((old) => ({ ...old, loading: false, locations }))).catch((err) => setState((old) => ({ ...old, loading: false, error: errorMessage(err) })))
  useEffect(() => { load() }, [])
  function startEdit(location) {
    setForm({ name: location.name, addressLine: location.addressLine, city: location.city, state: location.state, pincode: location.pincode, openingTime: location.openingTime?.slice(0,5), closingTime: location.closingTime?.slice(0,5) })
    setState((old) => ({ ...old, formOpen: true, editingId: location.id, error: '' }))
  }
  function closeForm() { setState((old) => ({ ...old, formOpen: false, editingId: null })); setForm(blank) }
  async function submit(event) {
    event.preventDefault(); setSaving(true)
    try {
      if (state.editingId) await adminApi.updateLocation(state.editingId, form)
      else await adminApi.createLocation(form)
      closeForm(); await load()
    } catch (err) { setState((old) => ({ ...old, error: errorMessage(err) })) }
    finally { setSaving(false) }
  }
  async function toggle(location) {
    setState((old) => ({ ...old, error: '' }))
    try { await adminApi.updateLocationStatus(location.id, !location.isActive); await load() }
    catch (err) { setState((old) => ({ ...old, error: errorMessage(err) })) }
  }
  if (state.loading) return <Loading label="Loading service locations..." />
  return <div className="space-y-7">
    <div className="flex flex-wrap items-end justify-between gap-3"><div><p className="font-semibold text-brand-700">ADMINISTRATION</p><h1 className="mt-1 text-3xl font-bold">Service locations</h1></div><button className="btn-primary" onClick={() => { setForm(blank); setState((old) => ({ ...old, formOpen: true, editingId: null })) }}>Add location</button></div>
    <ErrorNotice message={state.error} />
    {state.formOpen && <form onSubmit={submit} className="card"><div className="flex justify-between"><h2 className="text-xl font-bold">{state.editingId ? 'Edit service location' : 'Create service location'}</h2><button type="button" onClick={closeForm} className="text-sm font-semibold text-slate-500">Close</button></div><div className="mt-5 grid gap-4 sm:grid-cols-2">{[['name','Location name'],['addressLine','Address'],['city','City'],['state','State'],['pincode','Pincode']].map(([field,label]) => <label key={field}><span className="label">{label}</span><input className="field" required value={form[field]} onChange={(e) => setForm({ ...form, [field]: e.target.value })} /></label>)}<label><span className="label">Opening time</span><input className="field" required type="time" value={form.openingTime} onChange={(e) => setForm({ ...form, openingTime: e.target.value })} /></label><label><span className="label">Closing time</span><input className="field" required type="time" value={form.closingTime} onChange={(e) => setForm({ ...form, closingTime: e.target.value })} /></label></div><button disabled={saving} className="btn-primary mt-5">{saving ? 'Saving...' : state.editingId ? 'Save changes' : 'Create location'}</button></form>}
    <div className="grid gap-4 md:grid-cols-2">{state.locations.map((location) => <article className="card" key={location.id}><div className="flex items-start justify-between gap-3"><div><h2 className="text-lg font-bold">{location.name}</h2><p className="mt-2 text-sm text-slate-600">{location.addressLine}, {location.city}, {location.state} {location.pincode}</p><p className="mt-3 text-sm font-semibold text-brand-700">{location.openingTime?.slice(0,5)}–{location.closingTime?.slice(0,5)}</p></div><span className={location.isActive ? 'rounded-full bg-emerald-50 px-3 py-1 text-xs font-bold text-emerald-700' : 'rounded-full bg-slate-100 px-3 py-1 text-xs font-bold text-slate-600'}>{location.isActive ? 'Active' : 'Inactive'}</span></div><div className="mt-4 flex gap-3 border-t pt-4"><button className="btn-secondary" onClick={() => startEdit(location)}>Edit</button><button className="btn-secondary" onClick={() => toggle(location)}>{location.isActive ? 'Deactivate' : 'Activate'}</button></div></article>)}</div>
    {!state.locations.length && <p className="text-sm text-slate-500">No service locations have been created.</p>}
  </div>
}
