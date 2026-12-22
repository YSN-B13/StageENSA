import { useState } from 'react'
import { api, apiUrl } from './api'
import { Feedback, Field, useAction, useData } from './ui'

type Year = { id: number; libelle: string; active: boolean; cloturee: boolean }
type Student = { candidaturesActives: number; conventions: { id: number; numero: string | null; statut: string }[];
  echeances: { type: string; id: number; titre: string; date: string }[] }
type Category = { libelle: string; nombre: number }
type Coordinator = { offres: number; etudiants: number; places: number; tauxPlacement: number; conventionsEnAttente: number;
  secteurs: Category[]; villes: Category[]; encadrants: Category[]; peutCloturer: boolean }
type Parameter = { cle: string; description: string; valeurNumerique: number; unite: string }
type Company = { offresActives: number; candidaturesRecues: number; entretiensAVenir: number; stagiaires: number }
type Teacher = { etudiantsEncadres: number; rapportsDisponibles: number; soutenancesAVenir: number; notesASaisir: number }
const date = new Intl.DateTimeFormat('fr-MA',{dateStyle:'medium',timeStyle:'short',timeZone:'Africa/Casablanca'})
const decimal = new Intl.NumberFormat('fr-MA', { maximumFractionDigits: 2 })
const quantity = (amount: number, singular: string, plural: string) =>
  amount + ' ' + (amount === 1 ? singular : plural)
const status: Record<string,string> = { BROUILLON: 'Brouillon', A_VALIDER: 'À valider', VALIDEE: 'Validée', REFUSEE: 'Refusée',
  SIGNEE: 'Signée', ANNULEE: 'Annulée', CONFIRMATION: 'Confirmation', ENTRETIEN: 'Entretien', SOUTENANCE: 'Soutenance',
  RAPPORT: 'Rapport d’avancement', SIGNATURE: 'Début de stage · signature requise' }

function Indicators({ items }: { items: {label: string; value: number; route: string}[] }) {
  return <div className="indicator-grid">{items.map(item =>
    <a className="card indicator" href={'#' + item.route} key={item.label}>
      <span>{item.label}</span><strong>{decimal.format(item.value)}</strong><span aria-hidden="true">↗</span>
    </a>)}</div>
}

export function CompanyDashboard() {
  const result = useData<Company>('/dashboard/company')
  if (!result) return <p role="status">Chargement de l’activité de recrutement…</p>
  const data = result.data
  return <><Feedback error={result.error} />{data && <Indicators items={[
    {label:'Offres actives',value:data.offresActives,route:'offres'},
    {label:'Candidatures reçues',value:data.candidaturesRecues,route:'candidatures'},
    {label:'Entretiens à venir',value:data.entretiensAVenir,route:'candidatures'},
    {label:'Stagiaires avec convention signée',value:data.stagiaires,route:'conventions'},
  ]} />}</>
}

export function TeacherDashboard() {
  const result = useData<Teacher>('/dashboard/teacher')
  if (!result) return <p role="status">Chargement de l’activité pédagogique…</p>
  const data = result.data
  return <><Feedback error={result.error} />{data && <Indicators items={[
    {label:'Étudiants encadrés',value:data.etudiantsEncadres,route:'conventions'},
    {label:'Rapports à consulter',value:data.rapportsDisponibles,route:'conventions'},
    {label:'Soutenances à venir',value:data.soutenancesAVenir,route:'soutenances'},
    {label:'Notes à saisir',value:data.notesASaisir,route:'soutenances'},
  ]} />}</>
}

export function StudentDashboard() {
  const result = useData<Student>('/dashboard/student')
  if (!result) return <p role="status">Chargement du suivi…</p>
  const data = result.data
  return <><Feedback error={result.error} />
    {data && <div className="dashboard">
      <section className="card"><h2>Candidatures</h2><p>{data.candidaturesActives} en cours</p>
        <a href="#candidatures">Consulter mes candidatures</a></section>
      <section className="card"><h2>Conventions</h2>{data.conventions.length ? <ul>{data.conventions.map(c =>
        <li key={c.id}><a href={'#conventions/' + c.id}>{c.numero ?? 'Convention ' + c.id}</a> · {status[c.statut]}</li>)}</ul>
        : <p>Aucune convention.</p>}</section>
      <section className="card"><h2>Prochaines échéances</h2>{data.echeances.length ? <ul>{data.echeances.map(e =>
        <li key={e.type + e.id}><a href={(e.type === 'SOUTENANCE' ? '#soutenances/' :
          ['RAPPORT', 'SIGNATURE'].includes(e.type) ? '#conventions/' : '#candidatures/') + e.id}>
          {status[e.type]} · {e.titre}</a> · {date.format(new Date(e.date))}</li>)}</ul> : <p>Aucune échéance programmée.</p>}</section>
    </div>}
  </>
}

function Histogram({ title, items }: { title: string; items: Category[] }) {
  const max = Math.max(1,...items.map(item => item.nombre))
  return <section className="card"><h3>{title}</h3>{items.length ? <ul>{items.map((item,index) =>
    <li key={item.libelle + index}><label>{item.libelle} · {item.nombre}<meter min={0} max={max} value={item.nombre} /></label></li>)}</ul>
    : <p>Aucune donnée pour cette année.</p>}</section>
}

export function CoordinatorDashboard() {
  const [yearId, setYear] = useState('')
  const [revision, refresh] = useState(0)
  const years = useData<Year[]>('/referentials/academic-years',revision)
  const selected = yearId || String((years?.data?.find(y => y.active) ?? years?.data?.[0])?.id ?? '')
  const year = years?.data?.find(y => String(y.id) === selected)
  const dashboard = useData<Coordinator>(selected ? '/dashboard/coordinator?anneeId=' + selected : null,revision)
  const action = useAction()
  const data = dashboard?.data
  return <>
    <section className="card"><h2>Indicateurs de la filière</h2>
      <label>Année universitaire<select value={selected} onChange={event => setYear(event.currentTarget.value)}>
        {!years?.data?.length && <option value="">Aucune année</option>}
        {years?.data?.map(y => <option key={y.id} value={y.id}>{y.libelle}{y.cloturee ? ' · archivée' : ''}</option>)}
      </select></label>
      <Feedback error={years?.error || dashboard?.error} />
      {data && <><p>{quantity(data.offres,'offre','offres')} · {quantity(data.conventionsEnAttente,'convention','conventions')} en attente</p>
        <p>{quantity(data.places,'étudiant','étudiants')} avec convention signée sur {data.etudiants} · {decimal.format(data.tauxPlacement)} %</p>
        <div className="actions">
          {[['students-without-internship','Étudiants sans stage'], ['conventions','Conventions'], ['defenses','Soutenances']].map(([key,label]) =>
            <a key={key} href={apiUrl('/exports/' + key + '?anneeId=' + selected)}>{label} (CSV)</a>)}
        </div></>}
      {year?.cloturee && <p>Année archivée en lecture seule.</p>}
      {year && !year.cloturee && data?.peutCloturer && <details><summary>Clôturer cette année pour toutes les filières</summary>
        <form className="inline-form" onSubmit={event => {
          event.preventDefault()
          const motif = new FormData(event.currentTarget).get('motif')
          void action.run(async () => {
            await api('/academic-years/' + selected + '/close','POST',{motif})
            refresh(value => value + 1)
          }, 'Année clôturée.')
        }}><Field name="motif" label="Motif de la clôture définitive" maxLength={500} required />
          <button disabled={action.busy}>Confirmer la clôture</button>
        </form></details>}
      {action.feedback}
    </section>
    {data && <div className="dashboard">
      <Histogram title="Offres par secteur" items={data.secteurs} />
      <Histogram title="Offres par ville" items={data.villes} />
      <Histogram title="Charge d’encadrement" items={data.encadrants} />
    </div>}
  </>
}

export function ParametersPage() {
  const [revision, refresh] = useState(0)
  const result = useData<Parameter[]>('/parameters',revision)
  const action = useAction()
  return <section className="card"><h2>Règles paramétrables</h2>
    <Feedback error={result?.error} />{action.feedback}
    {result?.data?.map(parameter => <form className="inline-form" key={parameter.cle + revision} onSubmit={event => {
      event.preventDefault()
      const value = Number(new FormData(event.currentTarget).get('valeur'))
      void action.run(async () => {
        await api('/parameters/' + parameter.cle,'PUT',{valeurNumerique:value})
        refresh(n => n + 1)
      }, 'Paramètre enregistré.')
    }}>
      <label>{parameter.description} ({parameter.unite})
        <input name="valeur" type="number" min="0.01" step="0.01" defaultValue={parameter.valeurNumerique} required />
      </label><button disabled={action.busy}>Enregistrer</button>
    </form>)}
  </section>
}
