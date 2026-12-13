export function Loading({ label = 'Loading...' }) {
  return <div className="flex min-h-48 items-center justify-center text-sm font-medium text-slate-500"><span className="mr-3 h-5 w-5 animate-spin rounded-full border-2 border-brand-600 border-t-transparent" />{label}</div>
}

export function ErrorNotice({ message }) {
  return message ? <div className="rounded-xl border border-rose-100 bg-rose-50 px-4 py-3 text-sm text-rose-700">{message}</div> : null
}

export function EmptyState({ title, message }) {
  return <div className="card text-center"><h3 className="font-semibold">{title}</h3><p className="mt-2 text-sm text-slate-500">{message}</p></div>
}
