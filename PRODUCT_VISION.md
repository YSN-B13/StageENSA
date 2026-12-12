# StageENSA — Vision produit

**Version :** 0.1 — 12 décembre 2026 | **Statut :** proposition à valider

**Contexte :** ENSA Khouribga, filière IID, module JEE, mini-projet en binôme. Source normative : `Projet_JEE_StageENSA(1).pdf`, pages 1–10. Livraison : 4 janvier 2027 ; soutenance : 7 janvier 2027.

## 1. Vision

StageENSA est une plateforme web institutionnelle qui centralise le cycle de vie des stages et PFE, de la publication des offres à la validation académique finale. Elle remplace les échanges dispersés par un processus traçable, sécurisé et pilotable par filière.

Pour les étudiants, elle rend visibles les opportunités et les échéances. Pour les entreprises, elle structure le recrutement et le suivi. Pour les enseignants, elle simplifie l'encadrement et l'évaluation. Pour les coordinateurs, elle fournit une vue consolidée des placements, validations et soutenances.

## 2. Problème et proposition de valeur

| Problème actuel (PDF p.1) | Réponse produit |
|---|---|
| Offres dispersées dans les e-mails | Catalogue validé, recherche et filtres |
| Candidatures difficiles à suivre | Historique et états contrôlés |
| Conventions tardives et papier | Génération PDF, dépôt signé, rappels |
| Encadrement peu visible | Affectation, rapports, commentaires et évaluation |
| Organisation complexe des soutenances | Planning avec détection des conflits, calcul des notes |
| Pilotage administratif fragmenté | Indicateurs, exports, journal des décisions |

## 3. Utilisateurs et besoins

| Profil | Besoin principal | Résultat attendu |
|---|---|---|
| Étudiant | Trouver et confirmer un stage compatible | Suivre ses démarches sans perdre d'échéance |
| Entreprise (responsable et tuteur) | Recruter et accompagner des stagiaires | Gérer ses offres, dossiers et évaluations |
| Enseignant | Encadrer et participer aux jurys | Accéder aux dossiers autorisés et saisir ses retours |
| Coordinateur | Contrôler le processus de sa filière | Valider, affecter, planifier et mesurer |
| Système (acteur technique) | Exécuter les traitements récurrents | Clôtures, expirations et notifications fiables |

## 4. Parcours de référence

Inscription → validation entreprise → offre soumise → validation → candidature → examen → entretien → acceptation → confirmation → convention → validation → PDF → dépôt signé → encadrement et suivi → évaluation du tuteur → rapport final et soutenance pour le PFE → note finale → archivage.

Les stages hors PFE sont validés sur l'évaluation du tuteur, sans soutenance. Le parcours n'autorise pas le contournement des transitions ni des permissions (voir PRD, RG1–RG48).

## 5. Périmètre de la première livraison

Tous les sept modules du sujet sont requis : comptes et sécurité, offres, candidatures, conventions, suivi, soutenances, notifications et tableaux de bord. Un MVP intermédiaire peut couvrir les trois premiers modules, mais ne remplace pas la livraison académique complète.

Hors périmètre proposé : application mobile native, paiement, marketplace publique multi-écoles, signature électronique qualifiée, moteur IA de recommandation, intégration à un SI externe. Le dépôt d'une convention signée reste obligatoire ; les avenants et demandes de correction de notes ne sont pas hors périmètre.

## 6. Objectifs et indicateurs

Les cibles suivantes sont des critères proposés, non des résultats mesurés :

| Indicateur | Cible de livraison |
|---|---|
| Couverture fonctionnelle | 36 fonctionnalités référencées, 7 modules |
| Couverture métier | 48 règles tracées vers conception, code et tests |
| Sécurité | Aucun accès inter-utilisateur ou inter-filière non autorisé dans les tests |
| Intégrité | Aucun dépassement de capacité ni conflit de soutenance dans les tests concurrents |
| Reproductibilité | Installation et build documentés, sans Maven |
| Démonstration | Au moins 30 étudiants, 10 entreprises, 25 offres, 60 candidatures (exigence du PDF) |
| Taux de placement | Étudiants distincts avec convention SIGNEE / étudiants de la filière, par année (RG47) ; aucune cible opérationnelle inventée |

## 7. Principes produit

- La cohérence métier prime sur le nombre d'écrans et la sophistication visuelle.
- Toute décision de validation ou refus est attribuée et datée.
- Les paramètres numériques sont configurables, non codés en dur.
- L'interface est en français par défaut (choix proposé), accessible et responsive.
- La sécurité est appliquée côté serveur, indépendamment de l'interface.
- Les données de démonstration sont fictives ; aucun secret ni document étudiant réel dans Git.

## 8. Orientation technique

Le PDF impose Spring Boot et des sources frontend Angular ou React (p.9–10). L'environnement déclaré est Java 25, Ant 1.9, Eclipse 2026-09, WildFly 41.0.1.Final et MySQL « 26.10.0 ». Aucun Maven ne doit être utilisé. Le PRD propose React et Spring Boot 3.5 avec Ant et JAR locaux, sous réserve d'un prototype de compatibilité. WildFly est un objectif de déploiement à vérifier, pas une compatibilité acquise. Une variante Jakarta EE native nécessite l'accord du professeur.

## 9. Organisation et jalons

Plan proposé pour un projet initialisé de zéro : 12–15 décembre cadrage, conception et preuve technique ; 16–19 décembre socle et sécurité ; 20–24 décembre offres et candidatures ; 25–28 décembre conventions et suivi ; 29 décembre–2 janvier soutenances, statistiques, tests et rapport ; 3 janvier répétition et gel ; 4 janvier livraison ; 7 janvier soutenance. Ce calendrier est indicatif et doit être ajusté selon les résultats réels.

Le binôme valide les décisions ensemble. Antigravity est un assistant de développement, pas le décideur métier. PStack fournit une méthode de travail rigoureuse adaptée au contexte ; aucune installation Cursor native dans Antigravity n'est supposée. Voir le PRD pour les contrôles et le workflow.

## 10. Décisions ouvertes

Voir le registre des questions du PRD : autorisation d'Ant et du déploiement WildFly, interprétation des transitions manquantes, périmètre inter-filières, paramètres de notes, SMTP et modèle de convention. Aucune de ces décisions n'est présentée comme approuvée.
