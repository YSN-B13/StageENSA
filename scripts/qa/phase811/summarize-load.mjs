import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const [, , directory] = process.argv
const read = name => readFileSync(join(directory, name), 'utf8').trim().split(/\r?\n/)
const median = values => [...values].sort((a, b) => a - b)[Math.floor(values.length / 2)]
for (const version of ['baseline','optimized']) {
  let lines
  try { lines = read(version + '-load.jsonl') } catch (error) { if (error.code === 'ENOENT') continue; throw error }
  const runs = lines.map(JSON.parse).filter(item => item.read)
  for (const level of [10,50,100]) {
    const rows = runs.filter(item => item.concurrent === level)
    if (!rows.length) continue
    const value = rows.map(item => item.read)
    const logins = rows.map(item => item.login)
    console.log(JSON.stringify({version, level, repetitions:rows.length, passed:rows.filter(row => row.pass).length,
      avg:median(value.map(row => row.avg)), p95:median(value.map(row => row.p95)),
      p99:median(value.map(row => row.p99)), worstP95:Math.max(...value.map(row => row.p95)),
      worstP99:Math.max(...value.map(row => row.p99)), throughput:median(value.map(row => row.rps)),
      loginP95:median(logins.map(row => row.p95)), worstLoginP95:Math.max(...logins.map(row => row.p95)),
      errorRead:Math.max(...value.map(row => row.errorPercent)), errorLogin:Math.max(...logins.map(row => row.errorPercent)),
      routes:Object.fromEntries(Object.keys(rows[0].endpoints).sort().map(route => [route,
        median(rows.map(row => row.endpoints[route].p95))]))}))
  }
  const processes = Object.groupBy(read(version + '-resources.tsv').map(line => line.split('\t')), row => row[2])
  for (const [process, samples] of Object.entries(processes)) {
    const first = samples[0]
    const last = samples.at(-1)
    const cpu = Number(last[3]) - Number(first[3])
    const rss = samples.map(row => Number(row[4])/1024/1024)
    const seconds = (Date.parse(last[0]) - Date.parse(first[0])) / 1000
    console.log(JSON.stringify({version, process, pid:Number(first[1]), samples:samples.length,
      cpuSeconds:Math.round(cpu), meanCpuCores:Number((cpu/seconds).toFixed(2)),
      medianRssMiB:Math.round(median(rss)), peakRssMiB:Math.round(Math.max(...rss))}))
  }
  function digest(filename) {
    return Object.fromEntries(read(filename).map(line => {
      const [hash, calls] = line.split('\t')
      return [hash, Number(calls)]
    }))
  }
  const prefix = version === 'baseline' ? 'probe-' : 'optimized-probe-'
  try {
    for (const line of read(prefix + 'routes.txt')) {
      const [index, account, route] = line.split(' ')
      const before = digest(prefix + index + '-before.tsv')
      const after = digest(prefix + index + '-after.tsv')
      const commands = Object.entries(after).reduce((sum,[hash,calls]) => sum + calls - (before[hash] ?? 0), 0)
      console.log(JSON.stringify({version, account, route, commands}))
    }
  } catch (error) { if (error.code !== 'ENOENT') throw error }
}
