import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'

export const origin = process.env.STAGEENSA_QA_ORIGIN ?? 'http://127.0.0.1:38081'
assert.match(origin, /^http:\/\/127\.0\.0\.1:(38081|38082|38084|38086|38091|38097)$/)
export const password = 'StageENSA-Fictif-2027!'
const api = origin + '/api/v1'

export class Session {
  cookies = new Map()
  csrf = null

  async request(method, route, value, protect = true) {
    const headers = {}
    if (method !== 'GET' && protect) {
      this.csrf ??= (await this.request('GET', '/auth/csrf')).data
      headers[this.csrf.headerName] = this.csrf.token
    }
    if (this.cookies.size) headers.Cookie = Array.from(this.cookies.values()).join('; ')
    const multipart = value instanceof FormData
    if (value && !multipart) headers['Content-Type'] = 'application/json'
    const response = await fetch(api + route, {
      method, headers, body: !value || multipart ? value : JSON.stringify(value),
      signal: AbortSignal.timeout(30_000),
    })
    for (const cookie of response.headers.getSetCookie()) {
      const pair = cookie.split(';', 1)[0]
      const name = pair.split('=', 1)[0]
      if (/(?:^|;)\s*Max-Age=0(?:;|$)/i.test(cookie)) this.cookies.delete(name)
      else this.cookies.set(name, pair)
    }
    if (route === '/auth/login') this.csrf = null
    const type = response.headers.get('content-type') ?? ''
    const data = type.includes('json') ? await response.json()
      : type.includes('application/pdf') ? Buffer.from(await response.arrayBuffer()) : await response.text()
    return { status: response.status, data, type }
  }

  login(email) {
    this.csrf = null
    return this.request('POST', '/auth/login', { email: email.includes('@') ? email : email + '@example.test', password })
  }
}

function expect(result, status) {
  assert.ok([status].flat().includes(result.status), JSON.stringify({ expected: status, http: result.status, code: result.data?.code }))
  return result.data
}

async function scenario() {
  const marker = process.env.STAGEENSA_QA_RUN ?? 'a'
  assert.match(marker, /^[a-z0-9]{1,8}$/)
  const health = await fetch(origin + '/actuator/health')
  assert.equal(health.status, 200)
  const iid = new Session()
  const gi = new Session()
  const owner = new Session()
  const student = new Session()
  const student2 = new Session()
  const anonymous = new Session()
  expect(await iid.login('coord.iid'), 200)
  expect(await gi.login('coord.gi'), 200)
  expect(await owner.login('entreprise.05'), 200)
  const target = expect(await student.login('etudiant.07'), 200)
  expect(await student2.login('etudiant.27'), 200)
  const signed = expect(await student.request('GET','/dashboard/student'),200).conventions.find(c => c.statut === 'SIGNEE')
  assert.ok(signed)
  expect(await anonymous.request('GET', '/conventions/' + signed.id + '/pdf'), [401, 403])
  expect(await gi.request('GET', '/conventions/' + signed.id + '/pdf'), [403, 404])
  expect(await student2.request('GET', '/conventions/' + signed.id + '/signed-document'), [403, 404])
  assert.equal(expect(await student.request('GET', '/conventions/' + signed.id + '/signed-document'), 200).subarray(0, 5).toString(), '%PDF-')
  expect(await student.request('POST', '/conventions/' + signed.id + '/sign'), 403)
  expect(await gi.request('POST', '/accounts/' + target.id + '/deactivate'), 403)
  expect(await student.request('GET', '/auth/me'), 200)
  expect(await iid.request('POST', '/accounts/' + target.id + '/deactivate', undefined, false), 403)
  expect(await student.request('GET', '/auth/me'), 200)
  const malformed = new FormData()
  malformed.set('file', new Blob(['Document fictif non PDF.'], {type:'application/pdf'}), 'controle.pdf')
  expect(await student.request('POST', '/profile/me/cv', malformed), 400)
  console.log('A1 PASS — refus inter-filières, accès anonyme, CSRF et PDF invalide')

  expect(await iid.request('POST', '/accounts/' + target.id + '/deactivate'), 200)
  expect(await student.request('GET', '/auth/me'), [401, 403])
  expect(await iid.request('POST', '/accounts/' + target.id + '/activate'), 200)
  expect(await student.request('GET', '/auth/me'), [401, 403])
  expect(await student.login('etudiant.07'), 200)
  console.log('A2 PASS — désactivation, révocation et réactivation')

  const yr = expect(await iid.request('GET', '/referentials/academic-years'), 200).find(y => y.active)
  const tracks = expect(await iid.request('GET', '/referentials/filieres'), 200)
  const iidId = tracks.find(track => track.code === 'IID').id
  const giId = tracks.find(track => track.code === 'GI').id
  const pendingAccounts = '/accounts?role=ENTREPRISE&statutValidation=EN_ATTENTE&size=50'
  const today = new Date().toISOString().slice(0, 10)
  const start = yr.libelle.endsWith('2027') ? '2027-04-12' : yr.dateDebut
  const end = start.slice(0, 5) + '06-12'
  const offer = label => ({
    titre: 'Audit 8.1 ' + marker + ' ' + label,
    description: 'Créer un référentiel de mesures et vérifier la restitution lors de la revue de fin de stage.',
    typeOffre:'STAGE_ETE', dureeMois:2, dateDebut:start, dateFin:end, dateLimite:'2027-03-30',
    lieu:'Site de Casablanca', ville:'Casablanca', nbPlaces:2, anneeUniversitaireId:yr.id, filiereIds:[iidId, giId],
  })
  const register = async ordinal => {
    const email = 'recette.entreprise.' + marker + ordinal + '@example.test'
    const session = new Session()
    const company = expect(await session.request('POST','/auth/register/company',{
      email, password, nom:'El Atmani', prenom:'Mounia', raisonSociale:'Atlas Dossier ' + marker + ordinal,
      secteur:'Informatique', ville:'Rabat', responsableNom:'Mounia El Atmani',
    }),201)
    assert.equal(company.statutValidation,'EN_ATTENTE')
    expect(await session.login(email),200)
    expect(await session.request('POST','/offers',offer('Interdite')),403)
    for (const coordinator of [iid,gi]) {
      assert.ok(expect(await coordinator.request('GET', pendingAccounts),200).content.some(c => c.email === email))
    }
    return company
  }

  const first = await register(1)
  expect(await iid.request('POST', '/accounts/' + first.compteId + '/approve'),200)
  expect(await gi.request('POST', '/accounts/' + first.compteId + '/reject', {motif:'Dossier à compléter'}),409)
  const second = await register(2)
  const companyDecisions = await Promise.all([
    iid.request('POST', '/accounts/' + second.compteId + '/approve'),
    gi.request('POST', '/accounts/' + second.compteId + '/reject',{motif:'Justificatif manquant'}),
  ])
  assert.deepEqual(companyDecisions.map(r => r.status).sort(), [200,409])
  console.log('A3 PASS — visibilité des demandes et décisions entreprise exclusives', companyDecisions.map(r => r.status))

  assert.ok(today < offer('').dateLimite)
  expect(await owner.request('POST','/offers',{...offer('Date limite'),dateLimite:today}),400)
  const createOffer = async label => {
    const draft = expect(await owner.request('POST','/offers',offer(label)),201)
    expect(await owner.request('POST','/offers/' + draft.id + '/submit'),200)
    return draft.id
  }
  const firstOffer = await createOffer('Commun séquentiel')
  expect(await gi.request('POST','/offers/' + firstOffer + '/approve'),200)
  expect(await iid.request('POST','/offers/' + firstOffer + '/reject',{motif:'Planification à revoir'}),409)
  const secondOffer = await createOffer('Commun concurrent')
  const offerDecisions = await Promise.all([
    iid.request('POST','/offers/' + secondOffer + '/approve'),
    gi.request('POST','/offers/' + secondOffer + '/reject',{motif:'Préciser les interventions'}),
  ])
  assert.deepEqual(offerDecisions.map(r => r.status).sort(), [200,409])
  for (const reader of [student,student2]) {
    assert.equal(expect(await reader.request('GET','/offers/' + firstOffer),200).statut,'PUBLIEE')
  }
  console.log('A4 PASS — offre commune visible, décisions exclusives', offerDecisions.map(r => r.status))

  const candidate = new Session()
  const email = 'recette.iid.' + marker + '@example.test'
  const registration = {email,password,nom:'Aït Omar',prenom:'Nora',numeroEtudiant:'REC-IID-81-' + marker,
    filiereId:iidId,anneeUniversitaireId:yr.id,anneeEtude:4}
  expect(await candidate.request('POST','/auth/register/student',{...registration,anneeEtude:6}),400)
  expect(await candidate.request('POST','/auth/register/student',registration),201)
  expect(await candidate.request('POST','/auth/register/student',{...registration,email:'recette.doublon.' + marker + '@example.test'}),409)
  expect(await candidate.login(email),200)
  const bytes = await readFile('recette-fictive.pdf')
  const entry = () => {
    const form = new FormData()
    form.set('offreId',String(firstOffer))
    form.set('cv',new Blob([bytes],{type:'application/pdf'}),'cv.pdf')
    form.set('lettreMotivation',new Blob([bytes],{type:'application/pdf'}),'lettre.pdf')
    return form
  }
  const applied = expect(await candidate.request('POST','/applications',entry()),201)
  expect(await candidate.request('POST','/applications',entry()),409)
  expect(await gi.request('GET','/applications/' + applied.id),[403,404])
  expect(await iid.request('GET','/applications/' + applied.id),200)
  const application = '/applications/' + applied.id
  expect(await owner.request('POST',application + '/accept'),409)
  expect(await owner.request('POST',application + '/review'),200)
  expect(await owner.request('POST',application + '/reject',{motif:'Disponibilité incompatible'}),409)
  expect(await owner.request('POST',application + '/interview',
    {dateHeure:new Date(Date.now()-60_000).toISOString(),modalite:'PRESENTIEL',lieuOuLien:'Salle Atlas'}),400)
  const time = new Date(Date.now()+60*60_000).toISOString()
  expect(await owner.request('POST',application + '/interview',{dateHeure:time,modalite:'PRESENTIEL',lieuOuLien:'Salle Atlas'}),200)
  expect(await owner.request('POST',application + '/interview',
    {dateHeure:new Date(Date.now()+2*60*60_000).toISOString(),modalite:'PRESENTIEL',lieuOuLien:'Salle Tadla'}),409)
  expect(await owner.request('POST',application + '/accept'),200)
  expect(await candidate.request('POST',application + '/withdraw'),409)
  const confirmed = expect(await candidate.request('POST',application + '/confirm'),200)
  assert.ok(confirmed.conventionId)
  assert.equal(expect(await candidate.request('POST',application + '/confirm'),200).conventionId, confirmed.conventionId)
  console.log('A5 PASS — inscription, candidature, entretien, décision avant rendez-vous et confirmation rejouée', applied.id)

  const convention = '/conventions/' + confirmed.conventionId
  const signedFile = () => {
    const form = new FormData()
    form.set('file', new Blob([bytes], {type:'application/pdf'}), 'convention-signee.pdf')
    return form
  }
  expect(await gi.request('GET', convention), [403,404])
  expect(await iid.request('POST', convention + '/sign'),409)
  expect(await candidate.request('POST', convention + '/signed-document',signedFile()),409)
  const tutors = expect(await owner.request('GET','/tutors'),200)
  const terms = {tuteurId:tutors[0].id,dossier:{sujet:'Validation des mesures logistiques',
    missions:'Contrôler les données et préparer la revue technique.',
    dateDebut:offer('').dateDebut,dateFin:offer('').dateFin,gratificationPrevue:false}}
  expect(await owner.request('PUT',convention,terms),200)
  expect(await owner.request('POST',convention + '/submit'),200)
  expect(await gi.request('POST',convention + '/approve'),403)
  expect(await iid.request('POST',convention + '/approve'),200)
  expect(await iid.request('POST',convention + '/sign'),409)
  const internship = '/internships/' + confirmed.conventionId
  const teachers = expect(await iid.request('GET',internship + '/supervisors'),200)
  expect(await iid.request('POST',internship + '/supervisor',{enseignantId:teachers[0].id}),200)
  expect(await candidate.request('POST',convention + '/signed-document',signedFile()),200)
  expect(await owner.request('POST',convention + '/sign'),403)
  expect(await iid.request('POST',convention + '/sign'),200)
  assert.equal(expect(await candidate.request('GET',convention),200).statut,'SIGNEE')
  expect(await owner.request('PUT',convention,terms),409)
  console.log('A6 PASS — validation, dépôt, contrôle des signataires et convention signée immuable', confirmed.conventionId)

  if (process.env.STAGEENSA_QA_ARCHIVE === 'oui') {
    const close = '/academic-years/' + yr.id + '/close'
    expect(await gi.request('POST',close,{motif:'Clôture de recette'}),403)
    expect(await iid.request('POST',close,{motif:'Clôture de recette'}),200)
    assert.equal(expect(await candidate.request('GET',convention),200).anneeArchivee,true)
    expect(await owner.request('PUT','/offers/' + firstOffer,{descriptionComplementaire:'Révision après clôture'}),409)
    console.log('A7 PASS — archivage de recette, lecture maintenue, écriture refusée')
  }
}

if (process.argv[1] && /http-check\.mjs$/.test(process.argv[1])) await scenario()
