# Modèle de sécurité et d'autorisations — StageENSA

> **Principes :** Défense en profondeur côté serveur ; moindre privilège ; aucune confiance accordée aux contrôles frontend ; aucun cinquième rôle utilisateur (`RG2`).

Le profil `prod` impose le cookie de session Secure et désactive OpenAPI. Les identifiants MySQL et SMTP restent dans la configuration externe. Les documents sont stockés dans un répertoire privé et servis après contrôle d’accès.

## 1. Authentification et gestion de session

- **Mécanisme retenu :** **Session HTTP serveur + Cookie `JSESSIONID` (`HttpOnly`, `SameSite=Lax`, `Secure` en HTTPS)** plutôt que JWT stateless.
  - *Justification (`F1.4`, `RG5`) :* Permet l'invalidation immédiate d'une session active lorsqu'un coordinateur désactive un compte (`RG5`), sans liste de révocation JWT complexe, et s'intègre nativement avec React en même origine.
- **Mots de passe (`RG1`) :** `BCryptPasswordEncoder` (Spring Security 6.5.11). Jamais stockés ni journalisés en clair.
- **CSRF & CORS :** Jeton CSRF conservé en session (`HttpSessionCsrfTokenRepository`) et transmis à React par `GET /api/v1/auth/csrf` ; React et l’API partagent la même origine dans le JAR autonome. En développement, le proxy Vite transmet les appels `/api`.

## 2. Matrice des permissions (RBAC + Contrôle au niveau ressource)

| Ressource / Opération | `ETUDIANT` | `ENTREPRISE` | `ENSEIGNANT` | `COORDINATEUR` | `SYSTEME` |
|---|---|---|---|---|---|
| Inscription publique | `F1.1` (étudiant) | `F1.2` (en attente) | Refusé (`403`) | Refusé (`403`) | — |
| Créer enseignant / Valider entreprise / Activer-Désactiver | Refusé (`403`) | Refusé (`403`) | Refusé (`403`) | Autorisé (`F1.3`, `F1.6`, `F1.7`) | — |
| Offres : créer / modifier / soumettre / clôturer | Refusé (`403`) | Propres offres si `VALIDEE` (`RG3`) | Refusé (`403`) | Valider/refuser filière (`Q5`) | Clôture auto (`RG13`) |
| Catalogue offres | Publiées non expirées (`RG11`) | Propres offres | — | Filière | — |
| Candidatures : postuler / retirer / confirmer | Propres (`F3.1`, `F3.5`, `F3.6`) | Refusé (`403`) | Refusé (`403`) | Refusé (`403`) | Expiration (`RG22`) |
| Candidatures : examiner / entretien / accepter / refuser | Refusé (`403`) | Offres propres uniquement (`RG6`) | Refusé (`403`) | Lecture filière | Annulation auto (`RG22`) |
| Conventions : compléter / soumettre | Lecture propre | Propres (`BROUILLON`/`REFUSEE`) | Encadrées (lecture) | Valider/refuser/signer filière | Alerte J-7 (`RG28`) |
| Encadrement : affecter / commenter / évaluer | Rapports propres (`F5.2`) | Commenter + évaluer propres stages | Commenter stages encadrés | Affecter filière (`F5.1`) | Rappel 15j (`RG33`) |
| Soutenances : rapport final / jury / planning / notes / PV | Rapport final propre + lecture soutenance | — | Lecture dossier jury + saisir sa note (`Q8`) | Constituer jury, planifier, valider PV | — |
| Paramètres, audit, exports, archivage | Refusé (`403`) | Refusé (`403`) | Refusé (`403`) | Paramètres, audit et exports autorisés selon le périmètre. Clôture globale réservée au coordinateur désigné. | — |

## 3. Protection des données, fichiers et archives

- **Anti-IDOR (`RG6`) :** Chaque méthode de service vérifie explicitement `compteId`, `entrepriseId`, `filiereId`, `encadrantId` ou appartenance au `membre_jury` avant toute lecture ou mutation.
- **Désactivation (`RG5`) :** Chaque requête API avec session vérifie l’état actif et compare la révision du compte en MySQL à celle du principal authentifié. L’activation et la désactivation prennent le verrou du compte et changent sa révision. Une session invalidée reste inutilisable après réactivation. Voir la [recette inter-instance](../reports/PHASE_06_01_REPORT.md).
- **Téléversement sécurisé PDF (`NFR-02`, `RG38`) :**
  1. Contrôle taille (`<= 20 Mo` pour rapport final, paramétrable `RG46` pour CV/conventions).
  2. Vérification de la signature magique `%PDF-` et du `Content-Type` `application/pdf` (pas de confiance à l'extension seule).
  3. Nommage aléatoire (`UUID.pdf`), stockage hors répertoire web public (`STAGEENSA_UPLOAD_DIR`), interdiction stricte de traversée de chemin (`Path.normalize()` vérifié).
  4. Téléchargement via endpoint autorisé (`GET`) avec en-tête `Content-Disposition: attachment` et `X-Content-Type-Options: nosniff`.
- **Archivage lecture seule (`RG48`) :** Intercepteur/garde dans la couche service rejetant (`409 Conflict`) toute écriture rattachée à une `AnneeUniversitaire` où `cloturee == true`.

## 4. Tests négatifs obligatoires par catégorie

- Accès anonyme → `401` sur toutes les routes `/api/v1/**` hors `/auth/login` et `/auth/register/*`.
- Élévation de privilèges verticale (ex: étudiant appelant `/accounts/teachers` ou `/parameters`) → `403`.
- Accès horizontal IDOR (ex: étudiant B lisant candidature/convention de A ; entreprise B modifiant offre de A) → `403`.
- Requête sans jeton CSRF valide sur `POST`/`PUT`/`DELETE` → `403`.
- Upload fichier `.exe`/`.html` renommé `.pdf` ou `.. /` dans le nom → `400`.
- Mutation sur année clôturée (`RG48`) ou compte désactivé (`RG5`) → `409`/`401`.
## Autorisations supplémentaires en Phase 8.2

L’outil administratif s’exécute localement avec une cible MySQL explicite et vérifiée. Il utilise les permissions de l’opérateur MySQL et ne crée aucun rôle applicatif supplémentaire. Les mutations d’affectation et de révocation sont historisées.

Le filtre de session vérifie l’activation et la révision du compte, ainsi que la validation métier pour les opérations réservées aux étudiants validés. Les décisions étudiants et recrutement sont restreintes à la filière du coordinateur. Les approbations de convention déduisent l’identité et le rôle de la session, contrôlent la filière ou la propriété du dossier et exigent un consentement explicite pour la version en vigueur. Une approbation est une preuve interne de consentement. Le document archivé et la convention signée sont en lecture seule.
