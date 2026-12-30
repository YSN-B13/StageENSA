import assert from 'node:assert/strict'
import { createRequire } from 'node:module'
import { mkdir } from 'node:fs/promises'
import { origin, password } from './http-check.mjs'

const require = createRequire(new URL('../../../frontend/package.json', import.meta.url))
const { chromium } = require('playwright')
const output = process.env.STAGEENSA_QA_BROWSER_OUTPUT ?? 'private/phase81-browser'
await mkdir(output, { recursive: true })
const roles = [
  ['coord.iid','Indicateurs de la filière'],
  ['coord.gi','Indicateurs de la filière'],
  ['etudiant.07','Prochaines échéances'],
  ['enseignant.01','Étudiants encadrés'],
  ['entreprise.05','Offres actives'],
]
const formats = [
  ['ordinateur', { width:1440,height:950 }],
  ['tablette', { width:820,height:1180 }],
  ['mobile', { width:390,height:844 }],
]
const browser = await chromium.launch({ executablePath:process.env.BROWSER_EXECUTABLE })

async function login(page, user, route = '') {
  await page.goto(origin + (route ? '/#' + route : ''))
  await page.getByLabel('Adresse e-mail').fill(user.includes('@') ? user : user + '@example.test')
  await page.getByLabel('Mot de passe').fill(password)
  const loginResponse = page.waitForResponse(response => response.url() === origin + '/api/v1/auth/login')
  await page.getByRole('button',{name:'Se connecter',exact:true}).click()
  assert.equal((await loginResponse).status(),200)
  await page.waitForURL(url => url.hash === '#' + (route || 'accueil'))
}

async function checkConvocation() {
  const id = Number(process.env.STAGEENSA_QA_DEFENSE_ID)
  const email = process.env.STAGEENSA_QA_STUDENT_EMAIL
  assert.ok(Number.isSafeInteger(id) && id > 0 && email?.endsWith('@example.test'))
  const route = 'soutenances/' + id
  const page = await browser.newPage()
  try {
    await login(page, email, route)
    await page.getByRole('heading', {name:'Jury',exact:true}).waitFor()
    await page.goto(origin + '/#notifications')
    const link = page.getByRole('link', {name:'Ouvrir le dossier de soutenance'})
    await link.waitFor()
    assert.equal(await link.getAttribute('href'), '#' + route)
    await link.click()
    await page.waitForURL(url => url.hash === '#' + route)
    await page.getByRole('heading', {name:'Jury',exact:true}).waitFor()
    await page.screenshot({path:output + '/convocation-pfe.png',fullPage:true})
    console.log('PASS accès au dossier depuis le lien de convocation avant et après connexion')
  } finally { await page.close() }
}

async function download(page, label) {
  const event = page.waitForEvent('download')
  await page.getByRole('link',{name:label}).first().click()
  const file = await event
  assert.equal(await file.failure(),null)
  return file.suggestedFilename()
}

async function inspectDossiers() {
  const summer = await browser.newPage()
  try {
    await login(summer,'etudiant.03')
    const list = await summer.request.get(origin + '/api/v1/conventions')
    assert.equal(list.status(),200)
    const agreements = (await list.json()).content
    const stage = agreements.find(item => item.typeOffre === 'STAGE_ETE' && item.anneeArchivee)
    assert.ok(stage)
    await summer.goto(origin + '/#conventions/' + stage.id)
    await summer.getByText(/Résultat · (Non )?Admis/).waitFor()
    assert.match(await download(summer,'Télécharger le document signé'),/\.pdf$/i)
    await summer.screenshot({path:output + '/stage-ete-iid-archive.png',fullPage:true})
    console.log('PASS lecture stage d’été IID et PDF signé')
  } finally { await summer.close() }

  const pfe = await browser.newPage()
  try {
    await login(pfe,'etudiant.21')
    const list = await pfe.request.get(origin + '/api/v1/defenses')
    assert.equal(list.status(),200)
    const stage = (await list.json()).contenu.find(item => item.resultat && item.archivee)
    assert.ok(stage)
    await pfe.goto(origin + '/#soutenances/' + stage.id)
    await pfe.getByRole('heading',{name:'Résultat',exact:true}).waitFor()
    assert.match(await download(pfe,/Télécharger le PV/),/\.pdf$/i)
    await pfe.screenshot({path:output + '/pfe-gi-resultat.png', fullPage:true})
    console.log('PASS lecture PFE GI, note finale et PV')
  } finally { await pfe.close() }

  const coordination = await browser.newPage()
  try {
    await login(coordination,'coord.gi')
    const year = coordination.getByLabel('Année universitaire')
    await year.selectOption({label:'2025-2026 · archivée'})
    await coordination.getByText('Année archivée en lecture seule.',{exact:true}).waitFor()
    assert.match(await download(coordination,'Soutenances (CSV)'),/\.csv$/i)
    console.log('PASS export CSV de la coordination GI sur année archivée')
  } finally { await coordination.close() }

  const teacher = await browser.newPage()
  try {
    await login(teacher, 'enseignant.01')
    const response = await teacher.request.get(origin + '/api/v1/conventions')
    assert.equal(response.status(), 200)
    const dossiers = (await response.json()).content.filter(item => item.statut === 'SIGNEE')
    assert.ok(dossiers.length >= 2)
    const active = dossiers.find(item => !item.anneeArchivee)
    assert.ok(active)
    await teacher.goto(origin + '/#conventions/' + active.id)
    const form = teacher.locator('article').filter({has:teacher.getByRole('button', {name:'Ajouter le commentaire'})}).first()
    const comment = 'Observations de recette sur le suivi et la validation des mesures.'
    await form.getByLabel('Commentaire').fill(comment)
    const saved = teacher.waitForResponse(reply => /\/reports\/\d+\/comments$/.test(reply.url()) && reply.request().method() === 'POST')
    await form.getByRole('button', {name:'Ajouter le commentaire'}).click()
    assert.ok((await saved).ok())
    const savedComment = teacher.locator('blockquote').filter({hasText:comment}).first()
    await savedComment.waitFor()
    await teacher.reload()
    await savedComment.waitFor()
    const another = dossiers.find(item => item.id !== active.id)
    await teacher.goto(origin + '/#conventions/' + another.id)
    await teacher.getByRole('heading', {name:'Suivi du stage'}).waitFor()
    const gi = await browser.newPage()
    try {
      await login(gi, 'etudiant.27')
      const blocked = gi.waitForResponse(reply => new URL(reply.url()).pathname === '/api/v1/conventions/' + active.id)
      await gi.goto(origin + '/#conventions/' + active.id)
      assert.ok([403,404].includes((await blocked).status()))
      await gi.getByRole('alert').first().waitFor()
      await gi.screenshot({path:output + '/convention-tiers-refusee.png',fullPage:true})
    } finally { await gi.close() }
    console.log('PASS commentaire persistant de l’encadrant, lecture d’un second dossier et accès tiers refusé')
  } finally { await teacher.close() }
}

async function publishSharedOffer() {
  assert.ok(['http://127.0.0.1:38082', 'http://127.0.0.1:38097'].includes(origin))
  const owner = await browser.newPage()
  const iid = await browser.newPage()
  const gi = await browser.newPage()
  const marker = process.env.STAGEENSA_QA_RUN ?? 'initial'
  assert.match(marker, /^[a-z0-9]{1,12}$/)
  const title = 'Interopérabilité des dossiers IID et GI · ' + marker
  try {
    await login(owner,'entreprise.05')
    await owner.goto(origin + '/#offres/nouvelle')
    await owner.getByLabel('Titre',{exact:true}).fill(title)
    await owner.getByLabel('Description',{exact:true}).fill('Préparer un catalogue commun et documenter son intégration.')
    await owner.getByLabel('Type de stage').selectOption('STAGE_ETE')
    await owner.getByLabel('Année universitaire').selectOption({label:'2026-2027'})
    await owner.getByLabel('Durée en mois').fill('2')
    await owner.getByLabel('Nombre de places').fill('2')
    await owner.getByLabel('Début du stage').fill('2027-05-01')
    await owner.getByLabel('Fin du stage').fill('2027-07-01')
    await owner.getByLabel('Date limite de candidature').fill('2027-04-20')
    await owner.getByLabel('Ville du stage').fill('Agadir')
    await owner.getByLabel('Lieu du stage').fill('Site Agadir')
    const tracks = await (await owner.request.get(origin + '/api/v1/referentials/filieres')).json()
    const ids = tracks.filter(track => ['IID','GI'].includes(track.code)).map(track => String(track.id))
    assert.equal(ids.length,2)
    await owner.getByLabel('Filières ciblées').selectOption(ids)
    const skills = await (await owner.request.get(origin + '/api/v1/referentials/competences')).json()
    const skill = String(skills.find(item => item.libelle === 'Java').id)
    await owner.getByLabel('Compétences recherchées').selectOption(skill)
    const creation = owner.waitForResponse(response => response.url() === origin + '/api/v1/offers'
      && response.request().method() === 'POST')
    await owner.getByRole('button',{name:'Enregistrer l’offre'}).click()
    const created = await creation
    assert.equal(created.status(),201)
    const { id, entrepriseId } = await created.json()
    const route = origin + '/api/v1/offers/' + id
    await owner.getByRole('button',{name:'Soumettre',exact:true}).click()
    await owner.getByText('En attente',{exact:true}).waitFor()

    for (const [page,loginName] of [[iid,'coord.iid'],[gi,'coord.gi']]) {
      await login(page,loginName)
      await page.goto(origin + '/#offres/' + id)
      await page.getByRole('heading',{name:title}).waitFor()
      await page.getByRole('button',{name:'Publier l’offre'}).waitFor()
    }
    await gi.getByRole('button',{name:'Refuser l’offre',exact:true}).click()
    await gi.getByLabel('Motif du refus').fill('Compléter les consignes de revue.')
    const decision = iid.waitForResponse(response => response.url() === route + '/approve')
    await iid.getByRole('button',{name:'Publier l’offre'}).click()
    assert.equal((await decision).status(),200)
    await iid.getByText('Publiée',{exact:true}).waitFor()
    const refused = gi.waitForResponse(response => response.url() === route + '/reject')
    await gi.getByRole('button',{name:'Confirmer le refus'}).click()
    const rejection = await refused
    assert.equal(rejection.status(),200)
    const giId = tracks.find(track => track.code === 'GI').id
    assert.ok((await rejection.json()).publications.some(item => item.filiereId === giId && item.statut === 'REFUSEE'))
    await gi.screenshot({path:output + '/offre-commune-refusee-gi.png',fullPage:true})

    for (const identity of ['etudiant.07','etudiant.27']) {
      const reader = await browser.newPage()
      try {
        await login(reader,identity)
        await reader.goto(origin + '/#offres')
        await reader.getByLabel('Rechercher par mot-clé ou entreprise').fill(title)
        await reader.getByLabel('Ville',{exact:true}).fill('Agadir')
        await reader.getByLabel('Type de stage').selectOption('STAGE_ETE')
        await reader.locator('select[name="competenceId"]').selectOption(skill)
        await reader.locator('select[name="entrepriseId"]').selectOption(String(entrepriseId))
        const matching = reader.waitForResponse(response => response.url().startsWith(origin + '/api/v1/offers?')
          && new URL(response.url()).searchParams.get('q') === title)
        await reader.getByRole('button',{name:'Filtrer les offres'}).click()
        assert.equal((await matching).status(),200)
        if (identity === 'etudiant.27') {
          assert.equal((await reader.request.get(route)).status(),404)
          assert.equal(await reader.getByRole('link',{name:title,exact:true}).count(),0)
          continue
        }
        await reader.getByRole('link',{name:title,exact:true}).click()
        await reader.getByRole('heading',{name:title}).waitFor()
        await reader.getByRole('link',{name:'Postuler',exact:true}).waitFor()
        const base = origin + '/api/v1/offers?size=1&page='
        const first = await reader.request.get(base + '0')
        const second = await reader.request.get(base + '1')
        assert.equal(first.status(),200)
        assert.equal(second.status(),200)
        const [firstOffer] = (await first.json()).content
        const [secondOffer] = (await second.json()).content
        assert.ok(firstOffer && secondOffer && firstOffer.id !== secondOffer.id)
      } finally { await reader.close() }
    }
    console.log('PASS offre commune approuvée en IID, refusée en GI, filtres combinés et pagination')
  } finally {
    await owner.close()
    await iid.close()
    await gi.close()
  }
}

async function archiveYear() {
  assert.ok(['http://127.0.0.1:38081', 'http://127.0.0.1:38082', 'http://127.0.0.1:38084'].includes(origin))
  for (const loginName of ['coord.gi','coord.iid']) {
    const page = await browser.newPage()
    try {
      await login(page,loginName)
      await page.getByLabel('Année universitaire').selectOption({label:'2027-2028 recette UI'})
      await page.getByText('Taux de placement',{exact:true}).waitFor()
      const control = page.getByText('Clôturer cette année pour toutes les filières',{exact:true})
      if (loginName === 'coord.gi') {
        assert.equal(await control.count(),0)
        continue
      }
      await control.click()
      await page.getByLabel('Motif de la clôture définitive').fill('Clôture de l’année fictive préparée pour la recette.')
      const closure = page.waitForResponse(response => /\/academic-years\/\d+\/close$/.test(response.url()))
      await page.getByRole('button',{name:'Confirmer la clôture'}).click()
      assert.equal((await closure).status(),200)
      await page.getByText('Année archivée en lecture seule.',{exact:true}).waitFor()
      await page.screenshot({path:output + '/cloture-annee-recette.png',fullPage:true})
    } finally { await page.close() }
  }
  console.log('PASS clôture navigateur réservée à IID, lecture seule affichée')
}

async function registerCompany() {
  assert.equal(origin, 'http://127.0.0.1:38097')
  const marker = process.env.STAGEENSA_QA_RUN ?? 'phase83'
  assert.match(marker, /^[a-z0-9]{1,12}$/)
  const email = 'recrutement.ui.' + marker + '@example.test'
  const company = await browser.newPage()
  try {
    await company.goto(origin + '/#inscription-entreprise')
    for (const [label, value] of Object.entries({
      'Adresse e-mail':email, 'Mot de passe':password, 'Nom':'Alaoui', 'Prénom':'Nour',
      'Raison sociale':'Bureau de mesures '+marker, 'Secteur':'Ingénierie',
      'Ville':'Agadir', 'Nom du responsable':'Nour Alaoui',
    })) await company.getByLabel(label,{exact:true}).fill(value)
    const tracks = await (await company.request.get(origin + '/api/v1/referentials/filieres')).json()
    await company.getByLabel('Filières de recrutement').selectOption(
      tracks.filter(track => ['IID','GI'].includes(track.code)).map(track => String(track.id)))
    const registered = company.waitForResponse(response => response.url().endsWith('/auth/register/company'))
    await company.getByRole('button',{name:'Créer mon compte'}).click()
    const created = await registered
    assert.equal(created.status(),201)
    const {entrepriseId} = await created.json()
    await login(company,email)
    for (const [identity, decision] of [['coord.iid','approve'],['coord.gi','reject']]) {
      const page = await browser.newPage()
      try {
        await login(page,identity)
        await page.goto(origin + '/#entreprises')
        await page.getByLabel('Statut de validation').selectOption('EN_ATTENTE')
        const row = page.getByRole('row').filter({hasText:email})
        const completed = page.waitForResponse(response => response.url().endsWith('/accounts/companies/'+entrepriseId+'/'+decision))
        if (decision === 'approve') await row.getByRole('button',{name:'Valider',exact:true}).click()
        else {
          await row.getByRole('button',{name:'Refuser',exact:true}).click()
          await page.getByLabel('Motif du refus').fill('Pièces GI à compléter.')
          await page.getByRole('button',{name:'Confirmer le refus'}).click()
        }
        assert.equal((await completed).status(),200)
      } finally { await page.close() }
    }
    await company.reload()
    const response = await company.request.get(origin + '/api/v1/profile/me/recruitment')
    assert.equal(response.status(),200)
    const results = await response.json()
    assert.deepEqual(Object.fromEntries(results.map(item=>[item.code,item.statut])),{IID:'VALIDEE',GI:'REFUSEE'})
    await company.screenshot({path:output + '/entreprise-decisions-iid-gi.png',fullPage:true})
    console.log(JSON.stringify({pass:true,entrepriseId,decisions:results.map(({code,statut})=>[code,statut])}))
  } finally { await company.close() }
}

async function checkLayouts() {
  for (const [user,title] of roles) {
    for (const [format,viewport] of formats) {
      const session = await browser.newContext({ viewport })
      const name = user + '-' + format
      const errors = []
      await session.tracing.start({ screenshots:true,snapshots:true })
      try {
        const page = await session.newPage()
        page.on('pageerror', error => errors.push(error.message))
        page.on('response', response => {
          if (response.url().startsWith(origin + '/api/') && response.status() >= 500) {
            errors.push(response.status() + ' ' + new URL(response.url()).pathname)
          }
        })
        await login(page,user)
        await page.getByText(title,{exact:true}).first().waitFor({timeout:12000})
        assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth),name)
        if (user.startsWith('coord.')) {
          const year = page.getByLabel('Année universitaire')
          await year.selectOption({ label:'2025-2026 · archivée' })
          await page.getByText(/Année archivée|Lecture seule/).first().waitFor({timeout:5000})
        }
        assert.deepEqual(errors,[],name)
        await page.screenshot({ path:output + '/' + name + '.png',fullPage:true })
        await session.tracing.stop()
        console.log('PASS ' + name)
      } catch (error) {
        await session.tracing.stop({ path:output + '/' + name + '.zip' })
        console.error('FAIL ' + name + ' ' + error.message)
        process.exitCode = 1
      } finally {
        await session.close()
      }
    }
  }
}

try {
  if (process.env.STAGEENSA_QA_BROWSER_DETAILS === 'oui') await inspectDossiers()
  else if (process.env.STAGEENSA_QA_BROWSER_DETAILS === 'publication') await publishSharedOffer()
  else if (process.env.STAGEENSA_QA_BROWSER_DETAILS === 'company') await registerCompany()
  else if (process.env.STAGEENSA_QA_BROWSER_DETAILS === 'archive') await archiveYear()
  else if (process.env.STAGEENSA_QA_BROWSER_DETAILS === 'convocation') await checkConvocation()
  else await checkLayouts()
} finally {
  await browser.close()
}
