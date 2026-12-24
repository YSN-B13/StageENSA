# Refonte UI/UX de StageENSA

## Périmètre

Branche `design/stageensa-ui-ux`, depuis `7088f3d`. La refonte couvre les interfaces React des quatre rôles et les composants partagés. La recette académique de référence recense 36 fonctionnalités et 48 règles. Les tests de cette tâche rejouent la suite existante et les parcours navigateur ciblés. [Recette académique](docs/reports/FINAL_ACCEPTANCE_REPORT.md)

La référence visuelle est le JAR de cette recette, d’empreinte SHA-256 `D2AC38B8D7BC8524AE269742782662DAC70F48753488EB7A87283AFEE9A9D7DF`. Les deux versions utilisent la même copie MySQL 26.10.0 de la sauvegarde fictive et ses documents de démonstration. Les sessions sont ouvertes avec quatre comptes de cette copie et l’envoi d’e-mails est désactivé. Les tests d’intégration utilisent le schéma dédié `stageensa_test`.

## Audit et corrections

| Constat sur la référence | Correction vérifiée dans la refonte |
|---|---|
| Profil et notifications occupaient les premières cartes. À 390 px, les indicateurs de coordination commençaient sous ces cartes. | Le bandeau identifie le contexte du rôle. Le profil est accessible par le menu d’en-tête et le compteur est regroupé avec le lien des notifications. |
| La succession de cartes similaires réduisait la hiérarchie. Les tableaux de bord entreprise et enseignant s’arrêtaient aux compteurs. | L’étudiant voit d’abord ses échéances. L’entreprise retrouve des candidatures et leurs entretiens renseignés. L’enseignant retrouve ses dossiers et le calendrier des jurys. Chaque aperçu ouvre le dossier correspondant. |
| Le taux de placement, les conventions en attente et les exports étaient mêlés dans le même texte. | Les métriques sont distinctes et les valeurs des répartitions sont libellées à côté des barres. Le sélecteur d’année, les exports et la clôture restent dans la vue de coordination. |
| Le seuil de repli laissait peu de largeur aux vues métier sur tablette. Le débordement des tables n’était pas accessible directement au clavier. | Le menu se replie sous 1024 px. Les zones de défilement sont nommées et accessibles au clavier. Le catalogue distingue les filtres, l’action de création et les résultats. |
| L’indication de chargement et les états vides variaient selon la vue. La navigation interne ne rendait pas le focus au contenu. | Les primitives d’alerte, de chargement, de confirmation et de résultat vide sont partagées. Les transitions donnent le focus au contenu. Les contrôles du menu et du profil restituent le focus à la fermeture via Échap. |

Le système emploie les composants HTML natifs et des jetons CSS. Les mesures de contraste de la palette donnent 14,40:1 pour le texte principal sur blanc, 5,76:1 pour le texte secondaire sur le fond et 7,40:1 pour le texte du bouton principal. La bordure de champ sur blanc atteint 3,11:1. [Système de design](DESIGN_SYSTEM.md)

## Parcours reliés aux exigences

| Exigences | Surfaces couvertes |
|---|---|
| F1, RG1–6 | Connexion, identité, profils, administration des comptes et accès par rôle |
| F2–F3, RG7–24 | Catalogue, filtres, pagination, offres entreprise, suivi des candidatures et accès aux entretiens |
| F4–F5, RG24–36 | Conventions, dossiers encadrés, documents et suivi de stage |
| F6, RG37–43 | Calendrier des soutenances, accès au jury, notes et procès-verbaux dans les écrans existants |
| F7, RG44–48 | Notifications, synthèses métier, année sélectionnée, statistiques, exports, journal et archives |

Les aperçus de l’entreprise et de l’enseignant utilisent les premières entrées visibles des listes existantes. Les statistiques de coordination et les compteurs proviennent de `/api/v1/dashboard/*`. Les aperçus chargent les routes de liste, de convention et de soutenance déjà utilisées dans l’application. Le diff de la refonte porte sur le frontend, la vérification navigateur et la documentation.

## Comparaisons avant et après

Les captures des quatre tableaux de bord couvrent 1440, 1024, 768 et 390 px. Les écrans de connexion et douze vues métier complètent la comparaison à 1440 et 390 px.

La première comparaison a montré un espace vertical superflu au-dessus de l’en-tête à 768 px et une quatrième carte d’indicateur isolée à 1024 px. Les captures finales montrent la correction du placement des bandeaux et une grille équilibrée de quatre indicateurs, avec deux colonnes sur mobile.

| Espace | Bureau | Mobile |
|---|---|---|
| Étudiant | [Avant](docs/screenshots/ui-ux-redesign/avant/etudiant-accueil-1440.png) · [Après](docs/screenshots/ui-ux-redesign/apres/etudiant-accueil-1440.png) | [Avant](docs/screenshots/ui-ux-redesign/avant/etudiant-accueil-390.png) · [Après](docs/screenshots/ui-ux-redesign/apres/etudiant-accueil-390.png) |
| Entreprise | [Avant](docs/screenshots/ui-ux-redesign/avant/entreprise-accueil-1440.png) · [Après](docs/screenshots/ui-ux-redesign/apres/entreprise-accueil-1440.png) | [Avant](docs/screenshots/ui-ux-redesign/avant/entreprise-accueil-390.png) · [Après](docs/screenshots/ui-ux-redesign/apres/entreprise-accueil-390.png) |
| Enseignant | [Avant](docs/screenshots/ui-ux-redesign/avant/enseignant-accueil-1440.png) · [Après](docs/screenshots/ui-ux-redesign/apres/enseignant-accueil-1440.png) | [Avant](docs/screenshots/ui-ux-redesign/avant/enseignant-accueil-390.png) · [Après](docs/screenshots/ui-ux-redesign/apres/enseignant-accueil-390.png) |
| Coordinateur | [Avant](docs/screenshots/ui-ux-redesign/avant/coordinateur-accueil-1440.png) · [Après](docs/screenshots/ui-ux-redesign/apres/coordinateur-accueil-1440.png) | [Avant](docs/screenshots/ui-ux-redesign/avant/coordinateur-accueil-390.png) · [Après](docs/screenshots/ui-ux-redesign/apres/coordinateur-accueil-390.png) |

## Vérifications

| Commande | Statut et portée |
|---|---|
| `npm.cmd --prefix frontend run lint` | PASS. ESLint sur les sources frontend. |
| `npm.cmd --prefix frontend test` | PASS. 3 tests Vitest. |
| `npm.cmd --prefix frontend run build` | PASS. TypeScript et bundle Vite de production. |
| `./mvnw.cmd "-Dmaven.repo.local=$repo" '-Dfrontend.skip=true' '-Pmysql-integration' clean verify` | PASS. Surefire, 27 réussis sur 43, 16 scénarios réservés à MySQL ignorés dans cette passe. Failsafe, 33 réussis sur MySQL, aucun ignoré. |
| `./mvnw.cmd "-Dmaven.repo.local=$repo" '-Dfrontend.skip=true' '-DskipTests' package` après le build frontend | PASS. Les fichiers JS et CSS du JAR ont les mêmes empreintes SHA-256 que la sortie Vite. |
| `node scripts/verify-stageensa-visual.cjs` avec `STAGEENSA_UI_VISUAL_MODE=baseline` | PASS. 42 captures avant sur la référence locale. |
| `node scripts/verify-stageensa-visual.cjs` | PASS. 42 captures après, quatre rôles, quatre largeurs, douze vues métier, en-tête et menu clavier, tables, chargement et erreur réseau locale. |
| `node scripts/verify-stageensa-ui.cjs` | PASS. Connexion des quatre rôles, profil et CV étudiant, filtres du catalogue, année archivée et trois exports CSV. |
| `docker compose -p stageensa-uiux-check build app` | PASS. Image locale `stageensa-uiux-check-app:latest`, manifeste `sha256:b085285845e5e307745f42471076557d8a16b7aa2aa0e23c31ac1619786a4f72`. |

Les scripts Playwright utilisent l’URL de recette locale et les variables `STAGEENSA_UI_<ROLE>_EMAIL`, `STAGEENSA_UI_<ROLE>_PASSWORD`, `BROWSER_EXECUTABLE` et `STAGEENSA_SCREENSHOTS`. Le scénario de régression existant utilise également `STAGEENSA_UI_PDF`. Le script visuel simule une panne de lecture par interruption de requête, puis retrouve le résultat réel au rechargement. Les captures restent limitées au jeu fictif.

Pour Maven, `$repo` pointe vers le cache local `.phase03-local/migration-audit/m2`. Les rapports JUnit restent dans `target/surefire-reports` et `target/failsafe-reports`. Le JAR final local a pour empreinte SHA-256 `784CF9696401D8BD8FDF8DAE3C223C44DD72F81A12D92F4F927922685DB75192`.

UI/UX Pro Max a été appliqué via son guide intégré. Le moteur de recherche Python du skill est indisponible sur le PATH de cette machine.
