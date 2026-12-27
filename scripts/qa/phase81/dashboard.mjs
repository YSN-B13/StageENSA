import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { Session } from './http-check.mjs'

const rows = (await readFile(process.argv[2], 'utf8')).trim().split(/\r?\n/).map(line => JSON.parse(line))
assert.equal(rows.length, 4)
for (const row of rows) {
  const session = new Session()
  assert.equal((await session.login('coord.' + row.track.toLowerCase())).status, 200)
  const result = await session.request('GET', '/dashboard/coordinator?anneeId=' + row.year)
  assert.equal(result.status, 200)
  const data = result.data
  const group = value => Object.fromEntries(value.map(item => [item.libelle,item.nombre]))
  assert.equal(data.etudiants, row.students)
  assert.equal(data.places, row.placements)
  assert.equal(data.tauxPlacement, row.students ? Math.round(row.placements * 10000 / row.students) / 100 : 0)
  assert.equal(data.conventionsEnAttente, row.pending)
  assert.equal(data.offres, row.offers)
  assert.deepEqual(group(data.secteurs), row.sectors)
  assert.deepEqual(group(data.villes), row.cities)
  assert.deepEqual(group(data.encadrants), row.teachers)
  const statuses = ['SOUMISE','EN_EXAMEN','ENTRETIEN','ACCEPTEE','REFUSEE','CONFIRMEE','RETIREE','ANNULEE','EXPIREE']
  for (const status of statuses) {
    const applications = await session.request('GET','/applications?size=50&statut=' + status)
    assert.equal(applications.status,200)
    assert.ok(applications.data.page.totalPages <= 1, 'Ajouter la pagination pour un jeu de recette plus volumineux')
    assert.equal(applications.data.content.filter(item => item.anneeUniversitaire === row.libelle).length,
      row.applications[status] ?? 0)
  }
  for (const [kind,count] of [['conventions',row.agreements],['defenses',row.defenses],
    ['students-without-internship',row.students-row.placements]]) {
    const csv = await session.request('GET','/exports/' + kind + '?anneeId=' + row.year)
    assert.equal(csv.status,200)
    assert.match(csv.type,/text\/csv/)
    assert.equal(csv.data.trim().split(/\r?\n/).length - 1,count)
  }
  console.log(JSON.stringify({ track:row.track, year:row.libelle, students:row.students, placements:row.placements,
    offers:row.offers, pending:row.pending, defenses:row.defenses, rate:data.tauxPlacement, applications:row.applications }))
}
