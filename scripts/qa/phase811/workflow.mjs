import assert from 'node:assert/strict'
import { createRequire } from 'node:module'
import { mkdir, rename, writeFile } from 'node:fs/promises'

const origin = 'http://127.0.0.1:38086'
const require = createRequire(new URL('../../../frontend/package.json', import.meta.url))
const { chromium } = require('playwright')
const output = process.env.STAGEENSA_QA_BROWSER_OUTPUT
const timeFile = process.env.STAGEENSA_QA_CLOCK
assert.ok(timeFile && output && /[\\/]private[\\/](phase811-[^\\/]+|phase83)[\\/]workflow-clock\.txt$/.test(timeFile))
const passphrase = 'StageENSA-Fictif-2027!'
const marker = process.env.STAGEENSA_QA_RUN ?? 'parcours'
assert.match(marker, /^[a-z0-9]{1,12}$/)
await mkdir(output, { recursive: true })
const browser = await chromium.launch({ executablePath: process.env.BROWSER_EXECUTABLE })
const sessions = []
let now = '2026-12-28T10:00:00Z'
const file = 'recette-fictive.pdf'
const action = (page, label) => page.getByRole('button', { name: label, exact: true })

async function moveTime(value) {
  await writeFile(timeFile + '.tmp', value)
  await rename(timeFile + '.tmp', timeFile)
  now = value
  await Promise.all(sessions.map(page => page.clock.setFixedTime(new Date(value))))
}

async function pageFor(name) {
  const context = await browser.newContext({ timezoneId: 'UTC', viewport: { width: 1440, height: 950 } })
  await context.tracing.start({ screenshots: true, snapshots: true })
  const page = await context.newPage()
  page.on('pageerror', error => { console.error(name, error.message); process.exitCode = 1 })
  page.on('response', response => {
    if (response.url().startsWith(origin + '/api/') && response.status() >= 500) {
      console.error(name, response.status(), response.url())
      process.exitCode = 1
    }
  })
  await page.clock.setFixedTime(new Date(now))
  sessions.push(page)
  return page
}

function view(page, hash) {
  const target = origin + '/#' + hash
  return page.url() === target ? page.reload() : page.goto(target)
}
async function get(page, path) {
  const reply = await page.request.get(origin + '/api/v1' + path)
  assert.equal(reply.status(), 200, path)
  return reply.json()
}

async function clickFor(page, label, path, code, method = 'POST', scope = page) {
  const pending = page.waitForResponse(res => new URL(res.url()).pathname === '/api/v1' + path &&
    res.request().method() === method, { timeout: 15000 })
  await action(scope, label).click()
  const response = await pending
  assert.equal(response.status(), code, `${path}: ${await response.text()}`)
  return response.json().catch(() => null)
}

async function login(page, email) {
  await view(page, 'connexion')
  await page.getByLabel('Adresse e-mail').fill(email)
  await page.getByLabel('Mot de passe').fill(passphrase)
  await clickFor(page, 'Se connecter', '/auth/login', 200)
  await page.waitForURL('**/#accueil')
}

async function student(scenario, tracks, coordinator) {
  const page = await pageFor(scenario.track)
  await view(page, 'inscription-etudiant')
  const email = `parcours.${marker}.${scenario.track.toLowerCase()}@example.test`
  await page.getByLabel('Adresse e-mail').fill(email)
  await page.getByLabel('Mot de passe').fill(passphrase)
  await page.getByLabel('Nom', {exact:true}).fill(scenario.track === 'IID' ? 'Aït Rahou' : 'El Khatib')
  await page.getByLabel('Prénom', {exact:true}).fill(scenario.track === 'IID' ? 'Salma' : 'Yassine')
  await page.getByLabel('Numéro étudiant').fill('PARCOURS-' + scenario.track + '-' + marker)
  await page.locator('select[name="filiereId"]').selectOption(String(tracks[scenario.track]))
  await page.locator('select[name="anneeUniversitaireId"]').selectOption({label:'2026-2027'})
  await page.locator('select[name="anneeEtude"]').selectOption(scenario.type === 'PFE' ? '5' : '4')
  const { id } = await clickFor(page, 'Créer mon compte', '/auth/register/student', 201)
  await login(page, email)
  await view(coordinator, 'etudiants')
  const row = coordinator.getByRole('row').filter({ hasText: email })
  for (let index = 0; index < 10; index++) {
    await coordinator.getByRole('region', { name: 'Liste des comptes' }).getByRole('table').waitFor()
    if (await row.isVisible()) break
    const next = coordinator.getByRole('button', { name: /suivant/i })
    if (!await next.count() || !await next.isEnabled()) break
    const nextPage = coordinator.waitForResponse(response => response.url().includes('/api/v1/accounts/students?page='))
    await next.click()
    await nextPage
  }
  await clickFor(coordinator, 'Valider le dossier', '/accounts/students/' + id + '/approve', 204, 'POST', row)
  await page.reload()
  return page
}

async function startScenario(scenario, company, coordinator, tracks) {
  const candidate = await student(scenario, tracks, coordinator)
  await view(company, 'offres/nouvelle')
  const title = `Traçabilité des mesures ${scenario.track} · ${marker}`
  for (const [label, value] of Object.entries({
    'Titre': title, 'Description':'Comparer les mesures du pilote et formaliser les écarts.',
    'Durée en mois':scenario.duration, 'Nombre de places':'2', 'Début du stage':scenario.start,
    'Fin du stage':scenario.end, 'Date limite de candidature':scenario.limit, 'Ville du stage':'Agadir', 'Lieu du stage':'Site Agadir',
  })) await company.getByLabel(label, {exact:true}).fill(value)
  await company.getByLabel('Type de stage').selectOption(scenario.type)
  await company.getByLabel('Année universitaire').selectOption({label:'2026-2027'})
  await company.getByLabel('Filières ciblées').selectOption(String(tracks[scenario.track]))
  const offer = await clickFor(company, 'Enregistrer l’offre', '/offers', 201)
  await clickFor(company, 'Soumettre', '/offers/' + offer.id + '/submit', 200)
  await view(coordinator, 'offres/' + offer.id)
  await clickFor(coordinator, 'Publier l’offre', '/offers/' + offer.id + '/approve', 200)
  await view(candidate, 'offres/' + offer.id)
  await candidate.getByLabel('CV PDF').setInputFiles(file)
  await candidate.getByLabel('Lettre de motivation PDF').setInputFiles(file)
  const application = await clickFor(candidate, 'Envoyer ma candidature', '/applications', 201)
  const app = '/applications/' + application.id
  await view(company, 'candidatures/' + application.id)
  await clickFor(company, 'Mettre en examen', app + '/review', 200)
  await action(company, 'Planifier un entretien').click()
  await company.getByLabel('Date et heure au Maroc').fill('2027-01-04T10:00')
  await company.getByLabel('Lieu ou lien de visioconférence HTTPS').fill('Site Agadir')
  await clickFor(company, 'Planifier', app + '/interview', 200)
  await action(company, 'Annuler le rendez-vous').waitFor()
  assert.equal(await action(company, 'Accepter').count(), 0)
  if (scenario.type === 'PFE') {
    await clickFor(company, 'Annuler le rendez-vous', app + '/interview/cancel', 200)
    await action(company, 'Replanifier l’entretien').click()
    await company.getByLabel('Date et heure au Maroc').fill('2027-01-04T11:00')
    await clickFor(company, 'Enregistrer le rendez-vous', app + '/interview/reschedule', 200)
  }
  console.log(JSON.stringify({ track:scenario.track, offer:offer.id, application:application.id }))
  return { ...scenario, candidate, company, coordinator, application:application.id }
}

async function sign(scenario) {
  const {candidate, company, coordinator, application} = scenario
  const app = '/applications/' + application
  await view(company, 'candidatures/' + application)
  await clickFor(company, 'Confirmer la réalisation', app + '/interview/complete', 200)
  await clickFor(company, 'Accepter', app + '/accept', 200)
  await view(candidate, 'candidatures/' + application)
  await action(candidate, 'Confirmer le stage').click()
  const {conventionId} = await clickFor(candidate, 'Valider la confirmation', app + '/confirm', 200)
  const path = '/conventions/' + conventionId
  const route = 'conventions/' + conventionId
  await view(company, route)
  const [tutor] = await get(company, '/tutors')
  await company.getByLabel('Tuteur professionnel').selectOption(String(tutor.id))
  await company.getByLabel('Sujet du stage').fill('Traçabilité et qualification des mesures')
  await company.getByLabel('Missions').fill('Documenter les données, analyser les écarts et présenter les résultats.')
  await clickFor(company, 'Enregistrer le dossier', path, 200, 'PUT')
  await clickFor(company, 'Soumettre', path + '/submit', 200)
  await view(coordinator, route)
  await clickFor(coordinator, 'Valider la convention', path + '/approve', 200)
  const teachers = await get(coordinator, '/internships/' + conventionId + '/supervisors')
  const directory = (await get(coordinator, '/accounts/teachers')).content
  const supervisor = directory.find(t => t.email === scenario.teacher)
  assert.ok(supervisor && teachers.some(t => t.id === supervisor.enseignantId))
  await action(coordinator, 'Affecter un encadrant').click()
  await coordinator.getByLabel('Encadrant pédagogique').selectOption(String(supervisor.enseignantId))
  await clickFor(coordinator, 'Affecter l’encadrant', '/internships/' + conventionId + '/supervisor', 200)
  await view(candidate, route)
  if (scenario.type === 'PFE') {
    for (const [index, signer] of [candidate, company, coordinator].entries()) {
      await view(signer, route)
      const original = signer.context().waitForEvent('response', {
        predicate: response => response.url().endsWith(path + '/approval-versions/1/pdf'),
      })
      await signer.getByRole('link', { name: 'Consulter le PDF de la version 1' }).click()
      assert.equal((await original).status(), 200)
      await signer.getByRole('checkbox', { name: /je consens à approuver/ }).check()
      const proof = await clickFor(signer, 'Signer la convention', path + '/approvals', 200)
      assert.equal(proof.approbations.length, index + 1)
    }
    await view(candidate, route)
    await candidate.getByText('Version 1 · 3/3 approbations').waitFor()
    await candidate.getByText('Versions et preuves d’approbation').click()
    for (const role of ['ETUDIANT', 'ENTREPRISE', 'COORDINATEUR']) {
      await candidate.getByRole('listitem').filter({ hasText: new RegExp('· ' + role + ' ·') }).last().waitFor()
    }
    const pending = candidate.waitForEvent('download')
    await candidate.getByRole('link', { name: 'Télécharger le PDF approuvé' }).click()
    const pdf = await pending
    assert.match(pdf.suggestedFilename(), /\.pdf$/i)
    await pdf.saveAs(output + '/pfe-gi-convention-approuvee.pdf')
    await candidate.screenshot({path:output + '/pfe-gi-trois-approbations.png',fullPage:true})
  } else {
    await candidate.getByLabel('Convention signée (PDF)').setInputFiles(file)
    await clickFor(candidate, 'Déposer le document signé', path + '/signed-document', 200)
    await view(coordinator, route)
    await clickFor(coordinator, 'Enregistrer le document signé manuellement', path + '/sign', 200)
  }
  assert.equal((await get(candidate, path)).statut, 'SIGNEE')
  console.log(JSON.stringify({ track:scenario.track, convention:conventionId, statut:'SIGNEE' }))
  return { ...scenario, conventionId, route, supervisor, teachers, directory }
}

async function report(scenario) {
  const {candidate, conventionId, route} = scenario
  const panel = candidate.locator('section').filter({ has: candidate.getByRole('heading', {name:'Suivi du stage'}) }).last()
  await view(candidate, route)
  const label = 'Mesures et écarts constatés'
  await panel.getByLabel('Titre du rapport').fill(label)
  await panel.getByLabel('Rapport PDF').setInputFiles(file)
  const created = await clickFor(candidate, 'Déposer le rapport', '/internships/' + conventionId + '/reports', 201)
  const teacher = await pageFor(scenario.track + ' encadrant')
  await login(teacher, scenario.teacher)
  await view(teacher, route)
  const item = teacher.locator('article').filter({ has: teacher.getByRole('heading', { name: label }) })
  const comment = 'Les mesures sont cohérentes et les écarts sont documentés.'
  await item.getByLabel('Commentaire').fill(comment)
  await clickFor(teacher,'Ajouter le commentaire', '/reports/' + created.id + '/comments', 201)
  await item.locator('blockquote').filter({hasText:comment}).waitFor()
}

async function studentEvaluation(scenario) {
  const { company, candidate, route, conventionId } = scenario
  await view(company, route)
  const form = company.locator('form').filter({ has: action(company, 'Enregistrer l’évaluation finale') })
  await form.getByLabel('Appréciation générale').fill('Analyse méthodique, documentation claire et résultats reproductibles.')
  const fields = form.getByRole('spinbutton')
  await fields.first().waitFor()
  for (const input of await fields.all()) await input.fill('14')
  await clickFor(company, 'Enregistrer l’évaluation finale', '/internships/' + conventionId + '/evaluation', 201)
  await view(candidate, route)
  await candidate.getByText(/Analyse méthodique/).waitFor()
}

async function schedule(scenario) {
  const { candidate, coordinator, conventionId, route, supervisor, teachers } = scenario
  await view(candidate, route)
  await candidate.locator('section').filter({has:candidate.getByRole('heading',{name:'Rapport final du PFE'})})
    .getByLabel('Rapport PDF').setInputFiles(file)
  await clickFor(candidate, 'Déposer le rapport final', '/internships/' + conventionId + '/final-report', 201)
  await view(coordinator, route)
  const room = (await get(coordinator, '/rooms')).find(item => item.disponible)
  const ids = [supervisor.enseignantId, ...teachers.filter(t => t.id !== supervisor.enseignantId).map(t => t.id)].slice(0, 3)
  const timetable = await get(coordinator, '/defenses?size=100')
  const used = new Set((timetable.contenu ?? timetable.content).map(item => item.dateHeureDebut.slice(0,16)))
  const slot = ['10','11','12','13','14','15'].map(hour => '2027-06-10T' + hour + ':00')
    .find(candidate => !used.has(candidate))
  assert.ok(slot, 'Tous les créneaux de la journée fictive sont occupés')
  await coordinator.getByLabel('Date et heure dans le fuseau de votre appareil').fill(slot)
  await coordinator.locator('select[name="salle"]').selectOption(String(room.id))
  for (const [index, id] of ids.entries()) await coordinator.getByLabel('Enseignant ' + (index + 1)).selectOption(String(id))
  const defense = await clickFor(coordinator, 'Planifier', '/defenses', 201)
  return {...scenario, defense: defense.id, jurors:ids }
}

async function grades(scenario) {
  const route = 'soutenances/' + scenario.defense
  const path = '/defenses/' + scenario.defense
  for (const [index, id] of scenario.jurors.entries()) {
    const juror = scenario.directory.find(teacher => teacher.enseignantId === id)
    const page = await pageFor('juré ' + juror.email)
    await login(page, juror.email)
    await view(page, route)
    await page.getByLabel('Votre note sur 20').fill(String(12 + 2 * index))
    await clickFor(page, 'Enregistrer la note', path + '/grades', 200)
  }
  await view(scenario.coordinator, route)
  const final = await clickFor(scenario.coordinator, 'Valider le procès-verbal', path + '/validate-pv', 200)
  assert.equal(final.resultat.noteFinale, 14)
  await view(scenario.candidate, route)
  await scenario.candidate.getByRole('heading', {name:'Résultat',exact:true}).waitFor()
  const download = scenario.candidate.waitForEvent('download')
  await scenario.candidate.getByRole('link',{name:/Télécharger le PV/}).click()
  const pdf = await download
  assert.match(pdf.suggestedFilename(), /\.pdf$/i)
  await scenario.candidate.screenshot({path:output + '/pfe-gi-note-finale.png', fullPage:true})
  console.log('PASS PFE GI · note finale 14/20 et PV téléchargé')
}

try {
  await moveTime(now)
  const company = await pageFor('entreprise')
  const coordIID = await pageFor('coordination IID')
  const coordGI = await pageFor('coordination GI')
  await login(company, 'entreprise.05@example.test')
  await login(coordIID, 'coord.iid@example.test')
  await login(coordGI, 'coord.gi@example.test')
  const tracks = Object.fromEntries((await get(coordIID,'/referentials/filieres')).map(item => [item.code,item.id]))
  const summer = await startScenario({track:'IID',type:'STAGE_ETE',duration:'2',start:'2027-05-01',end:'2027-07-01',
    limit:'2027-04-20',teacher:'enseignant.01@example.test'},company,coordIID,tracks)
  const pfe = await startScenario({track:'GI',type:'PFE',duration:'4',start:'2027-02-01',end:'2027-06-01',
    limit:'2027-01-20',teacher:'enseignant.06@example.test'},company,coordGI,tracks)
  await moveTime('2027-01-04T15:00:00Z')
  const summerSigned = await sign(summer)
  const pfeSigned = await sign(pfe)
  await moveTime('2027-02-15T12:00:00Z')
  await report(pfeSigned)
  await moveTime('2027-05-15T12:00:00Z')
  await report(summerSigned)
  await moveTime('2027-06-02T12:00:00Z')
  await studentEvaluation(pfeSigned)
  const defense = await schedule(pfeSigned)
  await moveTime('2027-06-10T17:00:00Z')
  await grades(defense)
  await moveTime('2027-07-02T12:00:00Z')
  await studentEvaluation(summerSigned)
  await summerSigned.candidate.getByText(/Résultat · Admis/).waitFor()
  await summerSigned.candidate.screenshot({path:output + '/stage-ete-iid-resultat.png',fullPage:true})
  console.log('PASS stage d’été IID · rapport, commentaire, évaluation et résultat')
} finally {
  for (const [index, page] of sessions.entries()) {
    await page.context().tracing.stop({path:output + '/parcours-' + (index + 1) + '.zip'})
  }
  await browser.close()
}
