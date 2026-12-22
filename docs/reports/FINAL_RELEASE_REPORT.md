# StageENSA 1.0.0 — Rapport de préparation à la livraison

**Décision de recette · NO-GO.** La version conserve le statut Release Candidate. La matrice compte 77 PASS et 7 PARTIAL après la clôture de RG13.

## Résultats de cette mission

| Contrôle | Résultat |
|---|---|
| RG13 · offre complète | Régression reproduite avant correction. Une offre publiée restait ouverte avec autant de confirmations que de places. Le job sélectionne les offres complètes et revérifie l’échéance ou le nombre de confirmations sous verrou. Une réservation seule reste insuffisante. Sur `stageensa_rc_restore`, le [script de concurrence](../../scripts/verify-stageensa-offer-closure.ps1) a ramené la capacité de l’offre fictive 55 à une place. MySQL a vu deux workers bloqués au même instant sur la ligne, ports clients 64715 et 51285, associés par `netstat -ano -p tcp` aux JVM 12724 (HTTP 8800) et 14140 (HTTP 8900). Après libération du verrou, le script a obtenu `CLOTUREE:1:1:1` pour le statut, les places, les confirmations et les entrées d’outbox. Le script reste hors du WAR. |
| RG48 · clôture planifiée | Le traitement prend un verrou partagé sur l’année avant de modifier l’offre. La nouvelle régression vérifie qu’une offre archivée arrivée à échéance garde son statut et ne reçoit pas d’entrée d’outbox. La course inter-instance reste ouverte. |
| Migrations | v1, référentiels, puis v2 à v6 appliqués via `scripts/install-stageensa-schema.ps1`. MySQL 26.10.0 neuf, port 33416, schéma `stageensa_test`, 35 tables. |
| Ant | `scripts\antw.cmd -Dbuild.dir=build/release-verified -Ddist.dir=dist/release-verified verify test-mysql` a réussi. 76 dépendances vérifiées, 27 tests isolés réussis et 27 tests MySQL réussis. La suite isolée a ignoré 10 tests spécifiques à MySQL. |
| Frontend | `npm.cmd run typecheck`, `npm.cmd run lint`, `npm.cmd test` et `npm.cmd run build -- --configLoader runner` ont réussi. Trois tests réussis. `npm.cmd audit` a réussi avec zéro avis après autorisation d’accès au registre. |
| HTTP du candidat | Ports 8800 et 8900, chacun avec `health` à 200 sur MySQL restauré après déploiement. `auth/me`, `applications/111`, `conventions/59/pdf`, `defenses/2/pv/1` et l’export des conventions ont rendu 401 avec une réponse JSON aux appels anonymes. Les deux WAR déployés correspondent au SHA-256 du WAR candidat. |
| Playwright | BLOQUÉ pour ce WAR. Le script échoue au chargement de `playwright` (`MODULE_NOT_FOUND`) avec l’URL de recette renseignée. Les identifiants fictifs des quatre rôles sont requis pour le rejeu du script. Les preuves navigateur RC1 sont conservées. |

Versions relevées pendant la mission · Java et javac 25.0.5, Ant 1.10.17, Node.js 22.23.3, npm 10.9.9 et MySQL Community Server 26.10.0. Le compilateur a initialement échoué avec `AccessDeniedException` à la fermeture des JAR sur Windows. L’exécution Ant autorisée hors du bac à sable a permis de reproduire la régression puis de vérifier la correction.

## Exigences ouvertes

| Référence | Preuve manquante |
|---|---|
| RG6 | Contrôles de données et de mutations pour les rôles, propriétaires et filières. La base RC1 restaurée contient des inscriptions sur quatre années et une seule filière, ce qui empêche de conclure sur l’isolation inter-filières. |
| RG48 | Matrice des mutations HTTP avec comparaison MySQL après chaque refus. L’expiration des acceptations et les jobs de rappels lisent encore l’état de l’année sans reprendre le verrou d’archivage utilisé pour la clôture des offres. |
| F6.3 | Courses forcées sur deux WildFly pour la numérotation, l’affectation, le jury, le PV et l’archivage. |
| F7.1, RG44 | Recette événement par événement et reprise SMTP réelle. L’outbox enregistre l’e-mail dans la transaction métier. Deux workers se coordonnent par verrou MySQL. Après cinq échecs la ligne passe à `ECHEC`. Une interruption après acceptation SMTP et avant commit peut produire un renvoi. |
| F7.4 | Comparaison des trois exports avec des références SQL indépendantes, isolation inter-filières et jeux limites. Les preuves de téléchargement et d’autorisation RC1 restent applicables à ce périmètre. |
| RG46 | Vérification des droits, bornes et effets historiques pour chaque paramètre. Les seuils de mention 12, 14 et 16 sont encore codés dans `EvaluationPolicy`. RG46 s’applique aux valeurs numériques et une modification doit préserver les résultats et PV historiques. |

Les événements cités explicitement dans le cahier des charges sont l’entretien planifié (étudiant), l’alerte de convention non signée (coordinateur), le retard de rapport (étudiant et encadrant), l’offre validée (entreprise), la candidature acceptée (étudiant), la convention validée (étudiant et entreprise) et la soutenance planifiée (étudiant et jurés). RG44 couvre également les autres changements importants. La liste des émissions et leurs destinataires doit être rapprochée des notifications internes, de l’outbox et du SMTP dans la recette.

### Valeurs numériques examinées

Les valeurs initiales proviennent du cahier des charges et des migrations. Le contrôleur des paramètres réserve les mises à jour au coordinateur. Le tableau indique où les valeurs prennent effet dans le code.

| Règle ou usage | Valeurs initiales | Contrôle et effet constatés |
|---|---|---|
| RG8 · bornes de durée | Initiation 1 à 2 mois, été 2 à 3, PFE 4 à 6 | Six bornes entières, paires ordonnées et verrouillées. Les offres soumises gardent leurs bornes. Preuve indépendante de cette mission dans le rapport RC1. |
| RG17 · candidatures actives | 5 | Entier de 1 à 365. Lecture à chaque dépôt. |
| RG22 · confirmation | 7 jours | Entier de 1 à 365. Échéance calculée et enregistrée à l’acceptation. |
| RG28 · alerte de signature | 7 jours | Entier de 1 à 365. Lecture par cycle du job. |
| RG32 · charge d’encadrement | 8 étudiants | Entier de 1 à 365. Contrôle sur nouvelle affectation. |
| RG33 et RG34 · rapports | 15 jours de fréquence, 15 jours après la fin | Entiers de 1 à 365. Valeurs figées lors de la validation de la convention. |
| F1.5, F3.1, F4.5, F5.2, RG38 · PDF | CV 5, lettre 5, convention signée 10, rapport d’avancement 10, rapport final 20 Mo | Entiers de 1 à 20. Contrôles lors du dépôt. |
| RG40 · créneau | 45 minutes | Entier de 1 à 365. La fin prévue est enregistrée à la planification. |
| RG41 · poids | 60 % jury et 40 % tuteur | Les deux poids complémentaires sont mis à jour ensemble. Pondération figée à la planification. |
| RG42 · admission et mentions | 10, 12, 14 et 16 | Seuil d’admission configurable et figé à la validation de la convention. Trois seuils de mention restent fixes. |
| RG36, RG39 et RG41 · structure de notation | Échelle de 0 à 20 et trois enseignants | Invariants fixes dans la validation, les calculs et le schéma. Leur portée au regard de RG46 reste à arbitrer en préservant les règles académiques. |

## Provenance et recette conservée

- Commit de base `b633ade0779ba118cac521ec2309f99dcfd43ee4`. Le RC1 était déjà issu d’un arbre de travail non commité. Le gel dépend de la clôture des huit exigences.
- [WAR candidat de cette mission](../../dist/release-verified/stageensa.war) et [empreinte SHA-256](../../dist/release-verified/stageensa.war.sha256). SHA-256 `006A60CDF59242D5F76C915972D12EF6A96441612FC9852B5095D4CE1091352C`.
- Deux copies propres de 165 fichiers sources et des JAR verrouillés ont exécuté `npm ci`, le build Vite et `antw.cmd clean war`. Les archives A et B ont les empreintes `BEC0F3328EDF67C9306685CF6037C789E32276035244FFCAF12B63D154A53A4F` et `31AC4047B4F3B1E222DE6D4DDB7B3C05D41BFC6E7EE819F482535DFC5A49F99D`. Les trois archives ont les mêmes 295 fichiers internes, avec le même SHA-256 par fichier et 70 JAR chacune. Entre A et B, 245 horodatages d’entrée diffèrent et les tailles compressées correspondent. Les deux copies reflètent l’arbre de travail courant.
- Les parcours Stage d’été et PFE, les PV à 14,40 et 14,80 et la restauration des 168 documents restent documentés dans le [rapport RC1](PHASE_06_01_REPORT.md). L’instantané fictif SQL et les documents privés restaurés restent dans l’espace local ignoré par Git. Les modèles PDF conservent leur mention provisoire.
- `stageensa_dev` est restée hors des opérations. La recherche ciblée des motifs de clés privées et jetons n’a pas trouvé de correspondance dans les fichiers Git visibles. Les configurations locales, JAR et WAR sont ignorés par Git.
