import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { origin, Session } from '../phase81/http-check.mjs'

assert.equal(origin, 'http://127.0.0.1:38082')
const scopes = (await readFile(process.argv[2], 'utf8')).trim().split(/\r?\n/).map(row => row.split('\t'))
assert.equal(scopes.length, 24)
const actors = { IID: new Session(), GI: new Session() }
const charts = ['secteurs', 'villes', 'encadrants', 'candidaturesParStatut', 'conventionsParStatut', 'resultatsSoutenances']
for (const [track, session] of Object.entries(actors)) {
  assert.equal((await session.login('coord.' + track.toLowerCase())).status, 200)
}
let empty = 0
for (const [track, year, type, values, rows] of scopes) {
  const result = await actors[track].request('GET', '/dashboard/coordinator?anneeId=' + year
    + (type === 'ALL' ? '' : '&typeStage=' + type))
  const scope = [track, year, type].join('/')
  assert.equal(result.status, 200, scope)
  const expected = JSON.parse(values)
  if (expected.etudiants === 0) empty++
  for (const [key, value] of Object.entries(expected)) assert.equal(result.data[key], Number(value), scope + '/' + key)
  const categories = JSON.parse(rows)
  for (const chart of charts) {
    const oracle = categories.filter(([metric]) => metric === chart).map(([, label, number]) => JSON.stringify([label, number]))
    const actual = result.data[chart].map(({libelle, nombre}) => JSON.stringify([libelle, nombre]))
    assert.deepEqual(actual.sort(), oracle.sort(), scope + '/' + chart)
  }
}
assert.equal(empty, 8)
console.log(JSON.stringify({ pass:true, scopes:scopes.length, empty, metrics:17, charts:charts.length }))
