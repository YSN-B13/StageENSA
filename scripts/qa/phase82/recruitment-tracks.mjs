import assert from 'node:assert/strict'
import { Session, origin, password } from '../phase81/http-check.mjs'

assert.equal(origin, 'http://127.0.0.1:38091')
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
if (tracks.QA82) {
  assert.ok((await call(owner,200,'/profile/me/recruitment','POST',{filiereId:tracks.QA82})).some(item=>item.code==='QA82' && item.statut==='EN_ATTENTE'))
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
console.log(JSON.stringify({extension:'EXT-03',pass:true,company:company.entrepriseId,offer:saved.id}))
