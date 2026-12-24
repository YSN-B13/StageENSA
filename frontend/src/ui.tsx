import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { api } from './api'
import type { Page } from './api'

export function useData<T>(path: string | null, revision = 0) {
  const [result, setResult] = useState<{ path: string; revision: number; data?: T; error?: string }>()
  useEffect(() => {
    if (!path) return
    let current = true
    api<T>(path).then(
      data => { if (current) setResult({ path, revision, data }) },
      err => { if (current) setResult({ path, revision, error: (err instanceof Error ? err.message : 'Une erreur est survenue.') }) },
    )
    return () => { current = false }
  }, [path, revision])
  return result?.path === path && result.revision === revision ? result : undefined
}

export function useAction({ toast = false }: { toast?: boolean } = {}) {
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  async function run(task: () => Promise<unknown>, success = '') {
    if (busy) return
    setBusy(true)
    setError('')
    setMessage('')
    try { await task(); setMessage(success) } catch (err) { setError((err instanceof Error ? err.message : 'Une erreur est survenue.')) }
    finally { setBusy(false) }
  }
  return { busy, run, feedback: <>{busy && <Loading>Opération en cours…</Loading>}
    <Feedback error={error} message={toast ? undefined : message} />
    {toast && message && <div className="toast success"><p role="status">{message}</p>
      <button className="secondary" onClick={() => setMessage('')}>Fermer</button></div>}</> }
}

export function Feedback({ error, message }: { error?: string; message?: string }) {
  return <>{error && <p role="alert" className="alert">{error}</p>}
    {message && <p role="status" className="success">{message}</p>}</>
}

export function Field({ name, label, value, type = 'text', required = false, maxLength, autoComplete }: {
  name: string; label: string; value?: string | null; type?: string; required?: boolean; maxLength?: number; autoComplete?: string
}) {
  return <label>{label}<input name={name} type={type} required={required} defaultValue={value ?? ''}
    minLength={type === 'password' && name !== 'currentPassword' ? 8 : undefined} maxLength={maxLength}
    autoComplete={autoComplete ?? (type === 'password' ? name === 'currentPassword' ? 'current-password' : 'new-password' : undefined)} /></label>
}

export function Loading({ children = 'Chargement…' }: { children?: ReactNode }) {
  return <p className="loading" role="status">{children}</p>
}

export function EmptyState({ children }: { children: ReactNode }) {
  return <p className="empty-state">{children}</p>
}

export function TableScroll({ label, children }: { label: string; children: ReactNode }) {
  return <div className="table-scroll" role="region" aria-label={label} tabIndex={0}>{children}</div>
}

export function Paged<T>({ result, page, setPage, children, empty = 'Aucun résultat.' }: {
  result?: { data?: Page<T>; error?: string }; page: number; setPage: (page: number) => void
  children: (items: T[]) => ReactNode; empty?: string
}) {
  if (!result) return <Loading />
  if (result.error) return <Feedback error={result.error} />
  const data = result.data
  if (!data) return null
  return <>
    {data.content.length ? children(data.content) : <EmptyState>{empty}</EmptyState>}
    {(page > 0 || data.page.totalPages > 1) && <nav className="pagination" aria-label="Pagination">
      <button className="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédent</button>
      <span>Page {page + 1} sur {Math.max(1, data.page.totalPages)}</span>
      <button className="secondary" disabled={page + 1 >= data.page.totalPages} onClick={() => setPage(page + 1)}>Suivant</button>
    </nav>}
  </>
}

