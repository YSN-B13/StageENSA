import { useState } from 'react'
import type { FormEvent } from 'react'
import { api, apiUrl } from './api'
import type { AcademicYear, Choice, Page, Profile, RecruitmentTrack, Status } from './api'
import { Feedback, Field, Paged, TableScroll, useAction, useData } from './ui'

const types = { STAGE_INITIATION: 'Stage d’initiation', STAGE_ETE: 'Stage d’été', PFE: 'PFE' }
const offerStates = {
  BROUILLON: 'Brouillon', EN_ATTENTE: 'En attente', PUBLIEE: 'Publiée', REFUSEE: 'Refusée', CLOTUREE: 'Clôturée',
}
const applicationStates = {
  SOUMISE: 'Soumise', EN_EXAMEN: 'En examen', ENTRETIEN: 'Entretien', ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée', RETIREE: 'Retirée', CONFIRMEE: 'Confirmée', ANNULEE: 'Annulée', EXPIREE: 'Expirée',
}
type Offer = {
  id: number; entrepriseId: number; entreprise: string; anneeUniversitaireId: number; anneeUniversitaire: string;
  titre: string; description: string; descriptionComplementaire: string | null; typeOffre: keyof typeof types;
  dureeMois: number; dateDebut: string; dateFin: string; dateLimite: string; nbPlaces: number;
  lieu: string; ville: string; placesReservees: number | null; confirmations: number | null;
  filieres: Choice[]; competences: Choice[]; statut: keyof typeof offerStates; motifRefus: string | null;
  eligible: boolean | null; anneeArchivee: boolean;
  publications: { filiereId: number; libelle: string; statut: Status; origine: string; motif: string | null }[];
}
const interviewStates = { PLANIFIE: 'Planifié', REALISE: 'Réalisé', ANNULE: 'Annulé', ABSENT: 'Absence constatée' }
type Interview = { dateHeure: string; modalite: 'PRESENTIEL' | 'VISIO'; lieuOuLien: string;
  statut: keyof typeof interviewStates | null; revision: number }
type InterviewHistory = Interview & { action: string; actionLe: string }
export type Application = {
  id: number; offreId: number; offre: string; entreprise: string; etudiant: string; filiere: string;
  typeOffre: keyof typeof types; anneeUniversitaire: string; statut: keyof typeof applicationStates; message: string | null;
  motifRefus: string | null; cvNom: string; lettreNom: string; deposeeLe: string; confirmationDeadline: string | null;
  expirationAtteinte: boolean; anneeArchivee: boolean; conventionId: number | null;
  entretien: Interview | null;
}

const timeZone = 'Africa/Casablanca'
const dateTime = new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium', timeStyle: 'short', timeZone })
const calendar = new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium', timeZone: 'UTC' })
const dateLabel = (value: string) => calendar.format(new Date(`${value}T00:00:00Z`))
const wallTime = new Intl.DateTimeFormat('sv-SE', { dateStyle: 'short', timeStyle: 'medium', timeZone })

function moroccanInstant(value: string) {
  const target = Date.parse(`${value}Z`)
  let guess = target
  for (let round = 0; round < 3; round += 1) {
    const seen = Date.parse(`${wallTime.format(guess).replace(' ', 'T')}Z`)
    if (seen === target) return new Date(guess).toISOString()
    guess += target - seen
  }
  throw new Error('Cette heure locale est indisponible. Sélectionnez un autre créneau.')
}

function statusBadge(value: string, name: string) {
  const tone = ['PUBLIEE', 'ACCEPTEE', 'CONFIRMEE'].includes(value) ? 'validee'
    : ['REFUSEE', 'EXPIREE'].includes(value) ? 'refusee' : value === 'EN_ATTENTE' ? 'en_attente' : ''
  return <span className={`badge ${tone}`}>{name}</span>
}

function FilterSelect({ name, label, options, selected }: {
  name: string; label: string; options: Record<string, string>; selected?: string
}) {
  return <label>{label}<select name={name} defaultValue={selected ?? ''}>
    <option value="">Tous</option>{Object.entries(options).map(([value, text]) =>
      <option key={value} value={value}>{text}</option>)}
  </select></label>
}

function query(form: HTMLFormElement) {
  const params = new URLSearchParams()
  for (const [key, value] of new FormData(form)) {
    if (typeof value === 'string' && value.trim()) params.set(key, value.trim())
  }
  return params.toString()
}

function OfferForm({ offer, onSaved }: { offer?: Offer; onSaved: (offer: Offer) => void }) {
  const action = useAction()
  const published = offer?.statut === 'PUBLIEE'
  const tracks = useData<RecruitmentTrack[]>(published ? null : '/profile/me/recruitment')
  const skills = useData<Choice[]>(published ? null : '/referentials/competences')
  const years = useData<AcademicYear[]>(published ? null : '/referentials/academic-years')

  function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const fields = Object.fromEntries(form)
    if (published && fields.dateLimite === offer.dateLimite) delete fields.dateLimite
    if (published && fields.dateLimite === '') delete fields.dateLimite
    const data = published ? fields : {
      ...fields, dureeMois: Number(fields.dureeMois), nbPlaces: Number(fields.nbPlaces),
      anneeUniversitaireId: Number(fields.anneeUniversitaireId), filiereIds: form.getAll('filiereIds').map(Number),
      competenceIds: form.getAll('competenceIds').map(Number),
    }
    void action.run(async () => onSaved(await api(offer ? `/offers/${offer.id}` : '/offers', offer ? 'PUT' : 'POST', data)))
  }

  return <section className="card"><h2>{offer ? 'Modifier l’offre' : 'Créer une offre'}</h2>
    <Feedback error={tracks?.error || skills?.error || years?.error} />
    <form onSubmit={save}>
      {!published && <>
        <Field name="titre" label="Titre" value={offer?.titre} maxLength={180} required />
        <label>Description<textarea name="description" defaultValue={offer?.description} maxLength={6000} required /></label>
        <div className="fields">
          <label>Type de stage<select name="typeOffre" defaultValue={offer?.typeOffre ?? ''} required>
            <option value="">Sélectionner</option>{Object.entries(types).map(([value, label]) =>
              <option key={value} value={value}>{label}</option>)}</select></label>
          <label>Année universitaire<select name="anneeUniversitaireId" required defaultValue={offer?.anneeUniversitaireId ?? ''}>
            <option value="">Sélectionner</option>{years?.data?.filter(y => !y.cloturee).map(y =>
              <option key={y.id} value={y.id}>{y.libelle}</option>)}</select></label>
          <label>Durée en mois<input name="dureeMois" type="number" min="1" max="6" defaultValue={offer?.dureeMois} required /></label>
          <label>Nombre de places<input name="nbPlaces" type="number" min="1" max="2147483647" defaultValue={offer?.nbPlaces} required /></label>
          <Field name="dateDebut" label="Début du stage" type="date" value={offer?.dateDebut} required />
          <Field name="dateFin" label="Fin du stage" type="date" value={offer?.dateFin} required />
          <Field name="ville" label="Ville du stage" value={offer?.ville} maxLength={80} required />
          <Field name="lieu" label="Lieu du stage" value={offer?.lieu} maxLength={120} required />
        </div>
        <label>Filières ciblées<select name="filiereIds" multiple size={4} required
          defaultValue={offer?.filieres.map(f => String(f.id)) ?? []}>
          {tracks?.data?.filter(f => f.statut === 'VALIDEE').map(f =>
            <option key={f.filiereId} value={f.filiereId}>{f.libelle}</option>)}
        </select></label>
        <label>Compétences recherchées<select name="competenceIds" multiple size={4}
          defaultValue={offer?.competences.map(c => String(c.id)) ?? []}>
          {skills?.data?.map(c => <option key={c.id} value={c.id}>{c.libelle}</option>)}
        </select></label>
      </>}
      <Field name="dateLimite" label="Date limite de candidature" type="date" value={offer?.dateLimite} required={!published} />
      <label>Description complémentaire<textarea name="descriptionComplementaire"
        maxLength={4000} defaultValue={offer?.descriptionComplementaire ?? ''} /></label>
      {action.feedback}
      <button disabled={action.busy || (!published && (!tracks?.data || !skills?.data || !years?.data))}>
        Enregistrer l’offre
      </button>
    </form>
  </section>
}

function OfferDetails({ profile, id }: { profile: Profile; id: string }) {
  const [revision, setRevision] = useState(0)
  const [edit, setEdit] = useState(false)
  const [reject, setReject] = useState(false)
  const [remove, setRemove] = useState(false)
  const result = useData<Offer>(`/offers/${id}`, revision)
  const action = useAction()
  const offer = result?.data
  const refresh = () => { setEdit(false); setReject(false); setRemove(false); setRevision(n => n + 1) }
  if (!offer) return result?.error ? <Feedback error={result.error} /> : <p role="status">Chargement…</p>
  const company = profile.role === 'ENTREPRISE' && !offer.anneeArchivee
  const coordinator = profile.role === 'COORDINATEUR' && !offer.anneeArchivee
  const act = (command: string, data?: object) => void action.run(async () => {
    await api(`/offers/${id}/${command}`, 'POST', data)
    refresh()
  }, 'Offre mise à jour.')

  return <div className="sections">
    <a href="#offres">Retour aux offres</a>
    <section className="card">
      <div className="actions"><h2>{offer.titre}</h2>{statusBadge(offer.statut, offerStates[offer.statut])}</div>
      <p>{offer.entreprise} · {offer.ville} · {types[offer.typeOffre]} · {offer.anneeUniversitaire}</p>
      <p className="preserve-lines">{offer.description}</p>
      {offer.descriptionComplementaire && <p className="preserve-lines">{offer.descriptionComplementaire}</p>}
      <dl className="facts">
        <div><dt>Période</dt><dd>{dateLabel(offer.dateDebut)} – {dateLabel(offer.dateFin)} ({offer.dureeMois} mois)</dd></div>
        <div><dt>Lieu</dt><dd>{offer.lieu}</dd></div>
        <div><dt>Date limite</dt><dd>{dateLabel(offer.dateLimite)}</dd></div>
        <div><dt>Places</dt><dd>{offer.nbPlaces}{offer.placesReservees !== null &&
          ` · ${offer.placesReservees} réservées, dont ${offer.confirmations} confirmées`}</dd></div>
        <div><dt>Filières</dt><dd>{offer.filieres.map(f => f.libelle).join(', ')}</dd></div>
        {offer.competences.length > 0 && <div><dt>Compétences</dt><dd>{offer.competences.map(c => c.libelle).join(', ')}</dd></div>}
      </dl>
      {offer.motifRefus && <p className="alert">{offer.motifRefus}</p>}
      {offer.publications.length > 0 && <ul>{offer.publications.map(decision =>
        <li key={decision.filiereId}>{decision.libelle} · {decision.statut === 'VALIDEE' ? 'Publiée' : offerStates[decision.statut]}
          {decision.origine === 'HERITEE' && ' · Décision héritée'}{decision.motif && ` · ${decision.motif}`}</li>)}</ul>}
      {offer.anneeArchivee && <p>Année archivée · lecture seule</p>}
      {action.feedback}
      <div className="actions">
        {company && offer.statut === 'BROUILLON' && <button disabled={action.busy} onClick={() => act('submit')}>Soumettre</button>}
        {company && offer.statut === 'REFUSEE' && <button disabled={action.busy} onClick={() => act('correct')}>Corriger l’offre</button>}
        {company && ['BROUILLON', 'PUBLIEE'].includes(offer.statut) && <button className="secondary" onClick={() => setEdit(!edit)}>Modifier</button>}
        {company && offer.statut === 'PUBLIEE' && <button className="secondary" disabled={action.busy} onClick={() => act('close')}>Clôturer</button>}
        {company && <button className="secondary" onClick={() => setRemove(!remove)}>Supprimer</button>}
        {coordinator && ['EN_ATTENTE', 'PUBLIEE'].includes(offer.statut) &&
          offer.publications.some(decision => decision.statut === 'EN_ATTENTE') && <>
          <button disabled={action.busy} onClick={() => act('approve')}>Publier l’offre</button>
          <button className="secondary" onClick={() => setReject(!reject)}>Refuser l’offre</button>
        </>}
        {profile.role === 'ETUDIANT' && offer.eligible && <a href="#candidater" onClick={event => {
          event.preventDefault()
          document.getElementById('candidater')?.scrollIntoView({ behavior: 'smooth' })
        }}>Postuler</a>}
      </div>
      {remove && <p>Supprimer définitivement cette offre ? <button disabled={action.busy} onClick={() => void action.run(async () => {
        await api(`/offers/${id}`, 'DELETE')
        window.location.hash = 'offres'
      })}>Confirmer la suppression</button></p>}
      {reject && <form className="inline-form" onSubmit={event => {
        event.preventDefault()
        act('reject', Object.fromEntries(new FormData(event.currentTarget)))
      }}><label>Motif du refus<textarea name="motif" maxLength={500} required /></label>
        <button disabled={action.busy}>Confirmer le refus</button></form>}
      {profile.role === 'ETUDIANT' && !offer.eligible && <p className="muted">Cette offre est visible dans le catalogue. Votre inscription ne vous permet pas d’y candidater.</p>}
    </section>
    {edit && <OfferForm offer={offer} onSaved={refresh} />}
    {profile.role === 'ETUDIANT' && offer.eligible && <ApplicationForm offer={offer} />}
  </div>
}

function ApplicationForm({ offer }: { offer: Offer }) {
  const action = useAction()
  return <section className="card" id="candidater"><h2>Déposer ma candidature</h2>
    <form onSubmit={event => {
      event.preventDefault()
      const data = new FormData(event.currentTarget)
      data.set('offreId', String(offer.id))
      void action.run(async () => {
        const created = await api<Application>('/applications', 'POST', data)
        window.location.hash = `candidatures/${created.id}`
      })
    }}>
      <label>CV PDF<input name="cv" type="file" accept="application/pdf,.pdf" required /></label>
      <label>Lettre de motivation PDF<input name="lettreMotivation" type="file" accept="application/pdf,.pdf" required /></label>
      <label>Message<textarea name="message" maxLength={2000} /></label>
      {action.feedback}<button disabled={action.busy}>Envoyer ma candidature</button>
    </form>
  </section>
}

function OfferList({ profile }: { profile: Profile }) {
  const [filter, setFilter] = useState('')
  const [page, setPage] = useState(0)
  const result = useData<Page<Offer>>(`/offers?page=${page}&${filter}`)
  const skills = useData<Choice[]>('/referentials/competences')
  const companies = useData<Choice[]>(profile.role === 'ETUDIANT' ? '/offers/companies' : null)
  return <div className="sections">
    <section className="card dashboard-panel offer-filters">
      <div className="section-heading"><h2>Recherche et filtres</h2>
        {profile.role === 'ENTREPRISE' && profile.entreprise?.statutValidation === 'VALIDEE' &&
          <a className="button" href="#offres/nouvelle">Créer une offre</a>}
      </div>
      {profile.role === 'ENTREPRISE' && profile.entreprise?.statutValidation !== 'VALIDEE' &&
        <p className="alert">Le coordinateur doit valider votre entreprise avant la création d’une offre.</p>}
      <form onSubmit={event => { event.preventDefault(); setFilter(query(event.currentTarget)); setPage(0) }}>
        <div className="fields">
          <Field name="q" label="Rechercher par mot-clé ou entreprise" maxLength={180} />
          <Field name="ville" label="Ville" maxLength={80} />
          <FilterSelect name="typeOffre" label="Type de stage" options={types} />
          <FilterSelect name="competenceId" label="Compétence" options={Object.fromEntries(skills?.data?.map(s => [String(s.id), s.libelle]) ?? [])} />
          {profile.role === 'ETUDIANT' && <FilterSelect name="entrepriseId" label="Entreprise"
            options={Object.fromEntries(companies?.data?.map(item => [String(item.id), item.libelle]) ?? [])} />}
          {profile.role !== 'ETUDIANT' && <FilterSelect name="statut" label="Statut" options={offerStates} />}
        </div>
        <div className="actions"><button>Filtrer les offres</button>
          <button type="reset" className="secondary" onClick={() => { setFilter(''); setPage(0) }}>Effacer les filtres</button></div>
      </form>
    </section>
    <Paged result={result} page={page} setPage={setPage}>{items => <div className="recruitment-grid">
      {items.map(offer => <article className="card offer-card" key={offer.id}>
        <p className="offer-type">{types[offer.typeOffre]} · {offer.dureeMois} mois</p>
        <h2><a href={`#offres/${offer.id}`}>{offer.titre}</a></h2>
        <p>{offer.entreprise} · {offer.ville}</p>
        <p className="muted">Jusqu’au <time dateTime={offer.dateLimite}>{dateLabel(offer.dateLimite)}</time></p>
        {profile.role === 'ETUDIANT' ? <span className="badge">{offer.eligible ? 'Filière et niveau admissibles' : 'Hors critères de candidature'}</span>
          : statusBadge(offer.statut, offerStates[offer.statut])}
      </article>)}
    </div>}</Paged>
  </div>
}

export function OfferPage({ profile, resource }: { profile: Profile; resource?: string }) {
  if (!resource) return <OfferList profile={profile} />
  if (resource === 'nouvelle' && profile.role === 'ENTREPRISE' && profile.entreprise?.statutValidation === 'VALIDEE') {
    return <OfferForm onSaved={offer => { window.location.hash = `offres/${offer.id}` }} />
  }
  return /^\d+$/.test(resource) ? <OfferDetails profile={profile} id={resource} /> : <Feedback error="Offre indisponible." />
}

function ApplicationDetail({ profile, id }: { profile: Profile; id: string }) {
  const [revision, setRevision] = useState(0)
  const [panel, setPanel] = useState('')
  const result = useData<Application>(`/applications/${id}`, revision)
  const history = useData<InterviewHistory[]>(result?.data?.entretien ? `/applications/${id}/interview/history` : null, revision)
  const action = useAction()
  const value = result?.data
  if (!value) return result?.error ? <Feedback error={result.error} /> : <p role="status">Chargement…</p>
  const active = ['SOUMISE', 'EN_EXAMEN', 'ENTRETIEN'].includes(value.statut)
  const meeting = value.entretien
  const displayedStatus = value.expirationAtteinte ? 'EXPIREE' : value.statut
  const mutate = (operation: string, data?: object) => void action.run(async () => {
    await api(`/applications/${id}/${operation}`, 'POST', data)
    setPanel('')
    setRevision(n => n + 1)
  }, 'Candidature mise à jour.')

  return <div className="sections"><a href="#candidatures">Retour aux candidatures</a>
    <section className="card">
      <h2>{value.offre}</h2>{statusBadge(displayedStatus, applicationStates[displayedStatus])}
      <p>{value.entreprise} · {types[value.typeOffre]} · {value.anneeUniversitaire}</p>
      <p>{value.etudiant} · {value.filiere} · Dépôt le {dateTime.format(new Date(value.deposeeLe))}</p>
      {value.message && <p className="preserve-lines">{value.message}</p>}
      {value.motifRefus && <p className="alert">Motif du refus · {value.motifRefus}</p>}
      {value.anneeArchivee && <p>Année archivée · lecture seule</p>}
      {value.confirmationDeadline && <p>Échéance de confirmation · {dateTime.format(new Date(value.confirmationDeadline))} (heure du Maroc)</p>}
      {value.conventionId && <p className="success"><a href={`#conventions/${value.conventionId}`}>Ouvrir la convention n° {value.conventionId}</a></p>}
      <p className="actions">
        <a href={apiUrl(`/applications/${id}/documents/cv`)}>CV · {value.cvNom}</a>
        <a href={apiUrl(`/applications/${id}/documents/lettre`)}>Lettre · {value.lettreNom}</a>
      </p>
      {action.feedback}
      {!value.anneeArchivee && <div className="actions">
        {profile.role === 'ETUDIANT' && active &&
          <button className="secondary" onClick={() => setPanel('withdraw')}>Retirer ma candidature</button>}
        {profile.role === 'ETUDIANT' && displayedStatus === 'ACCEPTEE' &&
          <button onClick={() => setPanel('confirm')}>Confirmer le stage</button>}
        {profile.role === 'ENTREPRISE' && value.statut === 'SOUMISE' &&
          <button disabled={action.busy} onClick={() => mutate('review')}>Mettre en examen</button>}
        {profile.role === 'ENTREPRISE' && value.statut === 'EN_EXAMEN' &&
          <button onClick={() => setPanel('interview')}>Planifier un entretien</button>}
        {profile.role === 'ENTREPRISE' && value.statut === 'ENTRETIEN' && meeting && <>
          {(meeting.statut === 'PLANIFIE' || meeting.statut === 'ANNULE') &&
            <button disabled={action.busy} onClick={() => setPanel('reschedule')}>Replanifier l’entretien</button>}
          {meeting.statut === 'PLANIFIE' && <>
            <button className="secondary" disabled={action.busy} onClick={() => mutate('interview/cancel', { revision: meeting.revision })}>Annuler le rendez-vous</button>
            {Date.now() > Date.parse(meeting.dateHeure) && <>
              <button disabled={action.busy} onClick={() => mutate('interview/complete', { revision: meeting.revision })}>Confirmer la réalisation</button>
              <button className="secondary" disabled={action.busy} onClick={() => mutate('interview/absent', { revision: meeting.revision })}>Constater l’absence</button>
            </>}
          </>}
          {meeting.statut === 'REALISE' && <button disabled={action.busy} onClick={() => mutate('accept')}>Accepter</button>}
          {(meeting.statut === 'REALISE' || meeting.statut === 'ABSENT') &&
            <button className="secondary" onClick={() => setPanel('reject')}>Refuser la candidature</button>}
        </>}
      </div>}
      {panel === 'confirm' && <p>La confirmation annulera vos autres acceptations du même type et de la même année.
        {' '}<button disabled={action.busy} onClick={() => mutate('confirm')}>Valider la confirmation</button></p>}
      {panel === 'withdraw' && <p>Le retrait est définitif pour cette offre.
        {' '}<button disabled={action.busy} onClick={() => mutate('withdraw')}>Confirmer le retrait</button></p>}
      {panel === 'reject' && <form className="inline-form" onSubmit={event => {
        event.preventDefault()
        mutate('reject', Object.fromEntries(new FormData(event.currentTarget)))
      }}><label>Motif du refus<textarea name="motif" maxLength={500} required /></label>
        <button disabled={action.busy}>Confirmer le refus</button>
      </form>}
      {panel === 'interview' && <InterviewForm busy={action.busy} onSave={data => mutate('interview', data)} />}
      {panel === 'reschedule' && meeting && <InterviewForm busy={action.busy} initial={meeting}
        onSave={data => mutate('interview/reschedule', { ...data, revision: meeting.revision })} />}
    </section>
    {value.entretien && <section className="card">
      <h2>Entretien</h2>
      <p>{value.entretien.statut ? interviewStates[value.entretien.statut] : 'Rendez-vous historique'}</p>
      <p>{dateTime.format(new Date(value.entretien.dateHeure))} (heure du Maroc)</p>
      {value.entretien.modalite === 'VISIO'
        ? <a href={value.entretien.lieuOuLien} target="_blank" rel="noreferrer">Ouvrir la visioconférence</a>
        : <p>Présentiel · {value.entretien.lieuOuLien}</p>}
      {history?.error && <Feedback error={history.error} />}
      {!!history?.data?.length && <details><summary>Historique du rendez-vous</summary>
        <ul>{history.data.map(entry => <li key={entry.revision}>
          {entry.action === 'REPLANIFIE' ? 'Replanifié' : entry.statut && interviewStates[entry.statut]} · {dateTime.format(new Date(entry.actionLe))}
          {' · rendez-vous du '}{dateTime.format(new Date(entry.dateHeure))} · {entry.lieuOuLien}
        </li>)}</ul>
      </details>}
    </section>}
  </div>
}

function InterviewForm({ busy, onSave, initial }: { busy: boolean; onSave: (data: object) => void; initial?: Interview }) {
  const [error, setError] = useState('')
  return <form className="inline-form" onSubmit={event => {
    event.preventDefault()
    const input = Object.fromEntries(new FormData(event.currentTarget))
    try {
      setError('')
      onSave({ ...input, dateHeure: moroccanInstant(String(input.dateHeure)) })
    } catch (failure) { setError(failure instanceof Error ? failure.message : 'Heure invalide.') }
  }}>
    <div className="fields">
      <Field name="dateHeure" label="Date et heure au Maroc" type="datetime-local"
        value={initial ? wallTime.format(new Date(initial.dateHeure)).slice(0, 16).replace(' ', 'T') : undefined} required />
      <label>Modalité<select name="modalite" defaultValue={initial?.modalite}><option value="PRESENTIEL">Présentiel</option><option value="VISIO">Visioconférence</option></select></label>
      <Field name="lieuOuLien" label="Lieu ou lien de visioconférence HTTPS" value={initial?.lieuOuLien} maxLength={255} required />
    </div>
    <Feedback error={error} /><button disabled={busy}>{initial ? 'Enregistrer le rendez-vous' : 'Planifier'}</button>
  </form>
}

function ApplicationList({ profile }: { profile: Profile }) {
  const [page, setPage] = useState(0)
  const [filter, setFilter] = useState('')
  const result = useData<Page<Application>>(`/applications?page=${page}&${filter}`)
  return <div className="sections">
    <section className="card"><form onSubmit={event => {
      event.preventDefault()
      setPage(0)
      setFilter(query(event.currentTarget))
    }}>
        <div className="filter-actions"><FilterSelect name="statut" label="Statut" options={applicationStates} />
          <button>Filtrer les candidatures</button></div>
    </form></section>
    <section className="card"><Paged result={result} page={page} setPage={setPage}>{items =>
      <TableScroll label="Liste des candidatures"><table>
        <thead><tr><th>Offre</th><th>{profile.role === 'ETUDIANT' ? 'Entreprise' : 'Étudiant'}</th><th>Statut</th><th>Entretien</th></tr></thead>
        <tbody>{items.map(item => <tr key={item.id}>
          <td><a href={`#candidatures/${item.id}`}>{item.offre}</a></td>
          <td>{profile.role === 'ETUDIANT' ? item.entreprise : item.etudiant}</td>
          <td>{statusBadge(item.expirationAtteinte ? 'EXPIREE' : item.statut,
            applicationStates[item.expirationAtteinte ? 'EXPIREE' : item.statut])}</td>
          <td>{item.entretien ? dateTime.format(new Date(item.entretien.dateHeure)) : '—'}</td>
        </tr>)}</tbody>
      </table></TableScroll>}</Paged></section>
  </div>
}

export function ApplicationsPage({ profile, resource }: { profile: Profile; resource?: string }) {
  if (!resource) return <ApplicationList profile={profile} />
  return /^\d+$/.test(resource) ? <ApplicationDetail profile={profile} id={resource} />
    : <Feedback error="Candidature indisponible." />
}
