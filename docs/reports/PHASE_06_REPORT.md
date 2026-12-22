# Phase 06 — Stabilisation et recette StageENSA

## Produit et corrections

- L’espace entreprise présente les offres actives, les candidatures reçues, les entretiens futurs et les étudiants ayant une convention signée sur une année ouverte. Le tableau enseignant présente les encadrés, les rapports autorisés, les soutenances à venir et les notes à saisir. Les deux API vérifient le rôle et calculent les indicateurs sur les données du compte.
- La navigation est regroupée par domaine. Le menu mobile peut être replié. Le clavier peut atteindre directement le contenu principal. Le lien de notifications montre le nombre de messages non lus.
- Les chemins API inconnus et les méthodes HTTP interdites renvoient des erreurs 404 et 405 structurées. Un test HTTP vérifie les deux codes et l’en-tête `Allow`.
- Le [script d’installation](../../scripts/install-stageensa-schema.ps1) contrôle le nom et l’état vide de la base avant d’appliquer les migrations dans l’ordre. Aucun changement de schéma n’a été appliqué à `stageensa_dev` pendant la Phase 6.

## Exécutions

| Vérification | Résultat |
|---|---|
| Ant de référence, avant modifications | 24 tests isolés et 22 tests MySQL réussis |
| `scripts\antw.cmd verify test-mysql` | 25 tests isolés et 23 tests MySQL réussis |
| `scripts\antw.cmd test-mysql` après extension de la concurrence | 23 tests réussis. Deux validations simultanées ont produit un seul PV initial. Une mutation concurrente à la clôture a été refusée. |
| TypeScript, ESLint, tests npm et Vite avec `--configLoader runner` | PASS, deux tests frontend |
| Vérification des 76 dépendances locales par le manifeste | PASS |
| Chaîne de migrations sur MySQL 26.10.0 vierge | PASS, 35 tables |
| Restauration SQL dans une seconde base isolée | PASS, 54 comptes, 7 conventions et 2 versions de PV |
| Restauration du stockage privé | PASS, 149 PDF comparés par SHA-256 |

La sauvegarde SQL de la base fictive a été restaurée avec succès. Le client n’avait pas accès aux politiques de masquage du serveur. La restauration a couvert les tables StageENSA et les documents privés de cette base.

Les rapports JUnit sont dans `build/test-reports/` et `build/mysql-test-reports/`. Les fonctionnalités et les règles sont recensées séparément dans la [matrice de traçabilité](../design/REQUIREMENTS_TRACEABILITY.md).

## Sécurité et dépendances

| Sujet | Niveau ou portée | Traitement et preuve |
|---|---|---|
| Mauvais codes HTTP pour routes et méthodes | Faible | Réponse REST corrigée et test de régression exécuté |
| npm | Inventaire verrouillé | `npm audit` a retourné 0 avis |
| Java, OSV | Inventaire de 76 artefacts | L’appel `querybatch` a échoué par délai de connexion. L’analyse ciblée ci-dessous ne couvre qu’une partie de l’inventaire. |
| PDFBox 3.0.7 | CVE-2026-33929 | L’avis vise le module d’exemples. Le WAR embarque le cœur PDFBox et le code source ne réutilise pas l’exemple concerné. [Avis Apache PDFBox](https://pdfbox.apache.org/security.html) |
| Spring Framework 6.2.19 | CVE-2026-59282 | L’avis exige une liste autoalimentée dans la cible de liaison. Les formulaires serveur examinés utilisent des champs scalaires. Le verrou reste inchangé. [Avis Spring](https://spring.io/security/cve-2026-59282/) |

Les vérifications défensives ont reposé sur les contrôles métier et les tests existants pour les sessions, le CSRF, les rôles, les documents PDF privés et les champs CSV. La matrice IDOR HTTP exhaustive, la révocation de session inter-instance et l’inventaire complet des avis Java restent ouverts.

## Recette WildFly et performance

Le stage d’été fictif a suivi la chaîne offre, entretien, confirmation, signature, rapport, commentaires et évaluation. La note de 15/20 était visible depuis le compte étudiant. Le premier créneau PFE de recette a correctement renvoyé 409 en raison d’un juré déjà occupé, y compris dans une autre salle.

Le PFE a été planifié sur un créneau libre. Le rapport final, les trois notes, le PV initial à 14,40/20, sa révision à 14,80/20 et l’archivage ont été vérifiés par HTTP. Après redéploiement du WAR standard, les quatre rôles se sont connectés et l’étudiant a pu relire les deux PDF du PV. Le tableau entreprise a répondu 403 pour l’enseignant. Douze notifications de soutenance et de publication du PV sont marquées `ENVOYEE` dans l’outbox SMTP locale.

La démonstration contient 41 étudiants, 11 entreprises, 35 offres et 73 candidatures sur une base dédiée. Le menu mobile a été ouvert et utilisé au clavier. La largeur du document et celle de la zone visible étaient toutes deux de 375 px pendant la capture.

Le [script d’instantané de démonstration](../../scripts/snapshot-stageensa-demo.ps1) a produit une copie privée du schéma fictif et 157 documents accompagnés de leurs empreintes. Les identifiants restent dans la configuration locale.

- [Espace entreprise sur ordinateur](../screenshots/phase-06/entreprise-desktop.jpg)
- [Espace entreprise sur mobile](../screenshots/phase-06/entreprise-mobile.jpg)
- [PV de démonstration révisé](../screenshots/phase-06/pv-demonstration.pdf)

Médiane locale de neuf lectures de `/api/v1/referentials/filieres` après échauffement sur le même serveur. Avant 23,5 ms. Après 16,2 ms. Cette comparaison ponctuelle n’établit aucun gain de performance. Un profil SQL des pages à forte volumétrie et les preuves de concurrence inter-instance restent ouverts.

## Livraison

Le WAR candidat est `dist/stageensa.war`. Le fichier déployé sur le port 8700 a la même empreinte. L’inspection a trouvé 70 JAR, le frontend de production et les descripteurs WildFly. Le contrôle de contenu a recherché les doublons, les configurations privées, les bibliothèques et les profils de test, l’API Servlet fournie et les classes d’horloge de recette.

```text
428CF0E2DF7FF5D1DD2F875C8CE6E788D21C7CCCD23E32421291835C0D7D26D0
```

Les décisions Q1, Q13 et Q14 conservent leurs statuts documentés. Les diagrammes UML approuvés par le binôme sont à déposer dans le projet. Le modèle institutionnel officiel de convention et de PV reste à fournir.
