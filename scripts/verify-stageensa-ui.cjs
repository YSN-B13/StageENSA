const assert = require('node:assert/strict')
const fs = require('node:fs/promises')
const path = require('node:path')
const { createRequire } = require('node:module')

const env = process.env
const base = env.STAGEENSA_RECETTE_URL
assert.match(base ?? '', /^http:\/\/127\.0\.0\.1:\d+\/(?:stageensa\/)?$/)
const frontendRequire = createRequire(path.join(__dirname, '../frontend/package.json'))
const { chromium } = env.PLAYWRIGHT_MODULE
  ? require(env.PLAYWRIGHT_MODULE)
  : frontendRequire('playwright')
const screenshots = env.STAGEENSA_SCREENSHOTS || 'output/playwright/recette'
const roles = [
  ['etudiant', 'Prochaines échéances'],
  ['entreprise', 'Offres actives'],
  ['enseignant', 'Étudiants encadrés'],
  ['coordinateur', 'Indicateurs de la filière'],
]

async function assertLayout(page, width, height) {
  await page.setViewportSize({ width, height })
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth),
    `Débordement horizontal à ${width} px`)
}

async function studentChecks(page) {
  const dashboard = await page.request.get(`${base}api/v1/dashboard/student`)
  assert.equal(dashboard.status(), 200)
  const summary = await dashboard.json()
  assert.ok(summary.conventions.length > 0, 'Le compte de recette doit posséder une convention')
  await page.getByText(`${summary.candidaturesActives} en cours`, { exact: true }).waitFor()
  for (const item of summary.conventions) {
    await page.getByRole('link', { name: item.numero ?? `Convention ${item.id}`, exact: true }).waitFor()
  }
  await page.getByRole('link', { name: 'Mon profil', exact: true }).click()
  const link = page.getByLabel('Liens professionnels')
  const original = await link.inputValue()
  const testLink = 'https://example.test/recette-rc1'
  const skill = page.getByRole('group', { name: 'Compétences' }).getByRole('checkbox').first()
  const originallyChecked = await skill.isChecked()
  const save = page.getByRole('button', { name: 'Enregistrer le profil' })
  await link.fill(original === testLink ? `${testLink}-bis` : testLink)
  await skill.setChecked(!originallyChecked)
  await save.click()
  await page.getByText('Profil enregistré.', { exact: true }).waitFor()
  await page.reload()
  assert.notEqual(await link.inputValue(), original)
  await skill.waitFor()
  assert.equal(await skill.isChecked(), !originallyChecked)
  await link.fill(original)
  await skill.setChecked(originallyChecked)
  await save.click()
  await page.getByText('Profil enregistré.', { exact: true }).waitFor()

  await page.getByLabel('Nouveau fichier PDF').setInputFiles(env.STAGEENSA_UI_PDF)
  await page.getByRole('button', { name: /Déposer le CV|Remplacer le CV/ }).click()
  await page.getByText('CV enregistré.', { exact: true }).waitFor()
  const downloaded = page.waitForEvent('download')
  await page.getByRole('link', { name: /Télécharger.*\.pdf/i }).click()
  const cv = await downloaded
  assert.equal(await cv.failure(), null)
  assert.deepEqual(await fs.readFile(await cv.path()), await fs.readFile(env.STAGEENSA_UI_PDF))

  const firstPage = page.waitForResponse(response => response.url().includes('/offers?page=0'))
  await page.goto(`${base}#offres`)
  const catalogue = await (await firstPage).json()
  const offer = catalogue.content.find(item => item.competences.length > 0)
  assert.ok(offer, 'La première page doit contenir une offre avec des compétences')
  if (catalogue.page.totalPages > 1) {
    await page.getByRole('button', { name: 'Suivant', exact: true }).click()
    await page.getByText(/^Page 2 sur /).waitFor()
    await page.getByRole('button', { name: 'Précédent', exact: true }).click()
    await page.getByText(/^Page 1 sur /).waitFor()
  } else {
    for (const name of ['Suivant', 'Précédent']) {
      assert.equal(await page.getByRole('button', { name, exact: true }).count(), 0)
    }
    const pages = await Promise.all([0, 1].map(index => page.request.get(`${base}api/v1/offers?page=${index}&size=1`)))
    assert.ok(pages.every(response => response.ok()))
    const [first, second] = await Promise.all(pages.map(response => response.json()))
    assert.ok(first.content.length === 1 && second.content.length === 1)
    assert.notEqual(first.content[0].id, second.content[0].id)
  }
  const search = page.getByLabel('Rechercher par mot-clé ou entreprise')
  await search.fill(offer.titre)
  await page.getByLabel('Ville').fill(offer.ville)
  await page.getByLabel('Type de stage').selectOption(offer.typeOffre)
  await page.getByRole('combobox', { name: /^Entreprise/ }).selectOption(String(offer.entrepriseId))
  await page.getByLabel('Compétence').selectOption(String(offer.competences[0].id))
  const filtered = page.waitForResponse(response => response.url().includes('/offers?') &&
    new URL(response.url()).searchParams.get('entrepriseId') === String(offer.entrepriseId))
  await page.getByRole('button', { name: 'Filtrer les offres' }).click()
  const matches = (await (await filtered).json()).content
  assert.ok(matches.some(item => item.id === offer.id))
  await page.getByRole('link', { name: offer.titre, exact: true }).waitFor()
  await search.fill('aucune-offre-recette-rc1-7f834')
  const fetched = page.waitForResponse(response => response.url().includes('/offers?') &&
    response.url().includes('aucune-offre-recette-rc1-7f834'))
  await page.getByRole('button', { name: 'Filtrer les offres' }).click()
  const result = await fetched
  assert.equal(result.status(), 200)
  assert.deepEqual((await result.json()).content, [])
  await page.getByText('Aucun résultat.', { exact: true }).waitFor()
}

async function exportChecks(page) {
  const year = page.getByLabel('Année universitaire')
  await year.locator('option').filter({ hasText: /archivée/ }).first().waitFor({ state: 'attached' })
  const archived = await year.locator('option').filter({ hasText: /archivée/ }).first().getAttribute('value')
  await year.selectOption(archived)
  await page.getByText('Année archivée en lecture seule.', { exact: true }).waitFor()
  for (const title of ['Étudiants sans stage', 'Conventions', 'Soutenances']) {
    const downloaded = page.waitForEvent('download')
    await page.getByRole('link', { name: `${title} (CSV)`, exact: true }).click()
    const file = await downloaded
    assert.match(file.suggestedFilename(), /\.csv$/i)
    assert.equal(await file.failure(), null)
  }
}

async function main() {
  await fs.mkdir(screenshots, { recursive: true })
  const browser = await chromium.launch({ executablePath: env.BROWSER_EXECUTABLE })
  try {
    for (const [role, indicator] of roles) {
      const page = await browser.newPage()
      try {
        await page.setViewportSize({ width: 1440, height: 1000 })
        await page.goto(base)
        await page.getByLabel('Adresse e-mail').fill(env[`STAGEENSA_UI_${role.toUpperCase()}_EMAIL`])
        await page.getByLabel('Mot de passe').fill(env[`STAGEENSA_UI_${role.toUpperCase()}_PASSWORD`])
        await page.getByRole('button', { name: 'Se connecter', exact: true }).click()
        await page.getByText(indicator, { exact: true }).first().waitFor()
        await assertLayout(page, 1440, 1000)
        await page.screenshot({ path: path.join(screenshots, `${role}-ordinateur.png`), fullPage: true })
        await assertLayout(page, 768, 1024)
        await assertLayout(page, 390, 844)
        const menu = page.getByRole('button', { name: 'Menu', exact: true })
        await menu.press('Enter')
        assert.equal(await page.getByRole('button', { name: 'Fermer', exact: true }).getAttribute('aria-expanded'), 'true')
        await page.getByRole('button', { name: 'Fermer', exact: true }).press('Enter')
        await page.screenshot({ path: path.join(screenshots, `${role}-mobile.png`), fullPage: true })
        await page.setViewportSize({ width: 1440, height: 1000 })

        if (role === 'etudiant') await studentChecks(page)
        if (role === 'coordinateur') await exportChecks(page)
        console.log(`${role} : connexion, tableau de bord, affichage ordinateur/tablette/mobile et menu clavier vérifiés`)
      } finally {
        await page.close()
      }
    }
  } finally {
    await browser.close()
  }
}

main().catch(error => {
  console.error(error)
  process.exitCode = 1
})
