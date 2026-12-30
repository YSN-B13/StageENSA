import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { Session, origin } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38084', 'http://127.0.0.1:38091', 'http://127.0.0.1:38097'].includes(origin))
const student = new Session(), company = new Session(), iid = new Session()
const gi = new Session(), teacher = new Session()
for (const [session, who] of [[student,'etudiant.12'],[company,'entreprise.08'],[iid,'coord.iid'],[gi,'coord.gi'],[teacher,'enseignant.01']]) {
  assert.equal((await session.login(who)).status, 200)
}
const id = 14
const path = '/conventions/' + id
const call = async (session, code, route, method = 'GET', data) => {
  const result = await session.request(method, route, data)
  assert.equal(result.status, code, JSON.stringify({ route, expected: code, status: result.status, error: result.data?.code }))
  return result.data
}
const supervisors = await call(iid, 200, '/internships/' + id + '/supervisors')
const assigned = await call(iid, 200, '/internships/' + id + '/supervisor', 'POST', {enseignantId:supervisors[0].id})
assert.equal(assigned.encadrantId, supervisors[0].id)
await call(gi, 403, path + '/approvals')
const [first] = await call(student, 200, path + '/approvals')
const original = await call(student, 200, path + '/approval-versions/1/pdf')
assert.equal(createHash('sha256').update(original).digest('hex'), first.empreinte)
const input = {version:1, empreinte:first.empreinte, consentement:true}
await call(teacher, 403, path + '/approvals', 'POST', input)
await call(student, 400, path + '/approvals', 'POST', {...input, consentement:false})
await call(student, 200, path + '/approvals', 'POST', input)
const current = await call(iid, 201, path + '/approval-versions', 'POST')
assert.equal(current.numero, 2)
assert.deepEqual(current.approbations, [])
assert.notEqual(current.empreinte, input.empreinte)
await call(company, 409, path + '/approvals', 'POST', input)
const next = {version:2, empreinte:current.empreinte, consentement:true}
await call(student, 200, path + '/approvals', 'POST', next)
await call(student, 409, path + '/approvals', 'POST', next)
const approvals = await Promise.all([
  call(iid, 200, path + '/approvals', 'POST', next),
  call(company, 200, path + '/approvals', 'POST', next),
])
assert.deepEqual(approvals.map(item => item.approbations.length).sort(), [2,3])
const [final, previous] = await call(company, 200, path + '/approvals')
assert.deepEqual(final.approbations.map(item => item.role).sort(), ['COORDINATEUR','ENTREPRISE','ETUDIANT'])
assert.equal(previous.approbations.length, 1)
assert.equal(final.finalDisponible, true)
assert.equal((await call(student, 200, path)).statut, 'SIGNEE')
assert.equal((await call(student, 200, path + '/approval-versions/2/final-pdf')).subarray(0,5).toString(), '%PDF-')
assert.deepEqual(await call(student, 200, path + '/approval-versions/1/pdf'), original)
await call(iid, 409, path + '/approval-versions', 'POST')
console.log(JSON.stringify({extension:'EXT-05', pass:true, convention:id, versions:2, approvals:3}))
