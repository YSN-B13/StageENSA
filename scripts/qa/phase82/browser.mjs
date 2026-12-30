import assert from 'node:assert/strict'
import { mkdir } from 'node:fs/promises'
import { createRequire } from 'node:module'
import { origin, password } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38091', 'http://127.0.0.1:38097'].includes(origin))
const require = createRequire(new URL('../../../frontend/package.json', import.meta.url))
const { chromium } = require('playwright')
const output = process.env.STAGEENSA_QA_BROWSER_OUTPUT ?? 'output/playwright/phase82'
await mkdir(output, {recursive:true})
const browser = await chromium.launch({executablePath:process.env.BROWSER_EXECUTABLE})
const errors = []
async function visit(who, route, viewport) {
  const page = await browser.newPage({viewport})
  page.on('pageerror', error => errors.push(error.message))
  await page.goto(origin + '/#' + route)
  await page.getByLabel('Adresse e-mail').fill(who + '@example.test')
  await page.getByLabel('Mot de passe').fill(password)
  const login = page.waitForResponse(result => result.url() === origin + '/api/v1/auth/login')
  await page.getByRole('button',{name:'Se connecter',exact:true}).click()
  assert.equal((await login).status(), 200)
  await page.waitForURL(url => url.hash === '#accueil')
  if (route !== 'accueil') await page.goto(origin + '/#' + route)
  return page
}
try {
  const coordinator = await visit('coord.gi','accueil',{width:390,height:844})
  await coordinator.getByRole('heading',{name:'Soutenances et résultats'}).waitFor()
  const update = coordinator.waitForResponse(result => result.url().includes('typeStage=PFE'))
  await coordinator.getByLabel('Type de stage').selectOption('PFE')
  assert.equal((await update).status(), 200)
  await coordinator.getByText('Étudiants sans stage de ce type').waitFor()
  await coordinator.screenshot({path:output + '/gi-tableau-pfe-mobile.png',fullPage:true})
  await coordinator.close()

  const student = await visit('etudiant.31','conventions/19',{width:1440,height:950})
  const heading = student.getByRole('heading',{name:'Approbation électronique interne'})
  await heading.waitFor()
  const sign = student.getByRole('button',{name:'Signer la convention'})
  assert.equal(await sign.isEnabled(), false)
  const download = student.getByRole('link',{ name:'Consulter le PDF de la version 1' })
  const pdfResponse = student.context().waitForEvent('response',{predicate:res => res.url().endsWith('/approval-versions/1/pdf')})
  await download.click()
  assert.equal((await pdfResponse).status(), 200)
  await student.getByRole('checkbox',{name:'J’ai consulté ce PDF et je consens à approuver cette version.'}).check()
  await sign.click()
  await student.getByText('Version 1 · 1/3 approbations').waitFor()
  await student.screenshot({path:output + '/gi-approbation-etudiante.png',fullPage:true})
  await student.close()
  assert.deepEqual(errors, [])
  console.log(JSON.stringify({pass:true, mobileFilter:true, uiApproval:true, pageErrors:errors.length}))
} finally {
  await browser.close()
}
