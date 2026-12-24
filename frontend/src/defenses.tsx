import { useState } from 'react'
import type { FormEvent } from 'react'
import { api, apiUrl } from './api'
import type { Profile } from './api'
import { EmptyState, Feedback, Field, Loading, useAction, useData } from './ui'

type Room = { id: number; code: string; batiment: string; capacite: number; disponible: boolean }
type Teacher = { id: number; nom: string }
type Report = { fichier: string | null; deposeLe: string | null; soutenanceId: number | null }
type Jury = { enseignantId: number; nom: string; fonction: string; note: number | null; moi: boolean }
type Result = { version: number; moyenneJury: number; noteTuteur: number; noteFinale: number; admis: boolean; mention: string | null }
type Correction = { id: number; enseignantId: number; version: number; notePrecedente: number; noteProposee: number;
  motif: string; statut: string; motifDecision: string | null }
type Defense = { id: number; conventionId: number; etudiant: string; salle: Room; dateHeureDebut: string; dateHeureFin: string;
  archivee: boolean; jury: Jury[]; resultat: Result | null; corrections: Correction[] }
export type DefenseList = { contenu: Defense[]; suivante: boolean }
const dt = new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Africa/Casablanca' })
const decimal = new Intl.NumberFormat('fr-MA', { maximumFractionDigits: 2 })
const labels: Record<string,string> = { ENCADRANT: 'Encadrant', PRESIDENT: 'Président', RAPPORTEUR: 'Rapporteur',
  A_TRAITER: 'À traiter', APPROUVEE: 'Approuvée', REFUSEE: 'Refusée' }

export function FinalReport({ convention, profile, archivee }: { convention: number; profile: Profile; archivee: boolean }) {
  const [revision, refresh] = useState(0)
  const action = useAction()
  const path = '/internships/' + convention + '/final-report'
  const report = useData<Report>(path, revision)
  const coordinator = profile.role === 'COORDINATEUR'
  const rooms = useData<Room[]>(coordinator ? '/rooms' : null)
  const teachers = useData<Teacher[]>(coordinator ? '/internships/' + convention + '/supervisors' : null)
  function upload(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    void action.run(async () => { await api(path, 'POST', data); refresh(value => value + 1) }, 'Rapport final déposé.')
  }
  function schedule(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const start = new Date(String(data.get('debut')))
    void action.run(async () => {
      const result = await api<Defense>('/defenses', 'POST', { conventionId: convention, salleId: Number(data.get('salle')),
        dateHeureDebut: start.toISOString(), juryIds: ['j1','j2','j3'].map(name => Number(data.get(name))) })
      window.location.hash = 'soutenances/' + result.id
    }, 'Soutenance planifiée.')
  }
  return <section className="card">
    <h2>Rapport final du PFE</h2>
    <Feedback error={report?.error} />
    {report?.data?.fichier && <p><a href={apiUrl(path + '/pdf')}>{report.data.fichier}</a></p>}
    {report?.data && !report.data.fichier && <p>Aucun rapport final déposé.</p>}
    {report?.data && !report.data.fichier && !archivee && profile.role === 'ETUDIANT' &&
      <form className="inline-form" onSubmit={upload}>
        <label>Rapport PDF<input type="file" name="file" accept="application/pdf" required /></label>
        <button disabled={action.busy}>Déposer le rapport final</button>
      </form>}
    {report?.data?.soutenanceId && <a href={'#soutenances/' + report.data.soutenanceId}>Voir la soutenance</a>}
    {coordinator && report?.data?.fichier && !report.data.soutenanceId && !archivee &&
      <form className="inline-form" onSubmit={schedule}>
        <h3>Planifier la soutenance</h3>
        <Field name="debut" label="Date et heure dans le fuseau de votre appareil" type="datetime-local" required />
        <Feedback error={rooms?.error || teachers?.error} />
        <label>Salle<select name="salle" required defaultValue=""><option value="" disabled>Sélectionner une salle</option>
          {rooms?.data?.filter(room => room.disponible).map(room => <option key={room.id} value={room.id}>{room.code} · {room.batiment}</option>)}
        </select></label>
        <p>Inclure l’encadrant dans le jury. Les deux autres enseignants sont désignés dans l’ordre président, rapporteur.</p>
        {['j1','j2','j3'].map((field,index) => <label key={field}>Enseignant {index + 1}
          <select name={field} defaultValue="" required><option value="" disabled>Sélectionner un enseignant</option>
            {teachers?.data?.map(teacher => <option key={teacher.id} value={teacher.id}>{teacher.nom}</option>)}</select></label>)}
        <button disabled={action.busy}>Planifier</button>
      </form>}
    {action.feedback}
  </section>
}

function Rooms({ busy, run, revision }: { busy: boolean; run: (route: string, body?: object, method?: string) => void; revision: number }) {
  const rooms = useData<Room[]>('/rooms', revision)
  const [room, setRoom] = useState<Room | undefined>()
  function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    run('/rooms' + (room ? '/' + room.id : ''), { code: data.get('code'), batiment: data.get('batiment'),
      capacite: Number(data.get('capacite')), disponible: data.has('disponible') }, room ? 'PUT' : 'POST')
    setRoom(undefined)
  }
  return <section className="card"><h2>Salles</h2><Feedback error={rooms?.error} />
    <ul>{rooms?.data?.map(value => <li key={value.id}>{value.code} · {value.batiment} · {value.capacite} places
      {' · '}{value.disponible ? 'Disponible' : 'Indisponible'}{' '}
      <button type="button" className="secondary" onClick={() => setRoom(value)}>Modifier {value.code}</button></li>)}</ul>
    <form className="inline-form" key={room?.id ?? 'new'} onSubmit={save}>
      <Field name="code" label="Code de salle" maxLength={30} value={room?.code} required />
      <Field name="batiment" label="Bâtiment" maxLength={60} value={room?.batiment} required />
      <label>Capacité<input type="number" name="capacite" min="1" defaultValue={room?.capacite} required /></label>
      <label className="actions"><input type="checkbox" name="disponible" defaultChecked={room?.disponible ?? true} /> Disponible</label>
      <div className="actions"><button disabled={busy}>{room ? 'Enregistrer la salle' : 'Ajouter une salle'}</button>
        {room && <button type="button" className="secondary" onClick={() => setRoom(undefined)}>Annuler</button>}</div>
    </form>
  </section>
}

export function DefensesPage({ profile, resource }: { profile: Profile; resource?: string }) {
  const [revision, refresh] = useState(0)
  const [page, setPage] = useState(0)
  const action = useAction()
  const base = '/defenses/' + resource
  const records = useData<DefenseList>(resource ? null : '/defenses?page=' + page, revision)
  const detail = useData<Defense>(resource ? base : null, revision)
  const coordinator = profile.role === 'COORDINATEUR'
  function run(path: string, body?: object, method = 'POST') {
    void action.run(async () => { await api(path, method, body); refresh(value => value + 1) }, 'Opération enregistrée.')
  }
  if (!resource) return <>
    {action.feedback}<Feedback error={records?.error} />
    {!records && <Loading>Chargement du calendrier…</Loading>}
    {records?.data && <section className="card dashboard-panel"><h2>Calendrier</h2>
      {records.data.contenu.length ? <ul className="dashboard-list">{records.data.contenu.map(item =>
        <li key={item.id}><div className="dashboard-line">
          <a href={'#soutenances/' + item.id}>{item.etudiant}</a>
          <small><time dateTime={item.dateHeureDebut}>{dt.format(new Date(item.dateHeureDebut))}</time> · Salle {item.salle.code}</small>
        </div></li>)}</ul> : <EmptyState>Aucune soutenance à afficher.</EmptyState>}
      <div className="actions"><button className="secondary" disabled={page === 0} onClick={() => setPage(p => p - 1)}>Précédent</button>
        <button className="secondary" disabled={!records.data.suivante} onClick={() => setPage(p => p + 1)}>Suivant</button></div>
    </section>}
    {coordinator && <Rooms busy={action.busy} run={run} revision={revision} />}
  </>
  const item = detail?.data
  const own = item?.jury.find(member => member.moi)
  const mutable = item && !item.archivee && new Date(item.dateHeureFin).getTime() <= Date.now()
  return <><a href="#soutenances">Retour au calendrier</a>
    {action.feedback}<Feedback error={detail?.error} />
    {!detail && <Loading>Chargement de la soutenance…</Loading>}
    {item && <section className="card"><h2>{item.etudiant}</h2>
      <p>{dt.format(new Date(item.dateHeureDebut))} · {item.salle.code} · {item.salle.batiment}</p>
      <a href={apiUrl('/internships/' + item.conventionId + '/final-report/pdf')}>Télécharger le rapport final</a>
      <h3>Jury</h3><ul>{item.jury.map(member => <li key={member.enseignantId}>{labels[member.fonction]} · {member.nom}
        {member.note !== null && ' · ' + decimal.format(member.note) + '/20'}</li>)}</ul>
      {mutable && own && !item.resultat && <form className="inline-form" onSubmit={event => {
        event.preventDefault()
        run(base + '/grades', {note: Number(new FormData(event.currentTarget).get('note'))})
      }}><label>Votre note sur 20<input name="note" type="number" min="0" max="20" step="0.01" defaultValue={own.note ?? undefined} required /></label>
        <button disabled={action.busy}>Enregistrer la note</button></form>}
      {mutable && coordinator && !item.resultat && <button disabled={action.busy || item.jury.some(member => member.note === null)}
        onClick={() => run(base + '/validate-pv')}>Valider le procès-verbal</button>}
      {item.resultat && <><h3>Résultat</h3><p>{decimal.format(item.resultat.noteFinale)}/20 · {item.resultat.admis ? 'Admis' : 'Non admis'}
        {item.resultat.mention && ' · ' + item.resultat.mention.toLowerCase().replaceAll('_',' ')}</p>
        <ul>{Array.from({length: item.resultat.version},(_,index) => index + 1).map(version => <li key={version}>
          <a href={apiUrl(base + '/pv/' + version)}>Télécharger le PV · version {version}</a></li>)}</ul></>}
      {item.resultat && !item.archivee && (own || coordinator) && <form className="inline-form" onSubmit={event => {
        event.preventDefault()
        const data = new FormData(event.currentTarget)
        run(base + '/grade-correction-requests',{ enseignantId: own?.enseignantId ?? Number(data.get('enseignant')),
          nouvelleNoteProposee: Number(data.get('note')), motif: data.get('motif') })
      }}><h3>Demander une correction</h3>
        {coordinator && <label>Juré concerné<select name="enseignant" required>
          {item.jury.map(member => <option key={member.enseignantId} value={member.enseignantId}>{member.nom}</option>)}</select></label>}
        <label>Note proposée<input type="number" name="note" min="0" max="20" step="0.01" required /></label>
        <Field name="motif" label="Motif de correction" maxLength={500} required /><button disabled={action.busy}>Envoyer la demande</button>
      </form>}
      {item.corrections.map(correction => <article key={correction.id}><h3>{labels[correction.statut]}</h3>
        <p>{decimal.format(correction.notePrecedente)}/20 → {decimal.format(correction.noteProposee)}/20 · {correction.motif}</p>
        {correction.motifDecision && <p>{correction.motifDecision}</p>}
        {coordinator && !item.archivee && correction.statut === 'A_TRAITER' && <form className="inline-form"
          onSubmit={event => { event.preventDefault(); run(base + '/grade-correction-requests/' + correction.id + '/reject',
            {motif: new FormData(event.currentTarget).get('motif')}) }}>
          <button type="button" disabled={action.busy} onClick={() => run(base + '/grade-correction-requests/' + correction.id + '/approve')}>Approuver et réviser le PV</button>
          <Field name="motif" label="Motif de refus" maxLength={500} required />
          <button className="secondary" disabled={action.busy}>Refuser la correction</button>
        </form>}
      </article>)}
    </section>}
  </>
}
