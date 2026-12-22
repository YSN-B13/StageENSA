# Décisions métier et questions ouvertes (Q1–Q14) — Phase 1

> **Statut :** Document d'arbitrage. Seule **Q2** est `RESOLVED` par les preuves des Phases 0/0.1. Les décisions `PROPOSED` ou `NEEDS_APPROVAL` ne doivent pas être considérées comme approuvées tant qu'elles n'ont pas été validées par le binôme / l'encadrant académique.

| ID | Règle(s) source(s) | Statut |
|---|---|---|
| Q1 | Architecture PRD §7 | **NEEDS_APPROVAL** |
| Q2 | Environnement PRD §7.1 | **RESOLVED** |
| Q3 | RG18, RG22, RG23, F3.6 | **RESOLVED — Phase 3** |
| Q4 | RG20, RG22 | **RESOLVED — Phase 3** |
| Q5 | RG6, RG7 | **RESOLVED — Phase 3** |
| Q6 | RG26, RG29 | **RESOLVED — Phase 4** |
| Q7 | RG26, RG27, RG31 | **RESOLVED — Phase 4** |
| Q8 | RG6, RG25, RG35, RG36, RG39 | **RESOLVED — Phase 4** |
| Q9 | RG36, RG41, RG42 | **RESOLVED — Phase 4** |
| Q10 | RG8, RG30 | **RESOLVED — Phase 4** |
| Q11 | RG46, RG48 | **RESOLVED — Phase 4** |
| Q12 | RG30, RG43, RG44 | **RESOLVED — Phase 4** |
| Q13 | F1.3, RG2, RG4 | **PROPOSED** |
| Q14 | PDF p.2 vs pp.9–10 | **NEEDS_APPROVAL** |

---

## Détail des analyses

### Q1 — Ant et déploiement WildFly vs Maven/Gradle
- **Source :** PDF p.10 (Maven ou Gradle), `AGENTS.md` §2 (Maven interdit, Ant obligatoire, WildFly 41).
- **Ambiguïté :** Le PDF cite Maven/Gradle alors que la contrainte projet impose Ant sans Maven.
- **Options :** (A) Conserver Ant `1.10.17` + WildFly `41.0.1.Final` (prouvé fonctionnel en Phase 0.1) avec accord académique ; (B) Revenir à Maven/Gradle (exclu par `AGENTS.md`).
- **Recommandation :** Option A — conserver Ant `1.10.17` + WildFly `41.0.1.Final` (`jboss-deployment-structure.xml` + `spring.jta.enabled=false`).
- **Conséquences techniques :** Déjà opérationnel ; nécessite uniquement confirmation académique. **Statut : NEEDS_APPROVAL.**

### Q2 — Versions réelles MySQL et Apache Ant
- **Source :** PRD §7.1, §11.
- **Résolution :** Vérifié en Phases 0 et 0.1 : **MySQL Community Server `26.10.0`** + **`mysql-connector-j:26.10.0`** ; **Apache Ant `1.10.17`** (pool Eclipse `.p2`, exécuté via `scripts/antw.cmd` ; aucun Ant 1.9 installé). **Statut : RESOLVED.**

### Q3 — États `CONFIRMEE` / `EXPIREE`, délai de 7 jours et portée de l'annulation (`RG18`, `RG22`, `RG23`, `F3.6`)
- **Ambiguïté :** `RG18` ne cite pas `CONFIRMEE` ni `EXPIREE`, alors que `RG22` impose une confirmation sous 7 jours (lorsque plusieurs candidatures sont `ACCEPTEE`) et parle d'expiration, et `F3.6` indique que la confirmation d'une offre annule automatiquement les autres (`ANNULEE`). De plus, `RG23` autorise 1 stage confirmé par type et par année universitaire.
- **Interprétations :**
  - *États :* (A) Ajouter explicitement `CONFIRMEE` et `EXPIREE` dans `StatutCandidature` ; (B) Garder `ACCEPTEE` avec un booléen `confirmee` et utiliser `ANNULEE` pour l'expiration.
  - *Point de départ des 7 jours :* (A) À partir du moment où l'étudiant obtient ≥ 2 acceptations simultanées ; (B) Dès la première acceptation (`acceptedAt + 7j`).
  - *Portée de l'annulation (`F3.6`) :* (A) Annuler uniquement les autres candidatures du **même type de stage et de la même année universitaire** (cohérent avec `RG23`) ; (B) Annuler toutes les autres candidatures de l'étudiant tous types confondus.
- **Décision validée explicitement pour la Phase 3.** États `CONFIRMEE` et `EXPIREE`. L’échéance de chaque acceptation est fixée à sa date d’acceptation plus le nombre de jours configuré (initialement 7), à la même heure au Maroc. L’intervalle de confirmation exclut l’instant de l’échéance. Les autres acceptations encore valides du même type et de la même année sont annulées. Une acceptation déjà échue est expirée.

### Q4 — Décompte des places d'une offre (`RG20`, `RG22`)
- **Ambiguïté :** Comment compter les places consommées par rapport à `nbPlaces` ?
- **Interprétations :** (A) Compter `ACCEPTEE` + `CONFIRMEE` (les places sont réservées dès l'acceptation et libérées sur `ANNULEE`/`EXPIREE`) ; (B) Ne compter que `CONFIRMEE` (risque de surbooking si plusieurs étudiants confirment).
- **Règle de Phase 3.** Une acceptation avant son échéance et une confirmation réservent chacune une place. L’annulation et l’expiration libèrent la réservation. Les mutations passent par le verrou de l’offre.

### Q5 — Offre multi-filières et périmètre du coordinateur (`RG6`, `RG7`)
- **Ambiguïté :** Une offre peut cibler plusieurs filières (`RG7`), mais un coordinateur est limité à sa filière (`RG6`).
- **Interprétations :** (A) Validation globale unique par le premier coordinateur d'une des filières concernées ; (B) Validation indépendante par chaque coordinateur de filière (visibilité par filière).
- **Règle de Phase 3.** La validation est globale par un coordinateur d’une filière ciblée. Chaque coordinateur ne voit que les candidatures de sa filière, telle qu’enregistrée dans l’inscription liée.

### Q6 — Transitions de refus, annulation et avenants sur `Convention` (`RG26`, `RG29`)
- **Ambiguïté :** `RG26` mentionne `REFUSEE` et `ANNULEE` sans préciser si `REFUSEE` peut revenir à `BROUILLON` (comme `Offre`) ni quel acteur peut déclencher `ANNULEE`.
- **Recommandation :** Autoriser `REFUSEE -> BROUILLON` (correction par l'entreprise), autoriser `ANNULEE` par le coordinateur avant `SIGNEE`, et modéliser les modifications post-signature par une entité dédiée `AvenantConvention` (la convention `SIGNEE` reste immuable).
- **Décision approuvée.** Correction REFUSEE → BROUILLON. Annulation motivée par le coordinateur de la filière avant signature. La candidature demeure confirmée et sa place reste réservée. L’offre conserve son état. Les avenants approuvés font appliquer sujet, missions, dates et gratification au moment de l’approbation. Les versions et les deux PDF originaux restent conservés.

### Q7 — Dépôt de la convention signée et affectation encadrant (`RG26`, `RG27`, `RG31`)
- **Ambiguïté :** Qui téléverse la convention signée et à quel moment l'encadrant est-il affecté pour satisfaire `RG31` ?
- **Recommandation :** Autoriser le dépôt du PDF signé par l'étudiant ou l'entreprise, avec validation finale du passage à `SIGNEE` par le coordinateur ; autoriser la pré-affectation de l'encadrant dès `VALIDEE` (obligatoire au plus tard au passage à `SIGNEE`).
- **Décision approuvée.** Dépôt par l’étudiant ou l’entreprise propriétaire. Contrôle administratif et enregistrement par le coordinateur de la filière avant le début. Les enseignants actifs sont admissibles. L’affectation intervient dès VALIDEE. VALIDEE avec encadrant et SIGNEE consomment une place par étudiant distinct pour l’année. L’annulation libère la charge d’encadrement.

### Q8 — Droits des jurés non encadrants et identité du tuteur (`RG6`, `RG25`, `RG35`, `RG36`, `RG39`)
- **Ambiguïté :** (1) Un enseignant membre du jury mais non encadrant doit pouvoir consulter le rapport final et saisir sa note sans violer `RG6`. (2) Le tuteur entreprise commente et évalue sans créer un 5e rôle utilisateur.
- **Recommandation :** (1) Étendre `RG6` aux dossiers des soutenances où l'enseignant est désigné dans `membre_jury` (accès lecture rapport + saisie de sa propre note). (2) Modéliser `Tuteur` rattaché à `Entreprise` ; en MVP/Phase 2, l'entreprise authentifiée gère les actions du tuteur désigné sur ses conventions (ou via compte nominatif `ENTREPRISE` rattaché à l'entreprise, sans 5e rôle).
- **Décision approuvée.** Le compte entreprise représente le tuteur de sa convention pour les commentaires et l’évaluation. L’acteur et le tuteur sont enregistrés. L’accès des jurés non encadrants à leur dossier de jury relève de la Phase 5.
- **Application Phase 5.** Tout juré peut consulter le rapport final du PFE auquel il est affecté et saisir sa propre note. La liste d’un enseignant est limitée à ses jurys.

### Q9 — Grille d'évaluation tuteur, arrondi et rôles du jury (`RG36`, `RG41`, `RG42`)
- **Ambiguïté :** Les critères exacts de la grille tuteur et les règles d'arrondi ne sont pas fixés dans le PDF.
- **Recommandation :** Table configurable `critere_evaluation` (ex: 4–5 critères par défaut, moyenne simple) ; calculs en `BigDecimal` avec arrondi `HALF_UP` à 2 décimales pour la note finale et comparaison exacte sur les seuils `[10, 12, 14, 16]`.
- **Décision approuvée.** Grille configurable. La moyenne simple est calculée en BigDecimal et arrondie à deux décimales HALF_UP. Le résultat hors PFE provient de l’évaluation du tuteur. Les pondérations PFE relèvent de la Phase 5.
- **Décision approuvée en Phase 5.** Après validation du PV, la modification d’une note exige une demande motivée. Le coordinateur de la filière accepte ou refuse la demande. Une acceptation produit un PV révisé. Les versions précédentes sont conservées.

### Q10 — Numérotation `CONV-ANNEE-NNNN` et calcul de durée en mois (`RG8`, `RG30`)
- **Recommandation :** `ANNEE` = année civile de génération (ex: `CONV-2027-0001`, séquence atomique en base) ; durée calculée en mois calendaires (`ChronoUnit.MONTHS` / contrôle jours) plutôt que `30 jours = 1 mois`.
- **Décision approuvée.** Numérotation CONV-ANNEE-NNNN par année civile de génération au Maroc. Séquence MySQL transactionnelle pour chaque année. Les durées utilisent les mois calendaires.

### Q11 — Modification des paramètres en cours d'année et archivage (`RG46`, `RG48`)
- **Recommandation :** Effet prospectif des paramètres (les conventions/soutenances déjà validées conservent leurs notes/règles figées) ; validation stricte de cohérence à la mise à jour ; blocage serveur de toute mutation (`POST/PUT/PATCH/DELETE`) sur les données liées à une `AnneeUniversitaire` archivée.
- **Décision approuvée.** Les délais de suivi et le seuil d’admission sont figés à la validation de la convention. Les libellés et valeurs sont figés à l’évaluation. Les données archivées sont consultables en lecture seule.
- **Décision approuvée en Phase 5.** Un coordinateur désigné par configuration peut clôturer l’année commune pour toutes les filières. Les pondérations PFE et le créneau sont figés à la planification.

### Q12 — SMTP, modèles PDF (convention/PV) et pièces jointes (`RG30`, `RG43`, `RG44`)
- **Recommandation :** Pattern Outbox persisté en base (`notification_outbox`) pour découpler les transactions métier de l'envoi SMTP (avec serveur SMTP local de test type Mailpit/mock en dev) ; gabarit institutionnel ENSA Khouribga pour le PDF OpenPDF tant qu'aucun modèle Word/PDF officiel n'est fourni.
- **Décision approuvée.** Outbox transactionnelle et SMTP local pour la recette. Le modèle PDF officiel s’applique s’il est fourni. Le modèle provisoire de démonstration est identifié dans le PDF. PDFBox 3.0.7 existant est réutilisé pour la génération.

### Q13 — Initialisation du premier coordinateur et des référentiels (`F1.3`, `RG2`, `RG4`)
- **Recommandation :** Aucune inscription publique `COORDINATEUR` ni `ENSEIGNANT`. Initialisation via script SQL de seed idempotent / configuration de démarrage (filières, années universitaires, salles, paramètres `RG46`, comptes coordinateurs initiaux). **Statut : PROPOSED.**

### Q14 — Diagrammes D1–D7 (p.2) vs D1–D5 (pp.9–10)
- **Ambiguïté :** La page 2 mentionne `D1 à D7` alors que le tableau normatif p.9 détaille `D1 à D5` (avec 3 diagrammes de séquence et 3 diagrammes d'états-transitions).
- **Recommandation :** Produire `D1`–`D5` (et leurs sous-diagrammes, soit 9 diagrammes au total) et confirmer avec l'encadrant si deux diagrammes supplémentaires (`D6` composants/déploiement, `D7` MPD) sont attendus. **Statut : NEEDS_APPROVAL.**
