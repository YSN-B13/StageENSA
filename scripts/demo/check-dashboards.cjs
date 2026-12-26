const assert = require('node:assert/strict')
const { createRequire } = require('node:module')
const path = require('node:path')

const requireFrontend = createRequire(path.join(__dirname, '../../frontend/package.json'))
const { chromium } = requireFrontend('playwright')
const base = process.env.STAGEENSA_RECETTE_URL
assert.match(base ?? '', /^http:\/\/127\.0\.0\.1:\d+\/$/)

const accounts = [
  ['coord.iid', 'COORDINATEUR', 'coordinator', 'Indicateurs de la filière'],
  ['coord.gi', 'COORDINATEUR', 'coordinator', 'Indicateurs de la filière'],
  ['etudiant.07', 'ETUDIANT', 'student', 'Prochaines échéances'],
  ['etudiant.27', 'ETUDIANT', 'student', 'Prochaines échéances'],
  ['enseignant.01', 'ENSEIGNANT', 'teacher', 'Étudiants encadrés'],
  ['entreprise.05', 'ENTREPRISE', 'company', 'Offres actives'],
]

async function check() {
  const browser = await chromium.launch({ executablePath: process.env.BROWSER_EXECUTABLE })
  try {
    for (const [login, role, route, label] of accounts) {
      const context = await browser.newContext()
      try {
        const page = await context.newPage()
        await page.goto(base)
        await page.getByLabel('Adresse e-mail').fill(login + '@example.test')
        await page.getByLabel('Mot de passe').fill('StageENSA-Fictif-2027!')
        await page.getByRole('button', { name: 'Se connecter', exact: true }).click()
        await page.getByText(label, { exact: true }).first().waitFor()
        const me = await page.request.get(base + 'api/v1/auth/me')
        assert.equal(me.status(), 200)
        assert.equal((await me.json()).role, role)
        const years = await (await page.request.get(base + 'api/v1/referentials/academic-years')).json()
        const active = years.find(year => year.active)
        const archived = years.find(year => year.cloturee)
        assert.ok(active && archived)
        const endpoint = base + 'api/v1/dashboard/' + route
        const dashboard = await page.request.get(endpoint + (route === 'coordinator' ? '?anneeId=' + active.id : ''))
        assert.equal(dashboard.status(), 200)
        const result = await dashboard.json()
        if (route === 'coordinator') {
          assert.equal(result.etudiants, 14)
          assert.equal(result.places, login === 'coord.iid' ? 5 : 4)
          const old = await page.request.get(endpoint + '?anneeId=' + archived.id)
          assert.equal(old.status(), 200)
          assert.equal((await old.json()).places, 4)
        }
        if (route === 'student') {
          const signed = result.conventions.find(item => item.statut === 'SIGNEE')
          assert.ok(signed)
          const pdf = await page.request.get(base + 'api/v1/conventions/' + signed.id + '/signed-document')
          assert.equal(pdf.status(), 200)
          assert.match(pdf.headers()['content-type'], /^application\/pdf/)
          assert.equal((await pdf.body()).subarray(0, 5).toString('ascii'), '%PDF-')
        }
        if (route === 'teacher') assert.ok(result.etudiantsEncadres > 0 && result.rapportsDisponibles > 0)
        if (route === 'company') assert.ok(result.candidaturesRecues > 0)
        console.log(login + ' : ' + role + ', tableau de bord vérifié')
      } finally {
        await context.close()
      }
    }
  } finally {
    await browser.close()
  }
}

check().catch(error => {
  console.error(error)
  process.exitCode = 1
})
