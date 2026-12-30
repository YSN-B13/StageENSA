import assert from 'node:assert/strict'
import { performance } from 'node:perf_hooks'
import { origin, Session } from '../phase81/http-check.mjs'

assert.ok(['http://127.0.0.1:38081', 'http://127.0.0.1:38082'].includes(origin), 'Utiliser le JAR de mesure isolé')
const profiles = [
  ['etudiant.07', ['/dashboard/student', '/offers?q=pilote&page=0', '/applications']],
  ['etudiant.27', ['/dashboard/student', '/offers?typeOffre=STAGE_ETE&page=0', '/applications']],
  ['entreprise.05', ['/dashboard/company', '/offers', '/applications']],
  ['enseignant.01', ['/dashboard/teacher', '/conventions', '/defenses']],
  ['coord.iid', ['/dashboard/coordinator?anneeId=1', '/exports/conventions?anneeId=1', '/exports/students-without-internship?anneeId=1']],
  ['coord.gi', ['/dashboard/coordinator?anneeId=2', '/exports/defenses?anneeId=2', '/applications']],
]
const thresholds = { readP95: 1000, readP99: 2500, loginP95: 18000, errorPercent: 1 }
const round = n => Math.round(n * 100) / 100
const delay = ms => new Promise(resolve => setTimeout(resolve, ms))

function config(name, fallback) {
  const value = Number(process.env[name] ?? fallback)
  assert.ok(Number.isInteger(value) && value > 0, name)
  return value
}
const seconds = config('STAGEENSA_QA_SECONDS', 60)
const repeats = config('STAGEENSA_QA_REPEATS', 3)
const warmup = config('STAGEENSA_QA_WARMUP', 12)
const concurrencyLevels = (process.env.STAGEENSA_QA_LEVELS ?? '10,50,100').split(',').map(Number)
assert.ok(concurrencyLevels.every(value => [10,50,100].includes(value)))

async function sample(route, perform) {
  const start = performance.now()
  try {
    const response = await perform()
    return { route, status: response.status, ms: performance.now() - start }
  } catch {
    return { route, status: 'transport', ms: performance.now() - start }
  }
}
function summarize(items, elapsed) {
  if (!items.length) return { count: 0, avg: null, p95: null, p99: null, rps: 0, errorPercent: null }
  const values = items.map(value => value.ms).sort((a,b) => a-b)
  const quantile = p => round(values[Math.ceil(values.length*p)-1])
  const errors = Object.groupBy(items.filter(value => value.status !== 200), value => value.status)
  return {
    count: values.length, avg: round(values.reduce((a,b) => a+b,0)/values.length),
    p95:quantile(.95), p99:quantile(.99), rps:round(values.length/(elapsed/1000)),
    errorPercent:round(items.filter(value => value.status !== 200).length * 100 / values.length),
    errors:Object.fromEntries(Object.entries(errors).map(([code, rows])=>[code, rows.length])),
  }
}

async function run(concurrent, repetition) {
  const workers = Array.from({length:concurrent}, (_,i) => ({
    session:new Session(), profile:profiles[i % profiles.length], step:i,
  }))
  const loginAt = performance.now()
  const loginSamples = await Promise.all(workers.map(async ({session,profile}, index) => {
    // Étaler les connexions sur deux secondes au maximum, de façon identique avant et après.
    await delay(Math.min(1950, Math.floor(index * 2000 / concurrent)))
    return sample('/auth/login', () => session.login(profile[0]))
  }))
  const login = summarize(loginSamples, performance.now() - loginAt)
  const ready = workers.filter((_,index) => loginSamples[index].status === 200)
  const measured = []
  const warmAt = performance.now()
  const measureAt = warmAt + warmup * 1000
  const until = measureAt + seconds * 1000
  await Promise.all(ready.map(async (worker,index) => {
    await delay(index / concurrent * Math.min(4000, warmup * 500))
    while (performance.now() < until) {
      const routes = worker.profile[1]
      const route = routes[worker.step++ % routes.length]
      const isMeasured = performance.now() >= measureAt
      const result = await sample(route, () => worker.session.request('GET',route))
      if (isMeasured) measured.push(result)
      await delay(150)
    }
  }))
  const elapsed = performance.now() - measureAt
  const read = summarize(measured, elapsed)
  const endpoints = Object.fromEntries(Object.entries(Object.groupBy(measured,row=>row.route))
    .map(([route,items])=>[route,summarize(items,elapsed)]))
  const pass = read.count > 0 && login.p95 <= thresholds.loginP95 && login.errorPercent <= thresholds.errorPercent &&
    read.p95 <= thresholds.readP95 && read.p99 <= thresholds.readP99 && read.errorPercent <= thresholds.errorPercent
  console.log(JSON.stringify({concurrent,repetition,login,read,endpoints,pass}))
}

console.log(JSON.stringify({origin,seconds,repeats,warmup,concurrencyLevels,thresholds}))
for (const concurrent of concurrencyLevels) {
  for (let repetition=1; repetition<=repeats; repetition++) {
    await run(concurrent,repetition)
  }
}
