import assert from 'node:assert/strict'
import { test } from 'node:test'
import { api, apiUrl, ApiError } from '../src/api.ts'

test('connects through the WAR context and sends a fresh CSRF token on mutation', async (t) => {
  assert.equal(apiUrl('/auth/me'), '/stageensa/api/v1/auth/me')
  const calls = []
  t.mock.method(globalThis, 'fetch', async (url, options) => {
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

test('preserves a structured HTTP error for protected routes', async (t) => {
  t.mock.method(globalThis, 'fetch', async () => Response.json({
    message: 'Authentification requise.',
  }, { status: 401 }))
  await assert.rejects(api('/auth/me'), error =>
    error instanceof ApiError && error.status === 401 && error.message === 'Authentification requise.')
})

test('signals an expired session on a protected request and displays field errors', async (t) => {
  const events = []
  const previousDispatch = Object.getOwnPropertyDescriptor(globalThis, 'dispatchEvent')
  Object.defineProperty(globalThis, 'dispatchEvent', {
    configurable: true,
    value: event => { events.push(event.type); return true },
  })
  t.after(() => {
    if (previousDispatch) Object.defineProperty(globalThis, 'dispatchEvent', previousDispatch)
    else delete globalThis.dispatchEvent
  })
  const fetch = t.mock.method(globalThis, 'fetch', async () =>
    Response.json({ message: 'Session expirée.' }, { status: 401 }))
  await assert.rejects(api('/dashboard/student'), { status: 401 })
  assert.deepEqual(events, ['stageensa-session-ended'])

  fetch.mock.mockImplementation(async () => Response.json({
    fieldErrors: [{ message: 'Date incorrecte.' }, { message: 'Salle obligatoire.' }],
  }, { status: 400 }))
  await assert.rejects(api('/defenses'), { message: 'Date incorrecte. Salle obligatoire.' })
  assert.deepEqual(events, ['stageensa-session-ended'])
})
