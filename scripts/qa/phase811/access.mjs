import assert from 'node:assert/strict'
import { origin, Session } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38082', 'http://127.0.0.1:38081'].includes(origin),
  'La matrice RG6 est réservée aux instances HTTP de recette')
const accounts = {
  iid: 'coord.iid', gi: 'coord.gi', studentI: 'etudiant.07', studentG: 'etudiant.27',
  teacherI: 'enseignant.01', teacherG: 'enseignant.06', companyI: 'entreprise.05', companyG: 'entreprise.09',
  archivedStudent: 'etudiant.03',
}
const actors = { anonymous: new Session() }
for (const [name, email] of Object.entries(accounts)) {
  actors[name] = new Session()
  assert.equal((await actors[name].login(email)).status, 200, name)
}
const ok = [200]
const denied = [403, 404]
let requests = 0
async function check(resource, actor, method, path, expected, body) {
  const reply = await actors[actor].request(method, path, body)
  assert.ok(expected.includes(reply.status),
    JSON.stringify({ resource, actor, method, path, expected, actual: reply.status, code: reply.data?.code }))
  requests++
  console.log(JSON.stringify({ resource, actor, method, path, status: reply.status }))
  return reply.data
}
const get = (res, actor, path, expected = ok) => check(res, actor, 'GET', path, expected)
const forbid = (res, actor, path, body) => check(res, actor, 'POST', path, denied, body)
async function readCase(res, path, owner, forbiddenActors) {
  const data = await get(res,owner,path)
  await get(res,'anonymous',path,[401])
  for (const actor of forbiddenActors) await get(res,actor,path,denied)
  return data
}
const me = await get('profils','studentI','/auth/me')
const studentId = me.etudiant.etudiantId
const otherStudent = await get('profils','studentG','/auth/me')
const iidStudents = await readCase('liste étudiants IID','/accounts/students?size=100','iid',['studentI','teacherI','companyI'])
const giStudents = await readCase('liste étudiants GI','/accounts/students?size=100','gi',['studentG','teacherG','companyG'])
for (const [list, included, excluded] of [[iidStudents,me.id,otherStudent.id],[giStudents,otherStudent.id,me.id]]) {
  assert.ok(list.content.some(item => item.compteId === included))
  assert.ok(list.content.every(item => item.compteId !== excluded))
}
await readCase('CV étudiant','/profile/students/' + studentId + '/cv','studentI',['studentG','teacherG','gi'])
await get('CV étudiant','iid','/profile/students/' + studentId + '/cv')
await forbid('compte étudiant','gi','/accounts/' + me.id + '/deactivate')
await readCase('liste enseignants','/accounts/teachers','iid',['studentI','teacherI','companyI'])
await get('liste enseignants','gi','/accounts/teachers')
await readCase('liste entreprises','/accounts/companies','iid',['studentI','teacherI','companyI'])
await get('liste entreprises','gi','/accounts/companies')
const managedCompany = await get('profils','companyI','/auth/me')
await forbid('décision entreprise','teacherI','/accounts/companies/' + managedCompany.entreprise.entrepriseId + '/approve')

const years = await get('années','iid','/referentials/academic-years')
const active = years.find(year => year.active)
const archived = years.find(year => year.cloturee)
assert.ok(active && archived)
const offers = await get('offres','iid','/offers?statut=PUBLIEE&size=50')
const ownOffer = offers.content.find(o => o.filieres.length === 1)
assert.ok(ownOffer)
await readCase('offre mono-filière','/offers/' + ownOffer.id,'iid',['gi','teacherI'])
await forbid('offre','studentI','/offers/' + ownOffer.id + '/submit')
await forbid('offre','gi','/offers/' + ownOffer.id + '/approve')
const candidate = (await get('liste candidatures','studentI','/applications')).content.find(a => a.entretien)
assert.ok(candidate)
const app = '/applications/' + candidate.id
const ownApplication = await readCase('candidature et entretien',app,'studentI',['studentG','gi','teacherG','companyG'])
assert.ok(ownApplication.entretien)
await get('candidature et entretien','iid',app)
await forbid('entretien','studentI',app + '/interview',{
  dateHeure:new Date(Date.now() + 3_600_000).toISOString(),modalite:'PRESENTIEL',lieuOuLien:'Salle Atlas',
})
await readCase('CV candidature',app + '/documents/cv','studentI',['studentG','gi','teacherG','companyG'])

const agreements = await get('liste conventions','studentI','/conventions')
const agreement = agreements.content.find(c => c.statut === 'SIGNEE')
assert.ok(agreement)
const convention = '/conventions/' + agreement.id
const internship = '/internships/' + agreement.id
await readCase('convention',convention,'studentI',['studentG','gi','teacherG','companyG'])
for (const actor of ['iid','teacherI','companyI']) await get('convention',actor,convention)
await forbid('signature', 'studentI', convention + '/sign')
await forbid('signature', 'gi', convention + '/sign')
for (const file of ['/pdf','/signed-document']) {
  await readCase('PDF convention',convention + file,'studentI',['studentG','gi','teacherG','companyG'])
}
const reports = await readCase('rapports',internship + '/reports','studentI',['studentG','gi','teacherG','companyG'])
const report = '/reports/' + reports[0].id
await get('rapports','teacherI',internship + '/reports')
await readCase('PDF rapport',report + '/pdf','studentI',['studentG','gi','teacherG','companyG'])
await forbid('commentaire rapport','teacherG',report + '/comments',{contenu:'Retour de recette'})
await readCase('grille évaluation',internship + '/evaluation/criteria','companyI',['studentI','gi','teacherG','companyG'])
await forbid('évaluation','companyG',internship + '/evaluation',{appreciation:'Appréciation de recette',notes:{1:15}})

const defenses = await get('soutenances','studentI','/defenses')
const defense = defenses.contenu.find(item => item.conventionId === agreement.id)
assert.ok(defense)
const defensePath = '/defenses/' + defense.id
await readCase('soutenance',defensePath,'studentI',['studentG','gi','teacherG','companyG'])
await get('soutenance','teacherI',defensePath)
await forbid('note jury','teacherG',defensePath + '/grades',{note:14})
await readCase('rapport final PFE',internship + '/final-report/pdf','studentI',['studentG','gi','teacherG','companyI'])
await get('rapport final PFE','teacherI',internship + '/final-report/pdf')

const notices = await readCase('notifications','/notifications','studentI',[])
assert.ok(notices.content.length)
await forbid('notification destinataire','studentG','/notifications/' + notices.content[0].id + '/read')
await forbid('notification destinataire','gi','/notifications/' + notices.content[0].id + '/read')
for (const [kind,actor,wrong] of [['student','studentI','teacherI'],['teacher','teacherI','companyI'],['company','companyI','studentI']]) {
  await readCase('statistiques '+kind,'/dashboard/' + kind,actor,[wrong])
}
await readCase('statistiques coordination','/dashboard/coordinator?anneeId=' + active.id,'iid',['studentI','teacherG','companyG'])
await get('statistiques coordination','gi','/dashboard/coordinator?anneeId=' + active.id)
for (const kind of ['students-without-internship','defenses','conventions']) {
  await readCase('export '+kind,'/exports/' + kind + '?anneeId=' + archived.id,'iid',['studentI','teacherG','companyG'])
}
const old = (await get('dossiers archivés','archivedStudent','/conventions')).content.find(c => c.anneeArchivee && c.statut === 'SIGNEE')
assert.ok(old)
const archivedPath = '/conventions/' + old.id
await readCase('convention archivée',archivedPath,'archivedStudent',['studentG','gi','teacherG','companyG'])
await check('mutation d’archive','iid','POST',archivedPath + '/cancel',[409],{motif:'Recette année archivée'})
await forbid('clôture année','gi','/academic-years/' + active.id + '/close',{motif:'Recette fermeture'})
console.log(JSON.stringify({ pass: true, requests }))
