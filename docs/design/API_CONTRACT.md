# Contrats d'API REST (`/api/v1`) — StageENSA

> Le JAR autonome sert `/api/v1` à la même origine que React. La description des routes implémentées est exposée sur `/v3/api-docs` et `/swagger-ui.html` avec le profil `dev`. Les tableaux ci-dessous décrivent la conception des opérations métier.
> **Principes :** Préfixe `/api/v1` ; JSON UTF-8 ; opérations métier explicites (`POST .../submit`, `approve`, `reject`, `confirm`) ; aucune requête `GET` ne modifie l'état.

## 1. Codes HTTP et format d'erreur standard

- **Codes :** `200 OK`, `201 Created`, `204 No Content`, `400 Bad Request` (validation champs/règles), `401 Unauthorized` (non authentifié), `403 Forbidden` (rôle/propriété/filière interdit), `404 Not Found` (ressource absente ou non visible), `409 Conflict` (transition impossible, doublon, capacité/plafond, année archivée), `413 Payload Too Large` (PDF > limite).
- **Erreur JSON stable (sans stack trace ni secret) :**
```json
{
  "timestamp": "2026-12-12T16:35:00Z",
  "status": 409,
  "code": "CANDIDATURE_PLAFOND_ATTEINT",
  "message": "Nombre maximal de 5 candidatures actives atteint.",
  "path": "/api/v1/applications",
  "fieldErrors": []
}
```

---

## 2. Endpoints par module

### Module 1 — Authentification, comptes et profils
| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `POST` | `/api/v1/auth/register/student` | Inscription étudiant (`F1.1`, `RG1`, `RG4`) | Public | Req: `{email, password, nom, prenom, numeroEtudiant, filiereId, anneeUniversitaireId, anneeEtude}` → `201` `{id, email, role}` ; `409` doublon email/numéro |
| `POST` | `/api/v1/auth/register/company` | Inscription entreprise (`F1.2`, `RG1`, `RG3`) | Public | Req: `{email, password, nom, prenom, raisonSociale, secteur, ville, responsableNom}` → `201` (`statutValidation=EN_ATTENTE`) |
| `POST` | `/api/v1/auth/login` | Connexion session (`F1.4`, `RG5`) | Public | Req: `{email, password}` → `200` `{id, email, role, actif}` ; `401` invalide ; `403` compte désactivé |
| `POST` | `/api/v1/auth/logout` | Déconnexion | Authentifié | `204 No Content` (invalide session + cookie) |
| `GET` | `/api/v1/auth/me` | Profil courant | Authentifié | `200` `{compte, profilSpecifique}` |
| `GET` | `/api/v1/accounts` | Liste comptes (`F1.6`, `F1.7`) | `COORDINATEUR` (sa filière / entreprises) | Pagination `page, size`, filtres `role, statutValidation, actif` |
| `POST` | `/api/v1/accounts/teachers` | Créer enseignant (`F1.3`) | `COORDINATEUR` | Req: `{email, password, nom, prenom, specialite, departement}` → `201` |
| `POST` | `/api/v1/accounts/{id}/approve` | Valider entreprise (`F1.6`, `RG3`) | `COORDINATEUR` | `200` + trace `RG45` + notif `RG44` |
| `POST` | `/api/v1/accounts/{id}/reject` | Refuser entreprise (`F1.6`) | `COORDINATEUR` | Req: `{motif}` (`NotBlank`) → `200` |
| `POST` | `/api/v1/accounts/{id}/activate` | Activer compte (`F1.7`) | `COORDINATEUR` | `200` |
| `POST` | `/api/v1/accounts/{id}/deactivate` | Désactiver compte (`F1.7`, `RG5`) | `COORDINATEUR` | `200` (invalide sessions actives) |
| `PUT` | `/api/v1/profile/me` | Modifier profil propre (`F1.5`) | Authentifié (propre profil) | `200` ; pour étudiant : compétences, liens pro |
| `POST` | `/api/v1/profile/me/cv` | Déposer CV PDF (`F1.5`, `NFR-02`) | `ETUDIANT` | `multipart/form-data` (`file` PDF) → `200` ; `400` si non-PDF |
| `GET` | `/api/v1/profile/students/{id}/cv` | Télécharger CV PDF | `ETUDIANT` (propre), `ENTREPRISE` (si candidature), `COORDINATEUR` | `application/pdf` |

### Module 2 — Offres de stage

Le brouillon requiert `anneeUniversitaireId`, `titre`, `description`, `typeOffre`, `dureeMois`,
`dateDebut`, `dateFin`, `dateLimite`, `lieu`, `ville`, `nbPlaces`, `filiereIds` et accepte `competenceIds`.
Les dates utilisent le format ISO. La fin correspond au début augmenté de la durée en mois calendaires. Les compteurs
de réservations et confirmations sont réservés à l’entreprise propriétaire.

| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `GET` | `/api/v1/offers` | Catalogue publié (`F2.4`, `RG11`) | `ETUDIANT` (publiées non expirées) ; `ENTREPRISE` (ses offres) ; `COORDINATEUR` (filière) | Filtres: `q, typeOffre, ville, entrepriseId, competenceId, statut` ; `page, size` |
| `GET` | `/api/v1/offers/{id}` | Détail d'une offre | Selon visibilité `RG6`/`RG11` | `200` ou `403`/`404` |
| `GET` | `/api/v1/offers/companies` | Entreprises du catalogue publié | Étudiant, entreprise, coordinateur | Liste `{id, libelle}` |
| `POST` | `/api/v1/offers` | Créer offre brouillon (`F2.1`, `RG3`, `RG7`–`RG10`) | `ENTREPRISE` validée | `201` `{id, statut: "BROUILLON"}` ; `403` si entreprise non validée |
| `PUT` | `/api/v1/offers/{id}` | Modifier offre (`F2.2`, `RG12`) | `ENTREPRISE` propriétaire | `200` ; si `PUBLIEE`, seuls `descriptionComplementaire` et `dateLimite` modifiables (`409` sinon) |
| `POST` | `/api/v1/offers/{id}/submit` | Soumettre pour validation (`RG9`) | `ENTREPRISE` propriétaire | `BROUILLON -> EN_ATTENTE` → `200` |
| `POST` | `/api/v1/offers/{id}/correct` | Retour brouillon après refus (`RG9`) | `ENTREPRISE` propriétaire | `REFUSEE -> BROUILLON` → `200` |
| `POST` | `/api/v1/offers/{id}/approve` | Valider et publier (`F2.3`, `RG9`) | `COORDINATEUR` (filière concernée, `Q5`) | `EN_ATTENTE -> PUBLIEE` → `200` |
| `POST` | `/api/v1/offers/{id}/reject` | Refuser avec motif (`F2.3`, `RG9`) | `COORDINATEUR` | Req: `{motif}` (`NotBlank`) → `200` |
| `POST` | `/api/v1/offers/{id}/close` | Clôturer offre (`RG14`) | `ENTREPRISE` propriétaire | `PUBLIEE -> CLOTUREE` → `200` |
| `DELETE` | `/api/v1/offers/{id}` | Supprimer offre sans candidature (`RG14`) | `ENTREPRISE` propriétaire | `204` si 0 candidature ; `409` si ≥ 1 candidature |

### Module 3 — Candidatures et entretiens
| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `POST` | `/api/v1/applications` | Postuler (`F3.1`, `RG15`–`RG17`) | `ETUDIANT` | `multipart/form-data` avec `offreId`, `cv` PDF, `lettreMotivation` PDF et `message` facultatif. `201` ; `409` doublon/plafond |
| `GET` | `/api/v1/applications` | Lister candidatures (`F3.2`) | `ETUDIANT` (propres), `ENTREPRISE` (ses offres), `COORDINATEUR` (sa filière) | Filtres `statut, offreId`, pagination |
| `GET` | `/api/v1/applications/{id}` | Consulter candidature et entretien | Étudiant, entreprise propriétaire, coordinateur de la filière d’inscription | Statut, décision, dates, entretien, convention éventuelle |
| `GET` | `/api/v1/applications/{id}/documents/{cv,lettre}` | Télécharger une pièce originale | Même périmètre que le détail | PDF, pièce jointe privée |
| `POST` | `/api/v1/applications/{id}/review` | Passer en examen (`F3.3`, `RG18`) | `ENTREPRISE` propriétaire de l'offre | `SOUMISE -> EN_EXAMEN` → `200` |
| `POST` | `/api/v1/applications/{id}/interview` | Planifier entretien (`F3.4`, `RG21`) | `ENTREPRISE` propriétaire de l'offre | Req: `{dateHeure, modalite, lieuOuLien}` (`Future`) → `200` |
| `POST` | `/api/v1/applications/{id}/accept` | Accepter candidature (`F3.3`, `RG20`) | `ENTREPRISE` propriétaire de l'offre | `ENTRETIEN -> ACCEPTEE` → `200` ; `409` si places épuisées |
| `POST` | `/api/v1/applications/{id}/reject` | Refuser avec motif (`F3.3`, `RG19`) | `ENTREPRISE` propriétaire de l'offre | Req: `{motif}` (`NotBlank`) → `200` |
| `POST` | `/api/v1/applications/{id}/withdraw` | Retirer candidature (`F3.5`, `RG18`) | `ETUDIANT` propriétaire | `200` avant `ACCEPTEE` ; `409` sinon |
| `POST` | `/api/v1/applications/{id}/confirm` | Confirmer offre (`F3.6`, `RG22`–`RG24`) | `ETUDIANT` propriétaire | `200` avec `conventionId` unique. Rejeu idempotent. Les autres acceptations du même type et de la même année sont annulées ou expirées. |

### Module 4 — Conventions et avenants
| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `GET` | `/api/v1/conventions` | Lister conventions | Étudiant et entreprise propriétaires, enseignant affecté, coordinateur de la filière | Pagination, filtre `statut` |
| `GET` | `/api/v1/conventions/{id}` | Détail convention | Acteur autorisé `RG6` | `200` |
| `PUT` | `/api/v1/conventions/{id}` | Compléter convention (`F4.2`, `RG25`) | Entreprise propriétaire, en `BROUILLON` | `{tuteurId, dossier: {sujet, missions, dateDebut, dateFin, gratificationPrevue, montantMensuel}}` → `200` |
| `POST` | `/api/v1/conventions/{id}/submit` | Soumettre à validation | `ENTREPRISE` propriétaire | `BROUILLON -> A_VALIDER` → `200` |
| `POST` | `/api/v1/conventions/{id}/approve` | Valider convention (`F4.3`, `RG27`, `RG30`) | `COORDINATEUR` (filière) | `A_VALIDER -> VALIDEE` + numéro `CONV-ANNEE-NNNN` → `200` |
| `POST` | `/api/v1/conventions/{id}/reject` | Refuser convention (`F4.3`, `RG26`) | `COORDINATEUR` (filière) | Req: `{motif}` (`NotBlank`) → `200` |
| `GET` | `/api/v1/conventions/{id}/pdf` | Télécharger PDF généré (`F4.4`, `RG30`) | Acteur autorisé (`VALIDEE`/`SIGNEE`) | `application/pdf` |
| `POST` | `/api/v1/conventions/{id}/signed-document` | Déposer PDF signé (`F4.5`, `Q7`) | Étudiant ou entreprise propriétaire, convention validée | `multipart/form-data`, champ `file` → `200` |
| `POST` | `/api/v1/conventions/{id}/sign` | Valider signature (`RG26`, `RG27`, `RG31`) | `COORDINATEUR` | `VALIDEE -> SIGNEE` → `200` |
| `POST` | `/api/v1/conventions/{id}/correct` | Repasser un refus en brouillon | Entreprise propriétaire | `200` |
| `POST` | `/api/v1/conventions/{id}/cancel` | Annuler avant signature | Coordinateur de la filière | `{motif}` → `200` |
| `GET` | `/api/v1/conventions/{id}/signed-document` | Télécharger le dernier dépôt signé privé | Acteur autorisé | PDF |
| `GET` / `POST` | `/api/v1/tutors` | Consulter ou créer un tuteur | Entreprise propriétaire | Création `{nom, prenom, email, fonction}` → `201` |
| `GET` / `POST` | `/api/v1/conventions/{id}/amendments` | Consulter les avenants ou créer un brouillon (`RG29`) | Lecture selon le dossier, création par l’entreprise propriétaire | Création `{objet, motif, modifications}` → `201` |
| `POST` | `/api/v1/conventions/{id}/amendments/{amendment}/{submit,approve,reject}` | Soumettre, approuver ou refuser | Soumission par l’entreprise, décision par le coordinateur de la filière | `{motif}` au refus → `200` |

### Module 5 — Encadrement et suivi
| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `GET` | `/api/v1/internships/{conventionId}/supervisors` | Consulter les enseignants actifs et leur charge | Coordinateur de la filière | `200` |
| `GET` | `/api/v1/internships/{conventionId}` | Suivi, échéance, retards, évaluation et résultat | Acteur autorisé, convention signée | `200` |
| `POST` | `/api/v1/internships/{conventionId}/supervisor` | Affecter encadrant (`F5.1`, `RG31`, `RG32`) | `COORDINATEUR` | Req: `{enseignantId}` → `200` ; `409` si charge >= 8 |
| `GET` | `/api/v1/internships/{conventionId}/reports` | Lister rapports d'avancement | `ETUDIANT`, `ENTREPRISE`, `ENSEIGNANT` (encadrant), `COORDINATEUR` | `200` |
| `POST` | `/api/v1/internships/{conventionId}/reports` | Déposer rapport (`F5.2`, `RG34`) | `ETUDIANT` propriétaire | `multipart/form-data` PDF + `{titre, resume}` → `201` ; `409` hors fenêtre |
| `POST` | `/api/v1/reports/{reportId}/comments` | Ajouter commentaire (`F5.3`, `RG35`) | `ENSEIGNANT` encadrant, `ENTREPRISE` (tuteur) | Req: `{contenu}` → `201` (pas de `DELETE`) |
| `GET` | `/api/v1/reports/{reportId}/pdf` | Télécharger un rapport | Acteur autorisé | PDF privé |
| `GET` | `/api/v1/internships/{conventionId}/evaluation/criteria` | Grille active | Entreprise propriétaire | `200` |
| `POST` | `/api/v1/internships/{conventionId}/evaluation` | Évaluation tuteur (`F5.4`, `RG36`) | Entreprise propriétaire | Req: `{appreciation, notes}` avec objet indexé par identifiant du critère → `201` |
| `GET` / `POST` / `PUT` | `/api/v1/evaluation-criteria` et `/api/v1/evaluation-criteria/{id}` | Consulter, créer ou modifier la grille | Coordinateur | Création et édition `{libelle, actif}` |

### Module 6 — Soutenances et notes
| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `POST` | `/api/v1/internships/{conventionId}/final-report` | Déposer rapport final PDF (`F6.1`, `RG38`) | `ETUDIANT` propriétaire (PFE) | `multipart/form-data` PDF `<= 20 Mo` → `201` |
| `GET` | `/api/v1/internships/{conventionId}/final-report[/pdf]` | Métadonnées ou téléchargement du rapport | Étudiant, coordinateur de la filière, enseignant affecté avant planification puis jurés | PDF privé |
| `POST` | `/api/v1/defenses` | Constituer jury et planifier (`F6.2`, `F6.3`, `RG37`–`RG40`) | `COORDINATEUR` | Req: `{conventionId, salleId, dateHeureDebut, juryIds: [3]}` → `201` ; `409` conflit salle/jury |
| `GET` | `/api/v1/defenses[/{id}]` | Consulter soutenances | `ETUDIANT` (propre), `ENSEIGNANT` (jurys), `COORDINATEUR` (filière) | Liste paginée `page, size` |
| `POST` | `/api/v1/defenses/{id}/grades` | Saisir note membre jury (`F6.5`, `RG41`) | `ENSEIGNANT` membre du jury | Req: `{note}` `[0..20]` → `200` ; `409` si PV validé (`RG43`) |
| `POST` | `/api/v1/defenses/{id}/validate-pv` | Valider PV et verrouiller notes (`RG42`, `RG43`) | `COORDINATEUR` | Calcule note finale + mention + verrouille PV → `200` |
| `GET` | `/api/v1/defenses/{id}/pv/{version}` | Télécharger le PV dans la version demandée | Participant ou coordinateur de la filière | PDF privé |
| `POST` | `/api/v1/defenses/{id}/grade-correction-requests` | Demander une correction (`RG43`) | Juré pour sa note ou coordinateur de la filière | `{motif, nouvelleNoteProposee, enseignantId}` → `200`, identifiant requis pour le coordinateur |
| `POST` | `/api/v1/defenses/{id}/grade-correction-requests/{request}/{approve,reject}` | Décider d’une correction | Coordinateur de la filière | `{motif}` au refus. L’approbation produit une nouvelle version du PV |
| `GET` / `POST` / `PUT` | `/api/v1/rooms` et `/api/v1/rooms/{id}` | Administrer les salles | Coordinateur | `{code, batiment, capacite, disponible}` |

### Module 7 — Notifications, tableaux de bord, exports, paramètres et archives
| Méthode | URI | Objectif | Rôles & Propriété | Requêtes / Réponses / Erreurs |
|---|---|---|---|---|
| `GET` | `/api/v1/notifications` | Mes notifications (`F7.1`) | Authentifié | Pagination, filtre `lu` |
| `POST` | `/api/v1/notifications/{id}/read` | Marquer comme lue | Destinataire | `200` |
| `GET` | `/api/v1/dashboard/student` | Dashboard étudiant (`F7.2`) | `ETUDIANT` | Candidatures, convention, prochaines échéances |
| `GET` | `/api/v1/dashboard/company` | Activité de recrutement | Entreprise propriétaire | Offres publiées actives, candidatures reçues, entretiens futurs et étudiants avec convention signée sur une année ouverte |
| `GET` | `/api/v1/dashboard/teacher` | Activité pédagogique | Enseignant affecté ou juré | Encadrés, rapports autorisés, soutenances à venir et notes à saisir |
| `GET` | `/api/v1/dashboard/coordinator?anneeId={id}` | Dashboard coordinateur (`F7.3`, `RG47`) | Coordinateur de la filière | Offres, placement, secteur, ville, conventions en attente, charge |
| `GET` | `/api/v1/exports/{type}?anneeId={id}` | Export CSV (`F7.4`) | Coordinateur de la filière | `students-without-internship`, `conventions` ou `defenses` |
| `GET` | `/api/v1/audit` | Journal des validations (`F7.5`, `RG45`) | `COORDINATEUR` | Pagination, filtres `entiteType, decision` |
| `GET` / `PUT` | `/api/v1/parameters` et `/api/v1/parameters/{cle}` | Paramètres numériques (`RG46`) | Coordinateur | `{valeurNumerique}`, les poids du jury et du tuteur restent complémentaires |
| `POST` | `/api/v1/academic-years/{id}/close` | Clôturer l’année commune (`RG48`) | Coordinateur désigné par configuration | `{motif}`, passage à la lecture seule |
## Contrats des extensions 8.2

- Les dossiers étudiants sont accessibles à leur titulaire dans son profil et au coordinateur de la filière dans la gestion des comptes. L’état de validation est distinct de l’activation et une décision concurrente échoue en HTTP 409.
- À l’inscription entreprise, `filiereIds` contient les filières demandées. `GET /api/v1/profile/me/recruitment` retourne les autorisations et `POST /api/v1/profile/me/recruitment` prend `{filiereId}`. Les décisions de publication s’appliquent à la filière du coordinateur authentifié.
- `POST /api/v1/applications/{id}/interview/reschedule` prend la révision actuelle et les nouvelles modalités. Les actions `cancel`, `complete` et `absent` prennent la révision. `GET /api/v1/applications/{id}/interview/history` retourne les révisions du rendez-vous.
- `GET /api/v1/conventions/{id}/approvals` retourne les versions et leurs preuves. `POST` sur cette route prend la version, son empreinte SHA-256 et le consentement explicite. Le coordinateur peut publier une nouvelle version via `POST /api/v1/conventions/{id}/approval-versions`. Les variantes `pdf` et `final-pdf` sur `/approval-versions/{version}` sont réservées aux lecteurs de la convention.
- `GET /api/v1/dashboard/coordinator?anneeId={id}` accepte `typeStage` parmi `STAGE_INITIATION`, `STAGE_ETE` et `PFE`. Le filtre d’année des exports CSV reste inchangé.
