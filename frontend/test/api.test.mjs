import assert from 'node:assert/strict'
import { afterEach, test, vi } from 'vitest'
import { api, apiUrl, ApiError, noticeContent } from '../src/api.ts'

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

test('turns a defense notice into a local dossier link and retains old notices', () => {
  const typeEvenement = 'SOUTENANCE_PLANIFIEE'
  const text = 'Le 15/01/2027 à 10:00, salle A-112.'
  for (const target of ['#soutenances/12', 'https://stage.example.test/ens/#soutenances/12']) {
    assert.deepEqual(noticeContent({ typeEvenement, message: text + '\nDossier : ' + target }),
      { text, href: '#soutenances/12' })
  }
  assert.deepEqual(noticeContent({ typeEvenement, message: text }), { text, href: null })
  const unrelated = text + '\nDossier : #offres/12'
  assert.deepEqual(noticeContent({ typeEvenement, message: unrelated }), { text: unrelated, href: null })
})

test('uses the current HTTP context and sends a fresh CSRF token on mutation', async () => {
  assert.equal(apiUrl('/auth/me'), './api/v1/auth/me')
  const calls = []
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url, options) => {
    calls.push({ url, options })
    if (url.endsWith('/csrf')) {
      return Response.json({ headerName: 'X-CSRF-TOKEN', token: `csrf-${calls.length}` })
    }
    return new Response(null, { status: 204 })
  })
  await api('/auth/login', 'POST', { email: 'demo@example.test', password: 'Fictif!123' })
  await api('/auth/logout', 'POST')
  assert.deepEqual(calls.map(({ url }) => url.split('/').at(-1)), ['csrf', 'login', 'csrf', 'logout'])
  assert.equal(calls[1].options.headers.get('X-CSRF-TOKEN'), 'csrf-1')
  assert.equal(calls[3].options.headers.get('X-CSRF-TOKEN'), 'csrf-3')
  assert.equal(calls[1].options.credentials, 'same-origin')
})

test('preserves a structured HTTP error for protected routes', async () => {
  vi.spyOn(globalThis, 'fetch').mockImplementation(async () => Response.json({
    message: 'Authentification requise.',
  }, { status: 401 }))
  await assert.rejects(api('/auth/me'), error =>
    error instanceof ApiError && error.status === 401 && error.message === 'Authentification requise.')
})

test('signals an expired session on a protected request and displays field errors', async () => {
  const events = []
  vi.stubGlobal('dispatchEvent', event => { events.push(event.type); return true })
  const fetch = vi.spyOn(globalThis, 'fetch').mockImplementation(async () =>
    Response.json({ message: 'Session expirée.' }, { status: 401 }))
  await assert.rejects(api('/dashboard/student'), { status: 401 })
  assert.deepEqual(events, ['stageensa-session-ended'])

  fetch.mockImplementation(async () => Response.json({
    fieldErrors: [{ message: 'Date incorrecte.' }, { message: 'Salle obligatoire.' }],
  }, { status: 400 }))
  await assert.rejects(api('/defenses'), { message: 'Date incorrecte. Salle obligatoire.' })
  assert.deepEqual(events, ['stageensa-session-ended'])
})
