import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { createRoot } from 'react-dom/client'
import { api, apiUrl, ApiError } from './api'
import type { AcademicYear, Account, Audit, Choice, Notice, Page, Profile, Role, Status } from './api'
import { Feedback, Field, Paged, useAction, useData } from './ui'
import { ApplicationsPage, OfferPage } from './internships'
import { ConventionsPage } from './conventions'
import { DefensesPage } from './defenses'
import { CompanyDashboard, CoordinatorDashboard, ParametersPage, StudentDashboard, TeacherDashboard } from './dashboards'
import './style.css'

const roles: Record<Role, string> = {
  ETUDIANT: 'Étudiant', ENTREPRISE: 'Entreprise', ENSEIGNANT: 'Enseignant', COORDINATEUR: 'Coordinateur',
}
const statuses: Record<Status, string> = { EN_ATTENTE: 'En attente', VALIDEE: 'Validée', REFUSEE: 'Refusée' }
const errorMessage = (error: unknown) => error instanceof Error ? error.message : 'Une erreur est survenue.'
const formValues = (form: HTMLFormElement) => Object.fromEntries(new FormData(form))
const date = (value: string) => new Intl.DateTimeFormat('fr-MA', {
  dateStyle: 'medium', timeStyle: 'short',
}).format(new Date(value))

function Identity({ profile }: { profile?: Profile }) {
  return <div className="fields">
    <Field name="nom" label="Nom" value={profile?.nom} maxLength={80} required />
    <Field name="prenom" label="Prénom" value={profile?.prenom} maxLength={80} required />
    <Field name="telephone" label="Téléphone" value={profile?.telephone} type="tel" maxLength={30} />
  </div>
}

function Credentials({ login = false }: { login?: boolean }) {
  return <div className="fields">
    <Field name="email" label="Adresse e-mail" type="email" required maxLength={190} />
    <Field name={login ? 'currentPassword' : 'password'} label="Mot de passe" type="password" required maxLength={72} />
  </div>
}

function PublicPage({ route, onLogin }: { route: string; onLogin: (profile: Profile) => void }) {
  const student = route === 'inscription-etudiant'
  const company = route === 'inscription-entreprise'
  const login = !student && !company
  const filieres = useData<Choice[]>(student ? '/referentials/filieres' : null)
  const years = useData<AcademicYear[]>(student ? '/referentials/academic-years' : null)
  const action = useAction()
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const values = formValues(event.currentTarget)
    if (login) {
      void action.run(async () => onLogin(await api('/auth/login', 'POST', {
        email: values.email, password: values.currentPassword,
      })))
      return
    }
    const data = student ? { ...values, filiereId: Number(values.filiereId),
      anneeUniversitaireId: Number(values.anneeUniversitaireId), anneeEtude: Number(values.anneeEtude) } : values
    void action.run(() => api(student ? '/auth/register/student' : '/auth/register/company', 'POST', data),
      company ? 'Compte créé. Vous pouvez vous connecter et suivre sa validation.' : 'Compte créé. Vous pouvez vous connecter.')
  }
  return <div className="public-shell">
    <header className="public-header"><Brand /><a href="#connexion">Se connecter</a></header>
    <main className="public-content">
      <aside className="intro"><p>ENSA Khouribga</p><h1>Votre espace de gestion des stages.</h1>
        <p>Étudiants, entreprises, enseignants et coordinateurs accèdent à leur espace StageENSA.</p></aside>
      <section className="card">
        <h2>{student ? 'Inscription étudiant' : company ? 'Inscription entreprise' : 'Connexion'}</h2>
        <form onSubmit={submit}>
          <Credentials login={login} />
          {!login && <Identity />}
          {student && <div className="fields">
            <Field name="numeroEtudiant" label="Numéro étudiant" maxLength={40} required />
            <label>Filière<select name="filiereId" required><option value="">Sélectionner</option>
              {filieres?.data?.map(item => <option key={item.id} value={item.id}>{item.libelle}</option>)}</select></label>
            <label>Année universitaire<select name="anneeUniversitaireId" required><option value="">Sélectionner</option>
              {years?.data?.filter(item => item.active && !item.cloturee).map(item =>
                <option key={item.id} value={item.id}>{item.libelle}</option>)}</select></label>
            <label>Année d’étude<select name="anneeEtude" required><option value="">Sélectionner</option>
              {[1, 2, 3, 4, 5].map(year => <option key={year} value={year}>{year}</option>)}</select></label>
          </div>}
          {student && <Feedback error={filieres?.error || years?.error} />}
          {company && <div className="fields">
            <Field name="raisonSociale" label="Raison sociale" maxLength={150} required />
            <Field name="secteur" label="Secteur" maxLength={100} required />
            <Field name="ville" label="Ville" maxLength={80} required />
            <Field name="responsableNom" label="Nom du responsable" maxLength={120} required />
          </div>}
          {action.feedback}
          <button disabled={action.busy || (student && (!filieres?.data || !years?.data))}>
            {action.busy ? 'En cours…' : login ? 'Se connecter' : 'Créer mon compte'}
          </button>
        </form>
        {login && <nav className="register-links" aria-label="Inscriptions">
          <a href="#inscription-etudiant">Inscription étudiant</a><a href="#inscription-entreprise">Inscription entreprise</a>
        </nav>}
      </section>
    </main>
  </div>
}

function Brand() {
  return <a className="brand" href="#accueil"><span aria-hidden="true">SE</span>StageENSA</a>
}

function ProfilePage({ profile, update }: { profile: Profile; update: (value: Profile) => void }) {
  const student = profile.etudiant
  const company = profile.entreprise
  const teacher = profile.enseignant
  const choices = useData<Choice[]>(student ? '/referentials/competences' : null)
  const action = useAction()
  const upload = useAction()
  const [editing, setEditing] = useState(0)
  function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const values = Object.fromEntries(form)
    delete values.competenceIds
    const data = student ? { ...values, competenceIds: form.getAll('competenceIds').map(Number) } : values
    void action.run(async () => {
      update(await api('/profile/me', 'PUT', data))
      setEditing(value => value + 1)
    }, 'Profil enregistré.')
  }
  return <div className="sections">
    <section className="card">
      <h2>Informations personnelles</h2><p className="muted">{profile.email}</p>
      {student && <p>{student.numeroEtudiant} · {student.filiereLibelle} · {student.anneeUniversitaire}</p>}
      {profile.coordinateur && <p>Filière administrée · {profile.coordinateur.filiereLibelle}</p>}
      {company && <p>{company.raisonSociale} · <Badge status={company.statutValidation} /></p>}
      {company?.motifRefus && <p className="alert">{company.motifRefus}</p>}
      <form onSubmit={save} key={editing}>
        <Identity profile={profile} />
        {student && <>
          <Field name="liensPro" label="Liens professionnels" value={student.liensPro} maxLength={500} />
          <fieldset><legend>Compétences</legend>
            {!choices && <p role="status">Chargement…</p>}
            <Feedback error={choices?.error} />
            <div className="checks">{choices?.data?.map(item => <label key={item.id}>
              <input type="checkbox" name="competenceIds" value={item.id}
                defaultChecked={student.competences.some(skill => skill.id === item.id)} />{item.libelle}</label>)}</div>
          </fieldset>
        </>}
        {company && <div className="fields">
          <Field name="secteur" label="Secteur" value={company.secteur} maxLength={100} required />
          <Field name="ville" label="Ville" value={company.ville} maxLength={80} required />
          <Field name="responsableNom" label="Responsable" value={company.responsableNom} maxLength={120} required />
        </div>}
        {teacher && <div className="fields">
          <Field name="departement" label="Département" value={teacher.departement} maxLength={120} />
          <Field name="specialite" label="Spécialité" value={teacher.specialite} maxLength={120} />
        </div>}
        {action.feedback}
        <button disabled={action.busy || Boolean(student && !choices?.data)}>Enregistrer le profil</button>
      </form>
    </section>
    {student && <section className="card">
      <h2>Curriculum vitae</h2>
      <p>{student.hasCv ? <a href={apiUrl(`/profile/students/${student.etudiantId}/cv`)}>Télécharger {student.cvOriginalName || 'le CV'}</a> : 'Aucun CV déposé.'}</p>
      <form onSubmit={event => {
        event.preventDefault()
        const form = event.currentTarget
        const data = new FormData(form)
        void upload.run(async () => { update(await api('/profile/me/cv', 'POST', data)); form.reset() }, 'CV enregistré.')
      }}>
        <label>Nouveau fichier PDF<input name="file" type="file" accept="application/pdf,.pdf" required /></label>
        {upload.feedback}<button disabled={upload.busy}>{student.hasCv ? 'Remplacer le CV' : 'Déposer le CV'}</button>
      </form>
    </section>}
  </div>
}

function Badge({ status }: { status: Status }) {
  return <span className={`badge ${status.toLowerCase()}`}>{statuses[status]}</span>
}

function Notifications({ refresh }: { refresh: () => void }) {
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const result = useData<Page<Notice>>(`/notifications?page=${page}`, revision)
  const action = useAction()
  return <section className="card">{action.feedback}
    <Paged result={result} page={page} setPage={setPage}>{items => <ul className="notices">
      {items.map(item => <li key={item.id}><div><strong>{item.titre}</strong>
        {!item.lu && <span className="badge en_attente">Non lue</span>}
        <p>{item.message}</p><small>{date(item.createdAt)}</small></div>
        {!item.lu && <button className="secondary" disabled={action.busy} onClick={() => void action.run(async () => {
          await api(`/notifications/${item.id}/read`, 'POST')
          setRevision(value => value + 1)
          refresh()
        })}>Marquer comme lue</button>}</li>)}
    </ul>}</Paged>
  </section>
}

function Accounts({ section }: { section: 'students' | 'companies' | 'teachers' }) {
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [status, setStatus] = useState('')
  const [reject, setReject] = useState<Account | null>(null)
  const options = section === 'companies' && status ? `&statut=${status}` : ''
  const result = useData<Page<Account>>(`/accounts/${section}?page=${page}${options}`, revision)
  const action = useAction()
  const change = (path: string, data?: object) => action.run(async () => {
    await api(path, 'POST', data)
    setRevision(value => value + 1)
    setReject(null)
  }, 'Modification enregistrée.')
  return <div className="sections">
    {section === 'teachers' && <section className="card">
      <h2>Créer un compte enseignant</h2>
      <form onSubmit={event => {
        event.preventDefault()
        const form = event.currentTarget
        const data = formValues(form)
        void action.run(async () => {
          await api('/accounts/teachers', 'POST', data)
          form.reset()
          setRevision(value => value + 1)
        }, 'Compte enseignant créé.')
      }}>
        <Credentials /><Identity />
        <div className="fields"><Field name="departement" label="Département" maxLength={120} />
          <Field name="specialite" label="Spécialité" maxLength={120} /></div>
        <button disabled={action.busy}>Créer le compte</button>
      </form>
    </section>}
    <section className="card">
      {action.feedback}
      {section === 'companies' && <label className="filter">Statut de validation
        <select value={status} onChange={event => { setStatus(event.target.value); setPage(0) }}>
          <option value="">Tous les statuts</option>
          {Object.entries(statuses).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select></label>}
      <Paged result={result} page={page} setPage={setPage}>{items => <div className="table-scroll">
        <table><thead><tr><th>Compte</th><th>Statut</th><th>Actions</th></tr></thead>
          <tbody>{items.map(item => <tr key={item.compteId}>
            <td><strong>{item.raisonSociale ?? `${item.prenom} ${item.nom}`}</strong><br />
              <span className="muted">{item.email}{item.numeroEtudiant ? ` · ${item.numeroEtudiant}` : ''}</span></td>
            <td><span className="badge">{item.actif ? 'Actif' : 'Désactivé'}</span>
              {item.statutValidation && <Badge status={item.statutValidation} />}
              {item.motifRefus && <p>{item.motifRefus}</p>}</td>
            <td><div className="actions">
              {item.statutValidation === 'EN_ATTENTE' && <>
                <button disabled={action.busy} onClick={() => void change(`/accounts/companies/${item.entrepriseId}/approve`)}>Valider</button>
                <button className="secondary" disabled={action.busy} onClick={() => setReject(item)}>Refuser</button>
              </>}
              <button className="secondary" disabled={action.busy} onClick={() => void change(
                `/accounts/${item.compteId}/${item.actif ? 'deactivate' : 'activate'}`,
              )}>{item.actif ? 'Désactiver' : 'Activer'}</button>
              {item.hasCv && <a href={apiUrl(`/profile/students/${item.etudiantId}/cv`)}>CV</a>}
            </div></td>
          </tr>)}</tbody>
        </table>
      </div>}</Paged>
    </section>
    {reject && <dialog ref={node => { if (node && !node.open) node.showModal() }} onCancel={() => setReject(null)}>
      <h2>Refuser {reject.raisonSociale}</h2>
      <form onSubmit={event => {
        event.preventDefault()
        void change(`/accounts/companies/${reject.entrepriseId}/reject`, formValues(event.currentTarget))
      }}>
        <label>Motif du refus<textarea name="motif" required maxLength={500} /></label>
        {action.feedback}
        <div className="actions"><button type="button" className="secondary" onClick={() => setReject(null)}>Annuler</button>
          <button disabled={action.busy}>Confirmer le refus</button></div>
      </form>
    </dialog>}
  </div>
}

function AuditPage() {
  const [page, setPage] = useState(0)
  const result = useData<Page<Audit>>(`/audit?page=${page}`)
  return <section className="card"><Paged result={result} page={page} setPage={setPage}>{items =>
    <div className="table-scroll"><table><thead><tr><th>Date</th><th>Ressource</th><th>Auteur</th><th>Décision</th><th>Motif</th></tr></thead>
      <tbody>{items.map(item => <tr key={item.id}><td>{date(item.createdAt)}</td>
        <td>{item.entiteType} #{item.entiteId}</td><td>Compte #{item.auteurCompteId}</td>
        <td>{item.decision.replaceAll('_', ' ')}</td><td>{item.motif}</td></tr>)}</tbody>
    </table></div>}</Paged></section>
}

const navigation = [
  ['accueil', 'Vue d’ensemble'], ['profil', 'Mon profil'], ['notifications', 'Notifications'],
] as const
const coordination = [
  ['etudiants', 'Étudiants'], ['entreprises', 'Entreprises'], ['enseignants', 'Enseignants'], ['journal', 'Journal des décisions'],
] as const

function Workspace({ profile, route, update, onLogout }: {
  profile: Profile; route: string; update: (value: Profile) => void; onLogout: () => void
}) {
  const [revision, setRevision] = useState(0)
  const unread = useData<{ unreadCount: number }>('/notifications/unread-count', revision)
  const action = useAction()
  const recruitmentNav = profile.role === 'ENSEIGNANT' ? [] : [
    ['offres', profile.role === 'ETUDIANT' ? 'Catalogue des offres' : profile.role === 'ENTREPRISE' ? 'Mes offres' : 'Offres de la filière'],
    ['candidatures', profile.role === 'ETUDIANT' ? 'Mes candidatures' : profile.role === 'ENTREPRISE' ? 'Candidatures reçues' : 'Candidatures de la filière'],
  ]
  const conventionNav = ['conventions', profile.role === 'ENSEIGNANT' ? 'Stages encadrés'
    : profile.role === 'COORDINATEUR' ? 'Conventions et suivi' : 'Mes conventions']
  const defenseNav = profile.role === 'ENTREPRISE' ? [] : [['soutenances', 'Soutenances']]
  const nav = [...navigation, ...recruitmentNav, conventionNav, ...defenseNav,
    ...(profile.role === 'COORDINATEUR' ? [...coordination, ['parametres', 'Paramètres']] : [])]
  const [section, resource] = route.split('/')
  const current = nav.find(item => item[0] === section) ?? nav[0]
  const count = unread?.data?.unreadCount
  const [menuOpen, setMenuOpen] = useState(false)
  const groups = [
    {label:'Espace personnel', keys:['accueil','profil','notifications']},
    {label:'Parcours de stage', keys:['offres','candidatures','conventions','soutenances']},
    {label:'Administration', keys:['etudiants','entreprises','enseignants','journal','parametres']},
  ]
  return <div className="workspace">
    <a className="skip-link" href="#contenu-principal" onClick={event => {
      event.preventDefault()
      document.getElementById('contenu-principal')?.focus()
    }}>Aller au contenu principal</a>
    <aside className="sidebar">
      <div className="sidebar-heading"><Brand /><button type="button" className="menu-toggle"
        aria-controls="workspace-navigation" aria-expanded={menuOpen} onClick={() => setMenuOpen(open => !open)}>
        {menuOpen ? 'Fermer' : 'Menu'}</button></div>
      <nav id="workspace-navigation" data-expanded={menuOpen} aria-label="Espace de travail">
        {groups.map(group => {
          const links = nav.filter(([key]) => group.keys.includes(key))
          return links.length ? <section className="nav-group" key={group.label} aria-label={group.label}>
            <span aria-hidden="true">{group.label}</span>
            {links.map(([key,label]) => <a href={`#${key}`} key={key} onClick={() => setMenuOpen(false)}
              aria-current={current[0] === key ? 'page' : undefined}>{label}</a>)}
          </section> : null
        })}
      </nav>
      <p>ENSA Khouribga</p>
    </aside>
    <div>
      <header className="workspace-header"><div><strong>{profile.prenom} {profile.nom}</strong><small>{roles[profile.role]}</small></div>
        <div className="actions"><a className="header-notice" href="#notifications">Notifications
          {Boolean(count) && <span className="badge">{count} non lues</span>}</a>
        <button className="secondary" disabled={action.busy} onClick={() => void action.run(async () => {
          try { await api('/auth/logout', 'POST') }
          catch (err) { if (!(err instanceof ApiError && err.status === 401)) throw err }
          onLogout()
        })}>Se déconnecter</button></div></header>
      <main className="workspace-main sections" id="contenu-principal" tabIndex={-1}>
        {action.feedback}<h1>{current[1]}</h1>
        {current[0] === 'accueil' && <div className="dashboard">
          <section className="card"><h2>{roles[profile.role]}</h2>
            {profile.entreprise && <><p>{profile.entreprise.raisonSociale} · <Badge status={profile.entreprise.statutValidation} /></p>
              {profile.entreprise.motifRefus && <p className="alert">{profile.entreprise.motifRefus}</p>}</>}
            {profile.etudiant && <p>{profile.etudiant.filiereLibelle} · {profile.etudiant.anneeUniversitaire}</p>}
            {profile.enseignant?.departement && <p>{profile.enseignant.departement}</p>}
            {profile.coordinateur && <p>{profile.coordinateur.filiereLibelle}</p>}
            <a href="#profil">Consulter mon profil</a>
          </section>
          <section className="card"><h2>Notifications</h2>
            {count !== undefined && <p>{count} notification{count !== 1 ? 's' : ''} non lue{count !== 1 ? 's' : ''}</p>}
            <Feedback error={unread?.error} /><a href="#notifications">Ouvrir les notifications</a>
          </section>
        </div>}
        {current[0] === 'accueil' && profile.role === 'ETUDIANT' && <StudentDashboard />}
        {current[0] === 'accueil' && profile.role === 'ENTREPRISE' && <CompanyDashboard />}
        {current[0] === 'accueil' && profile.role === 'ENSEIGNANT' && <TeacherDashboard />}
        {current[0] === 'accueil' && profile.role === 'COORDINATEUR' && <CoordinatorDashboard />}
        {current[0] === 'profil' && <ProfilePage profile={profile} update={update} />}
        {current[0] === 'notifications' && <Notifications refresh={() => setRevision(value => value + 1)} />}
        {current[0] === 'etudiants' && <Accounts key="students" section="students" />}
        {current[0] === 'entreprises' && <Accounts key="companies" section="companies" />}
        {current[0] === 'enseignants' && <Accounts key="teachers" section="teachers" />}
        {current[0] === 'journal' && <AuditPage />}
        {current[0] === 'offres' && <OfferPage key={resource || 'offres'} profile={profile} resource={resource} />}
        {current[0] === 'candidatures' && <ApplicationsPage key={resource || 'candidatures'} profile={profile} resource={resource} />}
        {current[0] === 'conventions' && <ConventionsPage key={resource || 'conventions'} profile={profile} resource={resource} />}
        {current[0] === 'soutenances' && <DefensesPage key={resource || 'soutenances'} profile={profile} resource={resource} />}
        {current[0] === 'parametres' && <ParametersPage />}
      </main>
    </div>
  </div>
}

function App() {
  const [route, setRoute] = useState(() => window.location.hash.slice(1))
  const [profile, setProfile] = useState<Profile | null>()
  const [error, setError] = useState('')
  const [attempt, retry] = useState(0)
  useEffect(() => {
    function change() { setRoute(window.location.hash.slice(1)) }
    function sessionEnded() { setProfile(null); window.location.hash = 'connexion' }
    window.addEventListener('hashchange', change)
    window.addEventListener('stageensa-session-ended', sessionEnded)
    return () => {
      window.removeEventListener('hashchange', change)
      window.removeEventListener('stageensa-session-ended', sessionEnded)
    }
  }, [])
  useEffect(() => {
    let current = true
    api<Profile>('/auth/me').then(value => { if (current) setProfile(value) }, err => {
      if (!current) return
      if (err instanceof ApiError && err.status === 401) setProfile(null)
      else setError(errorMessage(err))
    })
    return () => { current = false }
  }, [attempt])
  if (error) return <main className="card startup"><Feedback error={error} />
    <button onClick={() => { setError(''); retry(value => value + 1) }}>Réessayer</button></main>
  if (profile === undefined) return <main className="card startup" role="status">Connexion au service…</main>
  if (profile === null) return <PublicPage key={route} route={route} onLogin={value => {
    setProfile(value)
    window.location.hash = 'accueil'
  }} />
  return <Workspace profile={profile} route={route} update={setProfile} onLogout={() => {
    setProfile(null)
    window.location.hash = 'connexion'
  }} />
}

createRoot(document.getElementById('root')!).render(<App />)
