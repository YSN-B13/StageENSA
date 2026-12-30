import assert from 'node:assert/strict'
import { readFile, rename, writeFile } from 'node:fs/promises'
import { origin, password, Session } from './http-check.mjs'

assert.ok(['http://127.0.0.1:38082', 'http://127.0.0.1:38084', 'http://127.0.0.1:38086'].includes(origin),
  'Utiliser un environnement isolé de recette')
const clock = process.env.STAGEENSA_QA_CLOCK
assert.ok(!clock || (origin === 'http://127.0.0.1:38086'
  && /[\\/]private[\\/]phase83[\\/]workflow-clock\.txt$/.test(clock)))
async function moveClock(value) {
  await writeFile(clock + '.tmp', new Date(value).toISOString())
  await rename(clock + '.tmp', clock)
}
const now = clock ? Date.parse('2026-12-29T10:00:00Z') : Date.now()
if (clock) await moveClock(now)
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
const registration = await post(student, '/auth/register/student', { email, password, nom: 'Aït Moussa', prenom: 'Sara',
  numeroEtudiant: 'REC-SEUIL-PFE81-' + marker, filiereId: iid, anneeUniversitaireId: year.id, anneeEtude: 5 }, 201)
await post(coordinator, '/accounts/students/' + registration.id + '/approve', undefined, 204)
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
const meetingAt = (clock ? now : Date.now()) + 6500
const planned = await post(company, route + '/interview', { dateHeure: new Date(meetingAt).toISOString(),
  modalite: 'PRESENTIEL', lieuOuLien: 'Site Agadir' })
if (clock) await moveClock(meetingAt + 1000)
else await new Promise(resolve => setTimeout(resolve, Math.max(0, meetingAt - Date.now() + 250)))
await post(company, route + '/interview/complete', { revision: planned.entretien.revision })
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

if (process.env.STAGEENSA_QA_CHECK_CONVOCATION === 'oui') {
  const teachers = await call(coordinator, 'GET', internship + '/supervisors', null, 200)
  const room = (await call(coordinator, 'GET', '/rooms', null, 200)).find(item => item.disponible)
  assert.ok(room && teachers.length >= 3)
  const jurors = [teacher, ...teachers.filter(item => item.id !== teacher.id)].slice(0, 3)
  const day = new Date(dates.dateFin + 'T10:00:00Z')
  day.setUTCDate(day.getUTCDate() + 10)
  const schedule = { conventionId: id, salleId: room.id, dateHeureDebut: day.toISOString(), juryIds: jurors.map(item => item.id) }
  const defense = await post(coordinator, '/defenses', schedule, 201)
  assert.deepEqual(defense.jury.map(item => item.fonction).sort(), ['ENCADRANT', 'PRESIDENT', 'RAPPORTEUR'])
  const route = '#soutenances/' + defense.id
  const notifyStudent = (await call(student, 'GET', '/notifications?size=100', null, 200)).content
    .filter(item => item.typeEvenement === 'SOUTENANCE_PLANIFIEE' && item.message.endsWith(route))
  assert.equal(notifyStudent.length, 1)
  assert.match(notifyStudent[0].message, /11\/06\/2027 à \d{2}:\d{2} \(heure du Maroc\)/)
  assert.ok(notifyStudent[0].message.includes(room.code) && notifyStudent[0].message.includes(room.batiment))
  const other = (await call(company, 'GET', '/notifications?size=100', null, 200)).content
  assert.ok(other.every(item => !item.message.endsWith(route)))
  await post(coordinator, '/defenses', schedule, 409)
  console.log(JSON.stringify({ pass: true, defenseId: defense.id, studentEmail: email,
    jury: defense.jury.map(({ enseignantId, fonction }) => ({ enseignantId, fonction })), salle: room.code }))
}
