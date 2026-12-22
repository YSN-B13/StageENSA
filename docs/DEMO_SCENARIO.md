# Démonstration StageENSA

Prévoir 10 à 15 minutes. Sur la machine de recette, ouvrir [StageENSA Démonstration](http://127.0.0.1:8700/stageensa/). Cette instance utilise `stageensa_demo`. Les quatre comptes de présentation sont les comptes fictifs de la base de démonstration. Distribuer leurs identifiants par un canal privé.

| Durée | Rôle | Parcours |
|---|---|---|
| 2 min | Étudiant | Ouvrir le catalogue et ses filtres. Consulter les candidatures et les échéances. |
| 2 min | Entreprise | Parcourir les offres et candidatures reçues. Montrer le suivi d’un entretien et la convention de stage. |
| 2 min | Coordinateur | Ouvrir le journal des décisions et la liste des conventions. Montrer le numéro, le tuteur et l’affectation. |
| 2 min | Enseignant | Ouvrir un stage encadré, télécharger le rapport et afficher ses commentaires. |
| 2 min | Étudiant | Ouvrir un stage d’été terminé puis une soutenance PFE avec ses résultats. Télécharger les deux versions du PV. |
| 2 min | Coordinateur | Choisir une année dans les indicateurs, exporter les soutenances en CSV et consulter l’année archivée. |

## Reproduction

Le parcours PFE présente un PV initial à **14,40/20** et un PV révisé à **14,80/20**. La restauration RC1 a vérifié ces notes et les empreintes des 168 PDF de l’instantané fictif. [Preuves de recette RC1](reports/PHASE_06_01_REPORT.md)

Créer un schéma dédié avec le script d’installation indiqué dans le [README](../README.md). Provisionner le coordinateur initial sur la filière de démonstration. `scripts/seed-recruitment-demo.ps1` peuple le socle via les API à partir d’un PDF fictif. Le script reçoit les mots de passe par paramètres sécurisés.

Pour reproduire l’état avancé des conventions, rapports et PV, restaurer un instantané de la base fictive et son répertoire de documents sur une instance de démonstration isolée. Les deux copies doivent être prises au même point de recette. Vérifier le compte connecté, une convention signée, un rapport, les versions de PV et les exports avant la présentation. Conserver les identifiants MySQL, les mots de passe de démonstration et l’instantané hors Git.

Utiliser `scripts/snapshot-stageensa-demo.ps1` pendant une pause des écritures métier. Le fichier d’options MySQL fournit l’hôte, le port et les identifiants locaux, avec le schéma omis du fichier. Le script produit le SQL, les documents privés et leurs empreintes. Pour restaurer, importer le SQL dans un schéma de démonstration vide avec un compte limité à ce schéma, puis raccorder la copie des documents via `STAGEENSA_UPLOAD_DIR`.

Les PDF institutionnels officiels restent à obtenir. Les documents générés portent la mention de modèle provisoire.
