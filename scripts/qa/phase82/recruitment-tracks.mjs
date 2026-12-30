import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { Session, origin, password } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38084', 'http://127.0.0.1:38091', 'http://127.0.0.1:38097'].includes(origin))
const marker = process.env.STAGEENSA_QA_RUN ?? 'ext03'
assert.match(marker, /^[a-z0-9]{1,12}$/)
const call = async (session, status, route, method='GET', payload) => {
  const reply = await session.request(method, route, payload)
  assert.equal(reply.status, status, JSON.stringify({route, expected:status, status:reply.status, code:reply.data?.code}))
  return reply.data
}
const iid = new Session(), gi = new Session(), owner = new Session(), legacy = new Session()
const studentI = new Session(), studentG = new Session()
for (const [session, who] of [[iid,'coord.iid'],[gi,'coord.gi'],[legacy,'entreprise.05'],[studentI,'etudiant.07'],[studentG,'etudiant.27']]) {
  assert.equal((await session.login(who)).status, 200)
}
const tracks = Object.fromEntries((await call(iid, 200, '/referentials/filieres')).map(track => [track.code,track.id]))
const year = (await call(iid, 200, '/referentials/academic-years')).find(item => item.active)
const email = 'atelier.' + marker + '@example.test'
const company = await call(owner, 201, '/auth/register/company', 'POST', {
  email,password,nom:'Amrani',prenom:'Nour',raisonSociale:'Électro Atlas '+marker, secteur:'Ingénierie',
  ville:'Khouribga',responsableNom:'Nour Amrani',filiereIds:[tracks.IID,tracks.GI],
})
assert.equal((await owner.login(email)).status,200)
const decision = '/accounts/companies/' + company.entrepriseId
await Promise.all([call(iid,200,decision+'/approve','POST'),call(gi,200,decision+'/reject','POST',{motif:'Dossier GI incomplet.'})])
await call(gi,409,decision+'/approve','POST')
const status = Object.fromEntries((await call(owner,200,'/profile/me/recruitment')).map(item=>[item.code,item.statut]))
assert.deepEqual(status,{GI:'REFUSEE',IID:'VALIDEE'})
const thirdTrack = process.env.STAGEENSA_QA_THIRD_TRACK ?? 'QA82'
if (tracks[thirdTrack]) {
  assert.ok((await call(owner,200,'/profile/me/recruitment','POST',{filiereId:tracks[thirdTrack]}))
    .some(item=>item.code===thirdTrack && item.statut==='EN_ATTENTE'))
}
const offer = {
  titre:'Contrôle qualité des mesures '+marker, description:'Valider les écarts et consolider les résultats.',
  typeOffre:'STAGE_ETE',dureeMois:2,dateDebut:'2027-06-01',dateFin:'2027-08-01',dateLimite:'2027-05-15',
  lieu:'Atelier régional',ville:'Khouribga',nbPlaces:2,anneeUniversitaireId:year.id,filiereIds:[tracks.IID,tracks.GI],
}
await call(owner,403,'/offers','POST',offer)
const saved = await call(legacy,201,'/offers','POST',offer)
const path = '/offers/'+saved.id
await call(legacy,200,path+'/submit','POST')
await Promise.all([call(iid,200,path+'/approve','POST'),call(gi,200,path+'/reject','POST',{motif:'Compétences GI insuffisantes.'})])
await call(gi,409,path+'/approve','POST')
await call(studentI,200,path)
await call(studentG,404,path)
const filter = '/offers?q='+encodeURIComponent(offer.titre)
assert.equal((await call(studentI,200,filter)).content.length,1)
assert.equal((await call(studentG,200,filter)).content.length,0)
const checked = await call(legacy,200,path)
assert.equal(checked.nbPlaces,2)
assert.equal(checked.statut,'PUBLIEE')
assert.deepEqual(Object.fromEntries(checked.publications.map(item=>[item.filiereId,item.statut])),
  {[tracks.IID]:'VALIDEE',[tracks.GI]:'REFUSEE'})

const shared = await call(legacy,201,'/offers','POST',{...offer,titre:'Place commune aux deux filières '+marker,nbPlaces:1})
const sharedPath = '/offers/'+shared.id
await call(legacy,200,sharedPath+'/submit','POST')
await Promise.all([call(iid,200,sharedPath+'/approve','POST'),call(gi,200,sharedPath+'/approve','POST')])
const pdf = await readFile(new URL('../../../recette-fictive.pdf', import.meta.url))
const applications = await Promise.all([studentI,studentG].map(async candidate => {
  const form = new FormData()
  form.set('offreId', String(shared.id))
  form.set('cv', new Blob([pdf], {type:'application/pdf'}), 'cv.pdf')
  form.set('lettreMotivation', new Blob([pdf], {type:'application/pdf'}), 'lettre.pdf')
  const application = await call(candidate,201,'/applications','POST',form)
  const path = '/applications/'+application.id
  await call(legacy,200,path+'/review','POST')
  return path
}))
const meetingAt = Date.now()+10_000
await Promise.all(applications.map(path => call(legacy,200,path+'/interview','POST',{
  dateHeure:new Date(meetingAt).toISOString(),modalite:'PRESENTIEL',lieuOuLien:'Atelier régional',
})))
await new Promise(resolve => setTimeout(resolve, Math.max(0,meetingAt-Date.now()+250)))
await Promise.all(applications.map(path => call(legacy,200,path+'/interview/complete','POST',{revision:1})))
const decisions = await Promise.all(applications.map(path => legacy.request('POST',path+'/accept')))
assert.deepEqual(decisions.map(reply=>reply.status).sort(),[200,409])
const final = await Promise.all(applications.map(path => call(legacy,200,path)))
assert.equal(final.filter(application=>application.statut==='ACCEPTEE').length,1)
console.log(JSON.stringify({extension:'EXT-03',pass:true,company:company.entrepriseId,offer:saved.id,
  sharedOffer:shared.id,sharedApplications:applications.map(path=>Number(path.split('/').at(-1))),decisions:decisions.map(reply=>reply.status)}))
