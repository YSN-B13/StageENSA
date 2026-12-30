import { appendFileSync } from 'node:fs'
import { createServer } from 'node:net'

const log = process.argv[2]
if (!log) throw new Error('Indiquer le journal privé des remises.')

const server = createServer(socket => {
  let buffer = ''
  let message = null
  let recipient = ''
  const reply = line => socket.write(line + '\r\n')
  socket.setTimeout(30_000, () => socket.destroy())
  socket.on('error', () => socket.destroy())
  reply('220 localhost StageENSA recette')
  socket.on('data', chunk => {
    buffer += chunk.toString('latin1')
    let newline = buffer.indexOf('\r\n')
    while (newline >= 0) {
      const line = buffer.slice(0, newline)
      buffer = buffer.slice(newline + 2)
      if (message !== null) {
        if (line === '.') {
          const raw = message.join('\r\n')
          const id = /^Message-ID:\s*(.+)$/mi.exec(raw)?.[1]?.trim()
          appendFileSync(log, JSON.stringify({id, recipient, raw}) + '\n')
          message = null
          reply('250 Message conservé')
        } else {
          message.push(line.startsWith('..') ? line.slice(1) : line)
        }
      } else if (/^(EHLO|HELO|MAIL FROM:|RSET)/i.test(line)) {
        reply('250 localhost')
      } else if (/^RCPT TO:/i.test(line)) {
        recipient = line.match(/<([^>]+)>/)?.[1] ?? ''
        reply(recipient.endsWith('.test') ? '250 Destinataire fictif' : '550 Destinataire interdit')
      } else if (line === 'DATA') {
        message = []
        reply('354 Fin avec un point')
      } else if (line === 'QUIT') {
        socket.end('221 Fin\r\n')
      } else {
        reply('500 Commande non prise en charge')
      }
      newline = buffer.indexOf('\r\n')
    }
  })
})
server.listen(38156, '127.0.0.1', () => console.log('SMTP de recette prêt sur 127.0.0.1:38156'))
