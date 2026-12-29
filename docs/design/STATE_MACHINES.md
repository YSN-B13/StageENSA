# Machines à états — StageENSA (Phase 1 — Provisoire)

> **Statut :** Provisoire (à réconcilier avec les 3 diagrammes d'états-transitions `D5` d'Aya).  
> Les tableaux ci-dessous servent de spécification directe pour les futurs tests paramétrés JUnit 5 (`@ParameterizedTest`).

---

## 1. Cycle de vie d'une Offre (`RG9`–`RG14`)

États : `BROUILLON`, `EN_ATTENTE`, `PUBLIEE`, `REFUSEE`, `CLOTUREE`.

| État initial | État final | Acteur | Événement | Conditions | Effets & Notifications | Historisation |
|---|---|---|---|---|---|---|
| *(aucun)* | `BROUILLON` | `ENTREPRISE` | `creerOffre` | Entreprise validée (`RG3`) ; durée conforme (`RG8`) ; `dateLimite > today` et `< dateDebut` (`RG10`) ; ≥ 1 filière (`RG7`) | Offre créée non visible des étudiants | Non |
| `BROUILLON` | `EN_ATTENTE` | `ENTREPRISE` | `soumettreOffre` | Idem création + champs obligatoires complets | Soumise à validation coordinateur | Non |
| `EN_ATTENTE` | `PUBLIEE` | `COORDINATEUR` | `validerOffre` | Coordinateur autorisé sur au moins une filière cible (`Q5`) | Visible catalogue (`RG11`) ; notif interne + mail entreprise (`RG44`) | `historique_validation` (`RG45`) |
| `EN_ATTENTE` | `REFUSEE` | `COORDINATEUR` | `refuserOffre` | `motifRefus` non vide (`RG9`) | Notif interne + mail entreprise avec motif | `historique_validation` (`RG45`) |
| `REFUSEE` | `BROUILLON` | `ENTREPRISE` | `corrigerOffre` | Entreprise propriétaire | Permet modification avant re-soumission | Non |
| `PUBLIEE` | `CLOTUREE` | `ENTREPRISE` / `SYSTEME` | `cloturerOffre` / job `RG13` | `ENTREPRISE` propriétaire OU (`dateLimite < today` OU `confirmations >= nbPlaces`) | Retirée du catalogue ; notif entreprise | Optionnelle (trace si manuelle) |

**Transitions interdites :** Toute autre paire (ex: `BROUILLON -> PUBLIEE`, `PUBLIEE -> BROUILLON`, `CLOTUREE -> *`) lève une exception métier → `409 Conflict`.

---

## 2. Cycle de vie d'une Candidature (`RG15`–`RG24`, `Q3`, `Q4`)

États normatifs (`RG18`, `RG22`) + états techniques proposés (`Q3`) : `SOUMISE`, `EN_EXAMEN`, `ENTRETIEN`, `ACCEPTEE`, `CONFIRMEE` *(Q3)*, `REFUSEE`, `RETIREE`, `ANNULEE`, `EXPIREE` *(Q3)*.

| État initial | État final | Acteur | Événement | Conditions | Effets & Notifications | Historisation |
|---|---|---|---|---|---|---|
| *(aucun)* | `SOUMISE` | `ETUDIANT` | `postuler` | Offre `PUBLIEE` et non expirée (`RG11`) ; pas de doublon (`RG15`) ; filière/dernière année OK (`RG16`) ; `< 5` actives (`RG17`) | Candidature créée ; notif entreprise | Non |
| `SOUMISE` | `EN_EXAMEN` | `ENTREPRISE` | `mettreEnExamen` | Entreprise propriétaire de l'offre | Notif étudiant | Non |
| `EN_EXAMEN` | `ENTRETIEN` | `ENTREPRISE` | `planifierEntretien` | `dateEntretien > now` + lieu ou lien visio (`RG21`) | Crée `Entretien` ; notif interne + mail immédiat étudiant (`RG21`) | Non |
| `ENTRETIEN` | `ACCEPTEE` | `ENTREPRISE` | `accepter` | Places occupées (`ACCEPTEE + CONFIRMEE`, `Q4`) `< nbPlaces` (`RG20`) | Fixe l’échéance propre à cette acceptation (`Q3`) ; notif interne + mail étudiant | `historique_validation` |
| `ENTRETIEN` | `REFUSEE` | `ENTREPRISE` | `refuser` | `motifRefus` obligatoire (`RG19`) | Motif visible étudiant ; notif interne + mail | `historique_validation` |
| `SOUMISE` / `EN_EXAMEN` / `ENTRETIEN` | `RETIREE` | `ETUDIANT` | `retirer` | Étudiant propriétaire ; interdit dès `ACCEPTEE` (`RG18`) | Ne libère pas `RG15` (re-candidature toujours interdite) | Non |
| `ACCEPTEE` | `CONFIRMEE` *(Q3)* | `ETUDIANT` | `confirmer` | Délai 7j non expiré (`RG22`) ; aucun autre stage confirmé même `(type, année)` (`RG23`) | **Atomique (`RG24`) :** crée `Convention` (`BROUILLON`), passe autres acceptations à `ANNULEE` (`Q3`), libère places, clôture offre si pleine (`RG13`) | `historique_validation` |
| `ACCEPTEE` | `ANNULEE` | `SYSTEME` | `annulerParConfirmation` | Déclenchée lors de la confirmation d'une autre offre (`RG22`, `F3.6`) | Libère la place sur l'offre (`RG22`) ; notif entreprise + étudiant | Non |
| `ACCEPTEE` | `EXPIREE` *(Q3)* | `SYSTEME` | `expirer` (job) | `now >= confirmationDeadline` (`RG22`) | Libère la place sur l'offre ; notif étudiant + entreprise | Non |

**Arbitrage Phase 3.** L’échéance démarre à chaque acceptation. Elle correspond au nombre de jours configuré à la même heure au Maroc et exclut l’instant d’échéance. La confirmation annule les autres acceptations valides du même type et de la même année. Les états `CONFIRMEE` et `EXPIREE` sont explicites.

---

## 3. Cycle de vie d'une Convention (`RG24`–`RG30`, `Q6`, `Q7`)

États : `BROUILLON`, `A_VALIDER`, `VALIDEE`, `SIGNEE`, `REFUSEE`, `ANNULEE`.

| État initial | État final | Acteur | Événement | Conditions | Effets & Notifications | Historisation |
|---|---|---|---|---|---|---|
| *(création atomique)* | `BROUILLON` | `SYSTEME` | `creerDepuisConfirmation` | Candidature confirmée (`RG24`) | Convention 1:1 créée | Non |
| `BROUILLON` | `A_VALIDER` | `ENTREPRISE` | `soumettreConvention` | Tuteur, période, sujet, missions complets ; gratification `> 0` si prévue (`RG25`) | Notif coordinateur | Non |
| `A_VALIDER` | `VALIDEE` | `COORDINATEUR` | `validerConvention` | `today < dateDebutStage` (`RG27`) ; filière autorisée (`RG6`) | Attribue `CONV-ANNEE-NNNN` (`RG30`) ; génère PDF ; notif étudiant + entreprise | `historique_validation` |
| `A_VALIDER` | `REFUSEE` | `COORDINATEUR` | `refuserConvention` | `motifRefus` obligatoire (`RG26`, `RG45`) | Notif entreprise + étudiant | `historique_validation` |
| `REFUSEE` | `BROUILLON` *(Q6)* | `ENTREPRISE` | `corrigerConvention` | Entreprise propriétaire | Retour édition avant re-soumission | Non |
| `VALIDEE` | `SIGNEE` | `COORDINATEUR` *(Q7)* | `enregistrerSignature` | PDF signé déposé ; `today < dateDebutStage` (`RG27`) ; encadrant affecté (`RG31`, `Q7`) | Convention immuable (`RG29`) ; stage actif ; notif étudiant + entreprise + encadrant | `historique_validation` |
| `BROUILLON` / `A_VALIDER` / `VALIDEE` / `REFUSEE` | `ANNULEE` *(Q6)* | `COORDINATEUR` | `annulerConvention` | Avant `SIGNEE` uniquement | Clôture exceptionnelle avec motif | `historique_validation` |

L’annulation laisse la candidature confirmée, conserve sa place et maintient l’état de l’offre.

Une convention signée conserve son dossier et ses PDF d’origine. Un avenant suit `BROUILLON → A_VALIDER → APPROUVEE` ou `REFUSEE`. Dès approbation par le coordinateur de la filière, le sujet, les missions, les dates et la gratification de l’avenant deviennent les valeurs de suivi du stage. Le PDF signé reste accessible dans sa version d’origine.

## 4. Soutenance et versions du procès-verbal

Le rapport final du PFE signé précède la planification. À la fin du créneau, chaque juré peut enregistrer sa note. La première validation du PV exige toutes les notes et l’évaluation du tuteur. Le PV verrouille la saisie directe.

Une correction motivée suit `A_TRAITER → APPROUVEE` ou `REFUSEE`. L’approbation enregistre une nouvelle version du PV. Chaque version précédente reste consultable dans son périmètre autorisé. L’archivage rend le dossier accessible en lecture seule.
## Précisions des cycles en Phase 8.2

- Étudiant. Une inscription commence en `EN_ATTENTE`. La filière décide `VALIDE` ou `REFUSE`. Après correction, le titulaire d’un dossier refusé peut le soumettre à nouveau.
- Recrutement. Une demande entreprise ou une décision de publication évolue dans sa filière de `EN_ATTENTE` à `VALIDEE` ou `REFUSEE`. La première publication approuvée rend l’offre visible dans la filière correspondante. Les places restent communes.
- Entretien. `PLANIFIE` peut être annulé ou replanifié. `ANNULE` peut revenir à `PLANIFIE` sur replanification. `REALISE` et `ABSENT` sont constatés après l’heure prévue et sont définitifs pour ce rendez-vous. La candidature peut être acceptée en cas de réalisation, ou refusée avec motif après réalisation ou absence.
- Convention. Quand elle est `VALIDEE`, chaque version peut recevoir les approbations des trois parties. La dernière approbation déclenche le passage à `SIGNEE` lorsque les contrôles RG27 et RG31 réussissent. Le dépôt et la validation manuels restent disponibles.
