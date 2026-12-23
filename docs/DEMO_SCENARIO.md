# Démonstration StageENSA

Prévoir 10 à 15 minutes. Avec la configuration Compose par défaut, ouvrir [StageENSA Démonstration](http://localhost:8080/). Utiliser une copie isolée du jeu fictif et son répertoire PDF correspondant. Distribuer les identifiants des quatre comptes de présentation par un canal privé.

| Durée | Rôle | Parcours |
|---|---|---|
| 2 min | Étudiant | Ouvrir le catalogue et ses filtres. Consulter les candidatures et les échéances. |
| 2 min | Entreprise | Parcourir les offres et candidatures reçues. Montrer le suivi d’un entretien et la convention de stage. |
| 2 min | Coordinateur | Ouvrir le journal des décisions et la liste des conventions. Montrer le numéro, le tuteur et l’affectation. |
| 2 min | Enseignant | Ouvrir un stage encadré, télécharger le rapport et afficher ses commentaires. |
| 2 min | Étudiant | Ouvrir un stage d’été terminé puis une soutenance PFE avec ses résultats. Télécharger les deux versions du PV. |
| 2 min | Coordinateur | Choisir une année dans les indicateurs, exporter les soutenances en CSV et consulter l’année archivée. Montrer le refus d’une modification liée à cette année. |

## Reproduction

Le parcours PFE présente un PV initial à **14,40/20** et un PV révisé à **14,80/20**. La restauration autonome a vérifié ces notes et les empreintes des 173 PDF de l’instantané fictif. [Preuves de migration](reports/ARCHITECTURE_MIGRATION_REPORT.md)

Pour un jeu neuf, créer un schéma dédié et le laisser installer par Flyway selon le [README](../README.md). Provisionner le coordinateur initial sur la filière de démonstration. `scripts/seed-recruitment-demo.ps1` peuple le socle via les API à partir d’un PDF fictif. Le script reçoit les mots de passe par paramètres sécurisés. Pour observer les e-mails avec le profil Compose `demo`, activer l’envoi vers Mailpit et consulter [sa boîte locale](http://localhost:8025/).

Pour reproduire l’état avancé des conventions, rapports et PV, restaurer un instantané de la base fictive et son répertoire de documents sur une instance de démonstration isolée. Les deux copies doivent être prises au même point de recette. Vérifier le compte connecté, une convention signée, un rapport, les versions de PV et les exports avant la présentation. Conserver les identifiants MySQL, les mots de passe de démonstration et l’instantané hors Git.

Arrêter les écritures avant d’exporter le SQL et de copier les PDF. Suivre la [procédure de sauvegarde et de restauration](../README.md#reprise-dune-base-v7). Une sauvegarde autonome contient déjà l’historique Flyway. Pour un instantané WildFly v7, utiliser la commande de comparaison et de baseline sur la copie avant le premier démarrage du JAR.

Les PDF institutionnels officiels restent à obtenir. Les documents générés portent la mention de modèle provisoire.
