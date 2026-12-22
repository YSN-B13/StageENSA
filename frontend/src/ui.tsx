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

export function useAction() {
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
  return { busy, run, feedback: <Feedback error={error} message={message} /> }
}

export function Feedback({ error, message }: { error?: string; message?: string }) {
  return <>{error && <p role="alert" className="alert">{error}</p>}
    {message && <p role="status" className="success">{message}</p>}</>
}

export function Field({ name, label, value, type = 'text', required = false, maxLength }: {
  name: string; label: string; value?: string | null; type?: string; required?: boolean; maxLength?: number
}) {
  return <label>{label}<input name={name} type={type} required={required} defaultValue={value ?? ''}
    minLength={type === 'password' && name !== 'currentPassword' ? 8 : undefined} maxLength={maxLength}
    autoComplete={type === 'password' ? name === 'currentPassword' ? 'current-password' : 'new-password' : undefined} /></label>
}

export function Paged<T>({ result, page, setPage, children }: {
  result?: { data?: Page<T>; error?: string }; page: number; setPage: (page: number) => void
  children: (items: T[]) => ReactNode
}) {
  if (!result) return <p role="status">Chargement…</p>
  if (result.error) return <Feedback error={result.error} />
  const data = result.data
  if (!data) return null
  return <>
    {data.content.length ? children(data.content) : <p className="muted">Aucun résultat.</p>}
    {(page > 0 || data.page.totalPages > 1) && <nav className="pagination" aria-label="Pagination">
      <button className="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédent</button>
      <span>Page {page + 1} sur {Math.max(1, data.page.totalPages)}</span>
      <button className="secondary" disabled={page + 1 >= data.page.totalPages} onClick={() => setPage(page + 1)}>Suivant</button>
    </nav>}
  </>
}

