import { useState } from 'react'
import { api, apiUrl } from './api'
import type { Page } from './api'
import type { Application } from './internships'
import type { Convention } from './conventions'
import type { DefenseList } from './defenses'
import { EmptyState, Feedback, Field, Loading, useAction, useData } from './ui'

type Year = { id: number; libelle: string; active: boolean; cloturee: boolean }
type Student = { candidaturesActives: number; conventions: { id: number; numero: string | null; statut: string }[];
  echeances: { type: string; id: number; titre: string; date: string }[] }
type Category = { libelle: string; nombre: number }
type Coordinator = { offres: number; etudiants: number; places: number; tauxPlacement: number; conventionsEnAttente: number;
  secteurs: Category[]; villes: Category[]; encadrants: Category[]; peutCloturer: boolean;
  sansStage: number; etudiantsEnAttente: number; entreprisesAutorisees: number; demandesEntrepriseEnAttente: number;
  offresActives: number; offresAValider: number; candidaturesActives: number; entretiensProgrammes: number;
  signaturesEnAttente: number; rapportsEnRetard: number; soutenancesProgrammees: number; chargeEncadrement: number;
  candidaturesParStatut: Category[]; conventionsParStatut: Category[]; resultatsSoutenances: Category[] }
type Parameter = { cle: string; description: string; valeurNumerique: number; unite: string }
type Company = { offresActives: number; candidaturesRecues: number; entretiensAVenir: number; stagiaires: number }
type Teacher = { etudiantsEncadres: number; rapportsDisponibles: number; soutenancesAVenir: number; notesASaisir: number }
const date = new Intl.DateTimeFormat('fr-MA',{dateStyle:'medium',timeStyle:'short',timeZone:'Africa/Casablanca'})
const decimal = new Intl.NumberFormat('fr-MA', { maximumFractionDigits: 2 })
const status: Record<string,string> = { BROUILLON: 'Brouillon', A_VALIDER: 'À valider', VALIDEE: 'Validée', REFUSEE: 'Refusée',
  SIGNEE: 'Signée', ANNULEE: 'Annulée', CONFIRMATION: 'Confirmation', ENTRETIEN: 'Entretien', SOUTENANCE: 'Soutenance',
  RAPPORT: 'Rapport d’avancement', SIGNATURE: 'Début de stage · signature requise', SOUMISE: 'Soumise', EN_EXAMEN: 'En examen',
  ACCEPTEE: 'Acceptée', RETIREE: 'Retirée', CONFIRMEE: 'Confirmée', EXPIREE: 'Expirée' }

function Indicators({ items }: { items: {label: string; value: number; route: string}[] }) {
  return <div className="indicator-grid">{items.map(item =>
    <a className="card indicator" href={'#' + item.route} key={item.label}>
      <span>{item.label}</span><strong>{decimal.format(item.value)}</strong><span aria-hidden="true">↗</span>
    </a>)}</div>
}

function DashboardList({ title, href, action, items, loading, error, empty }: {
  title: string; href: string; action: string; items?: { href: string; label: string; detail: string }[];
  loading: boolean; error?: string; empty: string;
}) {
  return <section className="card dashboard-panel">
    <div className="section-heading"><h2>{title}</h2><a href={href}>{action}</a></div>
    {loading && <Loading />}
    <Feedback error={error} />
    {items && (items.length ? <ul className="dashboard-list">{items.map(item => <li key={item.href}>
      <div className="dashboard-line"><a href={item.href}>{item.label}</a><small>{item.detail}</small></div>
    </li>)}</ul> : <EmptyState>{empty}</EmptyState>)}
  </section>
}

export function CompanyDashboard() {
  const result = useData<Company>('/dashboard/company')
  const records = useData<Page<Application>>('/applications?page=0')
  const data = result?.data
  return <><Feedback error={result?.error} />{!result && <Loading>Chargement de l’activité de recrutement…</Loading>}
    {data && <Indicators items={[
    {label:'Offres actives',value:data.offresActives,route:'offres'},
    {label:'Candidatures reçues',value:data.candidaturesRecues,route:'candidatures'},
    {label:'Entretiens à venir',value:data.entretiensAVenir,route:'candidatures'},
    {label:'Stagiaires avec convention signée',value:data.stagiaires,route:'conventions'},
    ]} />}
    <DashboardList title="Candidatures" href="#candidatures" action="Voir toutes les candidatures" loading={!records}
      error={records?.error} empty="Vous n’avez reçu aucune candidature."
      items={records?.data?.content.slice(0, 4).map(item => ({ href: `#candidatures/${item.id}`,
        label: item.offre, detail: item.entretien ? `${item.etudiant} · Entretien le ${date.format(new Date(item.entretien.dateHeure))}` : item.etudiant }))} />
  </>
}

export function TeacherDashboard() {
  const result = useData<Teacher>('/dashboard/teacher')
  const conventions = useData<Page<Convention>>('/conventions?page=0')
  const defenses = useData<DefenseList>('/defenses?page=0')
  const data = result?.data
  return <><Feedback error={result?.error} />{!result && <Loading>Chargement de l’activité pédagogique…</Loading>}
    {data && <Indicators items={[
    {label:'Étudiants encadrés',value:data.etudiantsEncadres,route:'conventions'},
    {label:'Rapports à consulter',value:data.rapportsDisponibles,route:'conventions'},
    {label:'Soutenances à venir',value:data.soutenancesAVenir,route:'soutenances'},
    {label:'Notes à saisir',value:data.notesASaisir,route:'soutenances'},
    ]} />}
    <div className="dashboard">
      <DashboardList title="Dossiers encadrés" href="#conventions" action="Voir les stages" loading={!conventions}
        error={conventions?.error} empty="Aucun dossier d’encadrement disponible."
        items={conventions?.data?.content.slice(0, 4).map(item => ({ href: `#conventions/${item.id}`,
          label: item.etudiant, detail: item.entreprise }))} />
      <DashboardList title="Calendrier et jurys" href="#soutenances" action="Voir le calendrier" loading={!defenses}
        error={defenses?.error} empty="Aucune soutenance à afficher."
        items={defenses?.data?.contenu.slice(0, 4).map(item => ({ href: `#soutenances/${item.id}`,
          label: item.etudiant, detail: `${date.format(new Date(item.dateHeureDebut))} · ${item.salle.code}` }))} />
    </div>
  </>
}

export function StudentDashboard() {
  const result = useData<Student>('/dashboard/student')
  if (!result) return <Loading>Chargement du suivi…</Loading>
  const data = result.data
  return <><Feedback error={result.error} />
    {data && <div className="dashboard student-dashboard">
      <section className="card dashboard-panel"><h2>Prochaines échéances</h2>{data.echeances.length ?
        <ul className="dashboard-list">{data.echeances.map(e => <li key={e.type + e.id}>
          <div className="dashboard-line"><a href={(e.type === 'SOUTENANCE' ? '#soutenances/' :
            ['RAPPORT', 'SIGNATURE'].includes(e.type) ? '#conventions/' : '#candidatures/') + e.id}>{e.titre}</a>
            <small>{status[e.type] ?? e.type} · <time dateTime={e.date}>{date.format(new Date(e.date))}</time></small></div>
        </li>)}</ul> : <EmptyState>Aucune échéance programmée.</EmptyState>}</section>
      <section className="card dashboard-panel"><h2>Mon parcours</h2>
        <ul className="dashboard-list"><li className="dashboard-line"><a href="#candidatures">Consulter mes candidatures</a>
          <strong>{data.candidaturesActives} en cours</strong></li></ul>
        <h3>Conventions</h3>{data.conventions.length ? <ul className="dashboard-list">{data.conventions.map(c =>
          <li key={c.id}><a href={'#conventions/' + c.id}>{c.numero ?? 'Convention ' + c.id}</a>
            <span className={`badge ${c.statut.toLowerCase()}`}>{status[c.statut] ?? c.statut}</span></li>)}</ul>
          : <EmptyState>Aucune convention.</EmptyState>}
      </section>
    </div>}
  </>
}

function Histogram({ title, items }: { title: string; items: Category[] }) {
  const max = Math.max(1,...items.map(item => item.nombre))
  return <section className="card"><h2>{title}</h2>{items.length ? <ul className="chart-list">{items.map((item,index) =>
    <li key={item.libelle + index}><div className="chart-label"><span>{status[item.libelle] ?? item.libelle}</span><strong>{decimal.format(item.nombre)}</strong></div>
      <span className="chart-track" aria-hidden="true"><span style={{ width: `${100 * item.nombre / max}%` }} /></span></li>)}</ul>
    : <EmptyState>Aucune donnée pour cette année.</EmptyState>}</section>
}

export function CoordinatorDashboard() {
  const [yearId, setYear] = useState('')
  const [type, setType] = useState('')
  const [revision, refresh] = useState(0)
  const years = useData<Year[]>('/referentials/academic-years',revision)
  const selected = yearId || String((years?.data?.find(y => y.active) ?? years?.data?.[0])?.id ?? '')
  const year = years?.data?.find(y => String(y.id) === selected)
  const dashboard = useData<Coordinator>(selected ? '/dashboard/coordinator?anneeId=' + selected
    + (type ? '&typeStage=' + encodeURIComponent(type) : '') : null,revision)
  const action = useAction()
  const data = dashboard?.data
  return <>
    <section className="card dashboard-panel"><div className="section-heading"><h2>Indicateurs de la filière</h2>
      <label>Année universitaire<select value={selected} onChange={event => setYear(event.currentTarget.value)}>
        {!years?.data?.length && <option value="">Aucune année</option>}
        {years?.data?.map(y => <option key={y.id} value={y.id}>{y.libelle}{y.cloturee ? ' · archivée' : ''}</option>)}
      </select></label>
      <label>Type de stage<select value={type} onChange={event => setType(event.currentTarget.value)}>
        <option value="">Tous les stages</option><option value="STAGE_INITIATION">Stage d’initiation</option>
        <option value="STAGE_ETE">Stage d’été</option><option value="PFE">PFE</option>
      </select></label></div>
      <Feedback error={years?.error || dashboard?.error} />
      {(!years || (selected && !dashboard)) && <Loading>Chargement des indicateurs…</Loading>}
      {data && <><div className="coordinator-metrics">
        <div><span>Taux de placement</span><strong>{decimal.format(data.tauxPlacement)} %</strong>
          <small>{decimal.format(data.places)} sur {decimal.format(data.etudiants)} étudiants avec convention signée</small></div>
        <div><span>Étudiants inscrits</span><strong>{decimal.format(data.etudiants)}</strong></div>
        <div><span>Étudiants placés</span><strong>{decimal.format(data.places)}</strong></div>
        <div><span>{type ? 'Étudiants sans stage de ce type' : 'Étudiants sans stage'}</span><strong>{decimal.format(data.sansStage)}</strong></div>
      </div>
        <Indicators items={[
          { label:'Comptes étudiants à valider', value:data.etudiantsEnAttente, route:'comptes' },
          { label:'Entreprises autorisées (filière)', value:data.entreprisesAutorisees, route:'comptes' },
          { label:'Demandes entreprise (filière)', value:data.demandesEntrepriseEnAttente, route:'comptes' },
          { label:'Offres actives', value:data.offresActives, route:'offres' },
          { label:'Offres à valider', value:data.offresAValider, route:'offres' },
          { label:'Candidatures actives', value:data.candidaturesActives, route:'candidatures' },
          { label:'Entretiens programmés', value:data.entretiensProgrammes, route:'candidatures' },
          { label:'Conventions à valider', value:data.conventionsEnAttente, route:'conventions' },
          { label:'Signatures en attente', value:data.signaturesEnAttente, route:'conventions' },
          { label:'Rapports en retard', value:data.rapportsEnRetard, route:'conventions' },
          { label:'Soutenances programmées', value:data.soutenancesProgrammees, route:'soutenances' },
          { label:'Charge d’encadrement', value:data.chargeEncadrement, route:'conventions' },
        ]} />
        <details className="help-tip"><summary>Calcul du taux de placement</summary>
          <p>Part des étudiants inscrits dans la filière qui ont une convention signée pour l’année sélectionnée.
            Le filtre de stage s’applique aux conventions prises en compte dans le placement. Les autorisations
            d’entreprise couvrent la filière, indépendamment de l’année et du type.</p></details>
        <div className="actions export-actions">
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
    {data && <div className="dashboard coordinator-charts">
      <Histogram title="Placement des étudiants" items={[{libelle:'Avec stage',nombre:data.places},{libelle:'Sans stage',nombre:data.sansStage}]} />
      <Histogram title="Offres par secteur" items={data.secteurs} />
      <Histogram title="Offres par ville" items={data.villes} />
      <Histogram title="Candidatures par statut" items={data.candidaturesParStatut} />
      <Histogram title="Conventions par statut" items={data.conventionsParStatut} />
      <Histogram title="Charge d’encadrement" items={data.encadrants} />
      <Histogram title="Soutenances et résultats" items={data.resultatsSoutenances} />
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
