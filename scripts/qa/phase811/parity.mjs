import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { origin, Session } from '../phase81/http-check.mjs'

assert.equal(origin,'http://127.0.0.1:38081')
const cases = [
  ['etudiant.07',['/dashboard/student','/applications?size=2','/applications?size=2&page=1','/conventions']],
  ['etudiant.27',['/dashboard/student','/applications?statut=CONFIRMEE','/conventions?statut=SIGNEE']],
  ['entreprise.05',['/dashboard/company','/applications','/conventions?size=2']],
  ['enseignant.01',['/dashboard/teacher','/conventions','/defenses']],
  ['coord.iid',['/applications?size=50','/conventions?size=50','/dashboard/coordinator?anneeId=1']],
  ['coord.gi',['/applications?statut=ENTRETIEN','/conventions?size=2&page=1','/dashboard/coordinator?anneeId=2']],
]
const rows = {}
for (const [email,routes] of cases) {
  const session = new Session()
  assert.equal((await session.login(email)).status,200)
  for (const path of routes) {
    const reply = await session.request('GET',path)
    assert.equal(reply.status,200,path)
    rows[email + ' ' + path] = reply.data
  }
}
if (process.argv[2]) {
  const before = JSON.parse(await readFile(process.argv[2],'utf8'))
  assert.deepEqual(rows,before)
  console.log(`${Object.keys(rows).length} réponses HTTP identiques.`)
} else {
  console.log(JSON.stringify(rows))
}
