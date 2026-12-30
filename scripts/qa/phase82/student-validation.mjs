import assert from 'node:assert/strict'
import { Session, origin, password } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38084', 'http://127.0.0.1:38091', 'http://127.0.0.1:38097'].includes(origin))
const tag = process.env.STAGEENSA_QA_RUN ?? 'phase82'
assert.match(tag, /^[a-z0-9]{1,12}$/)
const call = async (session, code, route, method = 'GET', payload) => {
  const response = await session.request(method, route, payload)
  assert.equal(response.status, code, JSON.stringify({route, error:response.data?.code}))
  return response.data
}
const iid = new Session()
const iid2 = new Session()
const gi = new Session()
for (const [session, email] of [[iid, 'coord.iid'], [iid2, 'coord.iid'], [gi, 'coord.gi']]) {
  assert.equal((await session.login(email)).status, 200)
}
const tracks = await call(iid, 200, '/referentials/filieres')
const year = (await call(iid, 200, '/referentials/academic-years')).find(candidate => candidate.active)
const student = new Session()
const enrollment = {email:`iid.${tag}@example.test`, password, nom:'El Amrani', prenom:'Lina',
  numeroEtudiant:`IID-${tag}`, filiereId:tracks.find(track => track.code === 'IID').id,
  anneeUniversitaireId:year.id, anneeEtude:5}
const {id} = await call(student, 201, '/auth/register/student', 'POST', enrollment)
await call(new Session(), 409, '/auth/register/student', 'POST', {...enrollment, numeroEtudiant:enrollment.numeroEtudiant+'X'})
await call(new Session(), 409, '/auth/register/student', 'POST', {...enrollment, email:'duplicate.'+enrollment.email})
const initial = await student.login(enrollment.email)
assert.equal(initial.data.etudiant.statutDossier, 'EN_ATTENTE')
await call(student, 403, '/applications', 'POST', {offreId:1})
await call(student, 403, '/dashboard/student')
await call(student, 200, '/notifications')
assert.ok((await call(iid, 200, '/accounts/students?size=100')).content.some(entry => entry.compteId === id))
assert.ok(!(await call(gi, 200, '/accounts/students?size=100')).content.some(entry => entry.compteId === id))
const action = '/accounts/students/' + id
await call(gi, 403, action + '/approve', 'POST')
await call(iid, 400, action + '/reject', 'POST', {motif:' '})
const refused = await Promise.all([
  iid.request('POST', action + '/approve'),
  iid2.request('POST', action + '/reject', {motif:'Veuillez préciser votre parcours.'}),
])
assert.deepEqual(refused.map(result => result.status).sort(), [204, 409])
const decided = (await call(student, 200, '/auth/me')).etudiant.statutDossier
assert.ok(['REFUSE','VALIDE'].includes(decided))
const notice = await call(student, 200, '/notifications')
assert.equal(notice.content.filter(entry => ['ETUDIANT_REFUSE','ETUDIANT_VALIDE'].includes(entry.typeEvenement)).length, 1)
if (decided === 'REFUSE') {
  await call(student, 200, '/profile/me', 'PUT', {nom:'El Amrani', prenom:'Lina'})
  assert.equal((await call(student, 200, '/profile/me/validation/resubmit', 'POST')).etudiant.statutDossier, 'EN_ATTENTE')
  await call(iid, 204, action + '/approve', 'POST')
}
await call(student, 200, '/dashboard/student')
await call(iid, 200, '/accounts/' + id + '/deactivate', 'POST')
await call(student, 401, '/auth/me')
const corrected = new Session()
const recovery = {...enrollment, email:'correction.'+enrollment.email, numeroEtudiant:enrollment.numeroEtudiant+'R'}
const {id:correctedId} = await call(corrected, 201, '/auth/register/student', 'POST', recovery)
assert.equal((await corrected.login(recovery.email)).status, 200)
const correctedPath = '/accounts/students/' + correctedId
await call(iid, 204, correctedPath + '/reject', 'POST', {motif:'Veuillez préciser votre parcours.'})
assert.equal((await call(corrected, 200, '/auth/me')).etudiant.motifDossier, 'Veuillez préciser votre parcours.')
await call(corrected, 200, '/profile/me', 'PUT', {nom:'El Amrani', prenom:'Lina'})
await call(corrected, 200, '/profile/me/validation/resubmit', 'POST')
await call(iid, 204, correctedPath + '/approve', 'POST')
const correctedNotices = (await call(corrected, 200, '/notifications')).content
assert.deepEqual(correctedNotices.map(entry => entry.typeEvenement).sort(), ['ETUDIANT_REFUSE','ETUDIANT_VALIDE'])
console.log(JSON.stringify({ extension:'EXT-02', pass:true, student:id, decisionConcurrente:decided, correctedId }))
