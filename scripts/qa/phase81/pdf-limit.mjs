import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { origin, password, Session } from './http-check.mjs'

assert.equal(origin, 'http://127.0.0.1:38082', 'Utiliser la recette Compose isolée')
const company = new Session()
const coordinator = new Session()
const student = new Session()

async function call(session, method, route, value, status) {
  const result = await session.request(method, route, value)
  assert.ok([status].flat().includes(result.status),
    JSON.stringify({ route, http: result.status, code: result.data?.code }))
  return result.data
}
async function post(session, route, value, status = 200) {
  return call(session, 'POST', route, value, status)
}
const file = await readFile('recette-fictive.pdf')
function upload(bytes, name) {
  const form = new FormData()
  form.set('file', new Blob([bytes], { type: 'application/pdf' }), name)
  return form
}

assert.equal((await company.login('entreprise.05')).status, 200)
assert.equal((await coordinator.login('coord.iid')).status, 200)
const tracks = await call(coordinator, 'GET', '/referentials/filieres', null, 200)
const iid = tracks.find(track => track.code === 'IID').id
const years = await call(coordinator, 'GET', '/referentials/academic-years', null, 200)
const year = years.find(value => value.active)
const marker = process.env.STAGEENSA_QA_RUN ?? 'seuil'
assert.match(marker, /^[a-z0-9]{1,8}$/)
const email = 'recette.' + marker + '.pfe@example.test'
await post(student, '/auth/register/student', { email, password, nom: 'Aït Moussa', prenom: 'Sara',
  numeroEtudiant: 'REC-SEUIL-PFE81-' + marker, filiereId: iid, anneeUniversitaireId: year.id, anneeEtude: 5 }, 201)
assert.equal((await student.login(email)).status, 200)

const dates = { dateDebut: '2027-02-01', dateFin: '2027-06-01' }
const offer = await post(company, '/offers', { ...dates, dateLimite: '2027-01-20',
  titre: 'Qualification des données PFE ' + marker, description: 'Consolider les mesures et comparer les écarts.',
  typeOffre: 'PFE', dureeMois: 4, lieu: 'Agadir', ville: 'Agadir', nbPlaces: 2, anneeUniversitaireId: year.id,
  filiereIds: [iid] }, 201)
await post(company, '/offers/' + offer.id + '/submit')
await post(coordinator, '/offers/' + offer.id + '/approve')
const application = new FormData()
application.set('offreId', String(offer.id))
application.set('cv', new Blob([file], { type: 'application/pdf' }), 'cv.pdf')
application.set('lettreMotivation', new Blob([file], { type: 'application/pdf' }), 'lettre.pdf')
const candidate = await post(student, '/applications', application, 201)
const route = '/applications/' + candidate.id
await post(company, route + '/review')
await post(company, route + '/interview', { dateHeure: new Date(Date.now() + 3_600_000).toISOString(),
  modalite: 'PRESENTIEL', lieuOuLien: 'Site Agadir' })
await post(company, route + '/accept')
const { conventionId: id } = await post(student, route + '/confirm')

const convention = '/conventions/' + id
const internship = '/internships/' + id
const [tutor] = await call(company, 'GET', '/tutors', null, 200)
await call(company, 'PUT', convention, { tuteurId: tutor.id, dossier: { ...dates, sujet: 'Qualité des données',
  missions: 'Cadrer le référentiel et valider les mesures.', gratificationPrevue: false } }, 200)
await post(company, convention + '/submit')
await post(coordinator, convention + '/approve')
const [teacher] = await call(coordinator, 'GET', internship + '/supervisors', null, 200)
await post(coordinator, internship + '/supervisor', { enseignantId: teacher.id })
await post(student, convention + '/signed-document', upload(file, 'signee.pdf'))
await post(coordinator, convention + '/sign')

const report = internship + '/final-report'
const limit = 20 * 1024 * 1024
const startxref = file.lastIndexOf('startxref')
assert.ok(startxref > 0 && file.length < limit)
const paddedPdf = size => Buffer.concat([
  file.subarray(0, startxref), Buffer.alloc(size - file.length, 32), file.subarray(startxref),
])
assert.equal((await call(student, 'GET', report, null, 200)).fichier, null)
const refused = await post(student, report, upload(paddedPdf(limit + 1), 'au-dessus.pdf'), [400, 413])
assert.equal(refused.code, 'PDF_TOO_LARGE')
assert.equal((await call(student, 'GET', report, null, 200)).fichier, null)
await post(student, report, upload(paddedPdf(limit), 'au-seuil.pdf'), 201)
const downloaded = await call(student, 'GET', report + '/pdf', null, 200)
assert.ok(downloaded.equals(paddedPdf(limit)))
await call(company, 'GET', report + '/pdf', null, [403,404])
console.log(JSON.stringify({ pass: true, conventionId: id, rejectedBytes: limit + 1, downloadedBytes: downloaded.length }))
