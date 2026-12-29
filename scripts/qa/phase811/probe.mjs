import assert from 'node:assert/strict'
import { Session,origin } from '../phase81/http-check.mjs'

assert.equal(origin,'http://127.0.0.1:38081')
const [account,route] = process.argv.slice(2)
assert.ok(account && (route === '-' || route?.startsWith('/')))
const session = new Session()
assert.equal((await session.login(account)).status,200)
if (route !== '-') {
  for (let i=0;i<20;i++) {
    assert.equal((await session.request('GET',route)).status,200)
  }
}
