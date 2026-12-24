const assert = require('node:assert/strict')
const fs = require('node:fs/promises')
const path = require('node:path')
const { createRequire } = require('node:module')

const { chromium } = createRequire(path.join(__dirname, '../frontend/package.json'))('playwright')
const env = process.env
const base = env.STAGEENSA_RECETTE_URL
assert.match(base ?? '', /^http:\/\/127\.0\.0\.1:\d+\/(?:stageensa\/)?$/)
const screenshots = env.STAGEENSA_SCREENSHOTS || 'output/playwright/visuel'
const baseline = env.STAGEENSA_UI_VISUAL_MODE === 'baseline'
const viewports = [[1440, 1000], [1024, 900], [768, 1024], [390, 844]]
const spaces = {
  etudiant: ['Prochaines échéances', [['offres', 'Filtrer les offres'], ['candidatures', 'Filtrer les candidatures'], ['conventions', 'Statut'], ['soutenances', 'Calendrier']]],
  entreprise: ['Offres actives', [['offres', 'Filtrer les offres'], ['candidatures', 'Filtrer les candidatures'], ['conventions', 'Tuteurs professionnels']]],
  enseignant: ['Étudiants encadrés', [['conventions', 'Statut'], ['soutenances', 'Calendrier']]],
  coordinateur: ['Indicateurs de la filière', [['conventions', 'Grille d’évaluation'], ['soutenances', 'Calendrier'], ['entreprises', 'Statut de validation']]],
}

async function capture(page, name, width, height) {
  await page.setViewportSize({ width, height })
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
  if (baseline && overflow > 0) console.log(`${name}: débordement de ${overflow} px`)
  else assert.ok(overflow <= 0, `${name}: débordement de ${overflow} px`)
  await page.screenshot({ path: path.join(screenshots, `${name}.png`), fullPage: true, animations: 'disabled' })
}

async function inspectSpace(browser, role, landmark, modules) {
  const page = await browser.newPage({ viewport: { width: 1440, height: 1000 }, reducedMotion: 'reduce' })
  const errors = []
  page.on('pageerror', error => errors.push(error.message))
  try {
    await page.goto(base)
    await page.getByLabel('Adresse e-mail').fill(env[`STAGEENSA_UI_${role.toUpperCase()}_EMAIL`])
    await page.getByLabel('Mot de passe').fill(env[`STAGEENSA_UI_${role.toUpperCase()}_PASSWORD`])
    await page.getByRole('button', { name: 'Se connecter', exact: true }).click()
    await page.getByText(landmark, { exact: true }).first().waitFor()
    if (role === 'coordinateur') await page.getByText('Offres par secteur', { exact: true }).waitFor()
    await page.getByRole('main').getByText(/^Chargement/).first().waitFor({ state: 'hidden' })
    for (const [width, height] of viewports) await capture(page, `${role}-accueil-${width}`, width, height)
    const menu = page.getByRole('button', { name: 'Menu', exact: true })
    await menu.press('Enter')
    const close = page.getByRole('button', { name: 'Fermer', exact: true })
    assert.equal(await close.getAttribute('aria-expanded'), 'true')
    if (baseline) await close.press('Enter')
    else {
      await close.press('Escape')
      assert.equal(await menu.getAttribute('aria-expanded'), 'false')
      assert.equal(await menu.evaluate(node => node === document.activeElement), true)
      const skip = page.getByRole('link', { name: 'Aller au contenu principal' })
      await skip.press('Enter')
      assert.equal(await page.getByRole('main').evaluate(node => node === document.activeElement), true)
      const identity = page.locator('.profile-menu > summary')
      await identity.press('Enter')
      await page.getByRole('link', { name: 'Ouvrir mon profil', exact: true }).waitFor()
      await page.getByRole('button', { name: 'Se déconnecter', exact: true }).press('Escape')
      assert.equal(await identity.evaluate(node => node === document.activeElement), true)
      assert.equal(await page.getByRole('button', { name: 'Se déconnecter', exact: true }).isVisible(), false)
    }

    for (const [module, marker] of modules) {
      await page.goto(`${base}#${module}`)
      const ready = marker.startsWith('Statut') ? page.getByRole('main').getByRole('combobox').first()
        : page.getByText(marker, { exact: true }).first()
      await ready.waitFor()
      await page.getByText(/^Chargement…$/).last().waitFor({ state: 'hidden' })
      await capture(page, `${role}-${module}-1440`, 1440, 1000)
      await capture(page, `${role}-${module}-390`, 390, 844)
      if (!baseline && await page.getByRole('table').count()) {
        const table = page.getByRole('region').filter({ has: page.getByRole('table') }).last()
        await table.focus()
        assert.equal(await table.evaluate(node => node === document.activeElement), true)
      }
    }
    if (!baseline && role === 'etudiant') {
      let releaseRequest
      const gate = new Promise(resolve => { releaseRequest = resolve })
      await page.route('**/api/v1/conventions?*', async request => {
        await gate
        await request.abort()
      })
      await page.goto(`${base}#conventions`)
      try {
        await page.getByText('Chargement…', { exact: true }).waitFor()
      } finally {
        releaseRequest()
      }
      await page.getByRole('alert').waitFor()
      await page.unroute('**/api/v1/conventions?*')
      await page.reload()
      await page.getByRole('region', { name: 'Suivi des conventions' }).waitFor()
    }
    assert.deepEqual(errors, [])
    console.log(`${role}: quatre largeurs, navigation clavier et ${modules.length} modules`)
  } finally {
    await page.close()
  }
}

async function main() {
  await fs.mkdir(screenshots, { recursive: true })
  const browser = await chromium.launch({ executablePath: env.BROWSER_EXECUTABLE })
  try {
    const publicPage = await browser.newPage()
    await publicPage.goto(base)
    await publicPage.getByLabel('Mot de passe').waitFor()
    await capture(publicPage, 'connexion-1440', 1440, 1000)
    await capture(publicPage, 'connexion-390', 390, 844)
    await publicPage.close()
    for (const [role, [landmark, modules]] of Object.entries(spaces)) {
      await inspectSpace(browser, role, landmark, modules)
    }
  } finally {
    await browser.close()
  }
}

main().catch(error => {
  console.error(error)
  process.exitCode = 1
})
