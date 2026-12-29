export type Role = 'ETUDIANT' | 'ENTREPRISE' | 'ENSEIGNANT' | 'COORDINATEUR'
export type Status = 'EN_ATTENTE' | 'VALIDEE' | 'REFUSEE'
export type StudentStatus = 'EN_ATTENTE' | 'VALIDE' | 'REFUSE'
export type Choice = { id: number; libelle: string }
export type RecruitmentTrack = {
  filiereId: number; code: string; libelle: string; statut: Status; origine: 'HERITEE' | 'DEMANDEE'; motif: string | null
}
export type AcademicYear = Choice & { active: boolean; cloturee: boolean }
export type Page<T> = { content: T[]; page: { totalPages: number; number: number; totalElements: number } }
export type Profile = {
  id: number; email: string; role: Role; nom: string; prenom: string; telephone: string | null
  etudiant: {
    etudiantId: number; numeroEtudiant: string; filiereLibelle: string; anneeEtude: number
    anneeUniversitaire: string; liensPro: string | null; hasCv: boolean
    cvOriginalName: string | null; competences: Choice[]; statutDossier: StudentStatus; motifDossier: string | null
  } | null
  entreprise: {
    raisonSociale: string; secteur: string; ville: string; responsableNom: string
    statutValidation: Status; motifRefus: string | null
  } | null
  enseignant: { specialite: string | null; departement: string | null } | null
  coordinateur: { filiereLibelle: string } | null
}
export type Notice = { id: number; typeEvenement: string; titre: string; message: string; lu: boolean; createdAt: string }

export function noticeContent(notice: Notice) {
  const route = notice.typeEvenement === 'SOUTENANCE_PLANIFIEE'
    ? /\nDossier : (?:https?:\/\/[^\s#]+\/)?(#soutenances\/[1-9]\d*)$/.exec(notice.message)
    : null
  return route ? { text: notice.message.slice(0, route.index), href: route[1] } : { text: notice.message, href: null }
}
export type Account = {
  compteId: number; email: string; nom?: string; prenom?: string; actif: boolean
  entrepriseId?: number; raisonSociale?: string; statutValidation?: Status; motifRefus?: string
  etudiantId?: number; hasCv?: boolean; numeroEtudiant?: string; departement?: string
  statutDossier?: StudentStatus; motifDossier?: string | null
}
export type Audit = { id: number; entiteType: string; entiteId: number; decision: string; motif: string; createdAt: string; auteurCompteId: number }

export const apiUrl = (path: string) => `./api/v1${path}`
export class ApiError extends Error {
  readonly status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export async function api<T>(path: string, method = 'GET', data?: object): Promise<T> {
  const headers = new Headers({ Accept: 'application/json' })
  if (method !== 'GET') {
    const csrf = await api<{ headerName: string; token: string }>('/auth/csrf')
    headers.set(csrf.headerName, csrf.token)
  }
  let body: BodyInit | undefined
  if (data instanceof FormData) body = data
  else if (data) {
    headers.set('Content-Type', 'application/json')
    body = JSON.stringify(data)
  }
  const response = await fetch(apiUrl(path), { method, headers, body, credentials: 'same-origin' })
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    const details = error?.fieldErrors?.map((item: { message: string }) => item.message).join(' ')
    if (response.status === 401 && path !== '/auth/login' && path !== '/auth/me') {
      globalThis.dispatchEvent?.(new Event('stageensa-session-ended'))
    }
    throw new ApiError(response.status, details || error?.message || `Requête impossible (HTTP ${response.status}).`)
  }
  return response.status === 204 ? undefined as T : response.json() as Promise<T>
}
