import { performance } from 'node:perf_hooks'
import { origin, Session } from './http-check.mjs'

const thresholds = { readP95: 1000, readP99: 2500, loginP95: 18000, errorPercent: 1 }
const loads = [10, 50, 100]
const users = [
  ['etudiant.07', ['/dashboard/student','/offers?q=pilote&page=0','/applications']],
  ['etudiant.27', ['/dashboard/student','/offers?typeOffre=STAGE_ETE&page=0','/applications']],
  ['entreprise.05', ['/dashboard/company','/offers','/applications']],
  ['enseignant.01', ['/dashboard/teacher','/conventions','/defenses']],
  ['coord.iid', ['/dashboard/coordinator?anneeId=1','/exports/conventions?anneeId=1','/exports/students-without-internship?anneeId=1']],
  ['coord.gi', ['/dashboard/coordinator?anneeId=2','/exports/defenses?anneeId=2','/applications']],
]
const wait = ms => new Promise(resolve => setTimeout(resolve, ms))
const round = value => Math.round(value * 100) / 100

function summary(samples, elapsed) {
  const times = samples.map(sample => sample.duration).sort((a, b) => a - b)
  const quantile = fraction => times[Math.max(0, Math.ceil(times.length * fraction) - 1)] ?? 0
  const errors = samples.filter(sample => sample.status !== 200).length
  const failures = Object.groupBy(samples.filter(sample => sample.status !== 200), sample => sample.status)
  return {
    requests: times.length, avgMs: round(times.reduce((sum, value) => sum + value, 0) / times.length),
    p95Ms: round(quantile(.95)), p99Ms: round(quantile(.99)),
    throughput: round(times.length / (elapsed / 1000)), errorPercent: round(errors * 100 / times.length),
    errors: Object.fromEntries(Object.entries(failures).map(([status, items]) => [status,items.length])),
  }
}

async function measured(task) {
  const start = performance.now()
  try {
    const result = await task()
    return { duration: performance.now() - start, status: result.status }
  } catch {
    return { duration: performance.now() - start, status: 'transport' }
  }
}

console.log(JSON.stringify({ thresholds, durationPerReadTierSeconds: 12, target: origin }))
for (const count of loads) {
  const sessions = Array.from({ length: count }, (_, index) => ({
    session: new Session(), identity: users[index % users.length],
  }))
  const loginStart = performance.now()
  const logins = await Promise.all(sessions.map(async worker => {
    const result = await measured(() => worker.session.login(worker.identity[0]))
    worker.status = result.status
    return result
  }))
  const login = summary(logins, performance.now() - loginStart)
  const readStart = performance.now()
  const readings = await Promise.all(sessions.filter(worker => worker.status === 200).map(async (worker, index) => {
    const observations = []
    let step = index
    do {
      const routes = worker.identity[1]
      observations.push(await measured(() => worker.session.request('GET', routes[step++ % routes.length])))
      await wait(150)
    } while (performance.now() - readStart < 12_000)
    return observations
  }))
  const read = summary(readings.flat(), performance.now() - readStart)
  const pass = read.requests > 0 && read.p95Ms <= thresholds.readP95 && read.p99Ms <= thresholds.readP99
    && read.errorPercent <= thresholds.errorPercent && login.p95Ms <= thresholds.loginP95 && login.errorPercent <= thresholds.errorPercent
  console.log(JSON.stringify({ concurrent: count, login, read, pass }))
}
