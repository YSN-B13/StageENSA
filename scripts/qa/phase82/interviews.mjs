import assert from 'node:assert/strict'
import { Session, origin } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38084', 'http://127.0.0.1:38091', 'http://127.0.0.1:38097'].includes(origin))
const marker = process.env.STAGEENSA_QA_RUN ?? 'ext04'
assert.match(marker, /^[a-z0-9]{1,12}$/)
const iid = new Session(), company = new Session(), student = new Session(), other = new Session()
const absent = new Session()
const call = async (session, code, route, method = 'GET', data) => {
  const result = await session.request(method, route, data)
  assert.equal(result.status, code, JSON.stringify({ route, expected: code, status: result.status, error: result.data?.code }))
  return result.data
}
for (const [session, who] of [[iid,'coord.iid'],[company,'entreprise.05'],[student,'etudiant.07'],
  [other,'entreprise.06'],[absent,'etudiant.12']]) {
  assert.equal((await session.login(who)).status, 200)
}
const track = (await call(iid, 200, '/referentials/filieres')).find(item => item.code === 'IID')
const year = (await call(iid, 200, '/referentials/academic-years')).find(item => item.active)
const offer = await call(company, 201, '/offers', 'POST', {
  titre: 'Contrôle des performances thermiques ' + marker, description: 'Analyser la consommation des équipements.',
  typeOffre:'STAGE_ETE', dureeMois:2, dateDebut:'2027-06-01', dateFin:'2027-08-01', dateLimite:'2027-05-15',
  lieu:'Atelier régional', ville:'Khouribga', nbPlaces:1, anneeUniversitaireId:year.id, filiereIds:[track.id],
})
await call(company, 200, '/offers/' + offer.id + '/submit', 'POST')
await call(iid, 200, '/offers/' + offer.id + '/approve', 'POST')
const signed = (await call(student, 200, '/dashboard/student')).conventions.find(item => item.statut === 'SIGNEE')
const pdf = await call(student, 200, '/conventions/' + signed.id + '/pdf')
const body = new FormData()
body.set('offreId', String(offer.id))
body.set('cv', new Blob([pdf], { type: 'application/pdf' }), 'cv.pdf')
body.set('lettreMotivation', new Blob([pdf], { type: 'application/pdf' }), 'lettre.pdf')
const application = await call(student, 201, '/applications', 'POST', body)
const path = '/applications/' + application.id
await call(company, 200, path + '/review', 'POST')
const schedule = { dateHeure: new Date(Date.now() + 3600000).toISOString(), modalite: 'PRESENTIEL', lieuOuLien:'Atelier Atlas' }
await call(company, 200, path + '/interview', 'POST', schedule)
await call(company, 409, path + '/accept', 'POST')
await call(company, 409, path + '/reject', 'POST', {motif:'Décision prématurée.'})
await call(company, 409, path + '/interview/complete', 'POST', {revision:1})
await call(other, 403, path + '/interview/cancel', 'POST', {revision:1})
await call(company, 200, path + '/interview/cancel', 'POST', {revision:1})
const races = await Promise.all(Array.from({length:2}, () => company.request('POST', path + '/interview/reschedule',
  {...schedule, revision:2, lieuOuLien:'Salle des équipements'})))
assert.deepEqual(races.map(item => item.status).sort(), [200,409])
const rescheduled = await call(company, 200, path + '/interview/reschedule', 'POST', {
  ...schedule, revision:3, dateHeure:new Date(Date.now()+4500).toISOString(),
})
await new Promise(resolve => setTimeout(resolve, 4700))
await call(company, 200, path + '/interview/complete', 'POST', {revision:rescheduled.entretien.revision})
await call(company, 409, path + '/interview/reschedule', 'POST', {...schedule, revision:5})
assert.equal((await call(company, 200, path + '/accept', 'POST')).statut, 'ACCEPTEE')
const history = await call(student, 200, path + '/interview/history')
assert.deepEqual(history.map(item => item.action), ['PLANIFIE','ANNULE','REPLANIFIE','REPLANIFIE','REALISE'])

const secondOffer = await call(company,201,'/offers','POST',{
  titre:'Mesures thermiques · absence '+marker,description:'Analyser la consommation des équipements.',
  typeOffre:'STAGE_ETE',dureeMois:2,dateDebut:'2027-06-01',dateFin:'2027-08-01',dateLimite:'2027-05-15',
  lieu:'Atelier régional',ville:'Khouribga',nbPlaces:1,anneeUniversitaireId:year.id,filiereIds:[track.id],
})
await call(company,200,'/offers/'+secondOffer.id+'/submit','POST')
await call(iid,200,'/offers/'+secondOffer.id+'/approve','POST')
body.set('offreId',String(secondOffer.id))
const missed = await call(absent,201,'/applications','POST',body)
const missedPath = '/applications/'+missed.id
await call(company,200,missedPath+'/review','POST')
const missedAt = Date.now()+6500
await call(company,200,missedPath+'/interview','POST',{...schedule,dateHeure:new Date(missedAt).toISOString()})
await new Promise(resolve => setTimeout(resolve, Math.max(0,missedAt-Date.now()+250)))
await call(company,200,missedPath+'/interview/absent','POST',{revision:1})
await call(company,409,missedPath+'/accept','POST')
assert.equal((await call(company,200,missedPath+'/reject','POST',{motif:'Absence constatée.'})).statut,'REFUSEE')
assert.deepEqual((await call(absent,200,missedPath+'/interview/history')).map(item=>item.action),['PLANIFIE','ABSENT'])
console.log(JSON.stringify({extension:'EXT-04', pass:true, application:application.id, history:history.length, absence:missed.id}))
