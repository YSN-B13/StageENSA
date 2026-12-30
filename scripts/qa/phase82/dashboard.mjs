import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { Session, origin } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38091', 'http://127.0.0.1:38097'].includes(origin))
const rows = (await readFile(process.argv[2], 'utf8')).trim().split(/\r?\n/).map(row => row.split('\t'))
assert.ok(rows.length >= 16, 'Les deux filières, deux années et quatre filtres sont attendus.')
const sessions = { IID: new Session(), GI: new Session() }
for (const [track, session] of Object.entries(sessions)) {
  assert.equal((await session.login('coord.' + track.toLowerCase())).status, 200)
}
for (const [track, year, type, total, placed, offers, companies, defenses] of rows) {
  const result = await sessions[track].request('GET', '/dashboard/coordinator?anneeId=' + year
    + (type === 'ALL' ? '' : '&typeStage=' + type))
  assert.equal(result.status, 200, JSON.stringify({track, year, type, error:result.data?.code}))
  const d = result.data
  assert.deepEqual([d.etudiants,d.places,d.offres,d.entreprisesAutorisees,d.resultatsSoutenances.reduce((n,x)=>n+x.nombre,0)],
    [total,placed,offers,companies,defenses].map(Number))
  assert.equal(d.tauxPlacement, Number(total) === 0 ? 0 : Math.round(10000 * Number(placed) / Number(total))/100)
  assert.equal(d.sansStage, Number(total) - Number(placed))
  for (const categories of [d.secteurs,d.villes]) {
    assert.equal(categories.reduce((n,item) => n + item.nombre, 0), Number(offers))
  }
}
const student = new Session()
assert.equal((await student.login('etudiant.07')).status, 200)
assert.equal((await student.request('GET', '/dashboard/coordinator?anneeId=' + rows[0][1])).status, 403)
console.log(JSON.stringify({extension:'EXT-06', pass:true, comparisons:rows.length}))
