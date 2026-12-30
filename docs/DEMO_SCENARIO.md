# Démonstration StageENSA

Prévoir 10 à 15 minutes. Avec la configuration Compose par défaut, ouvrir [StageENSA Démonstration](http://localhost:8080/). Utiliser une copie isolée du jeu fictif et son répertoire PDF correspondant. Distribuer les identifiants des quatre comptes de présentation par un canal privé.

Avant la présentation, vérifier la sonde de santé, les quatre connexions et l’accès au répertoire des PDF. Si la présentation inclut les notifications par e-mail, démarrer le profil Compose `demo` avec les envois activés vers Mailpit.

## Recette interactive 8.3

Sur une copie neuve du jeu fictif, choisir une convention encore avant sa date de début, avec la filière et les comptes décrits dans [les comptes de démonstration](../DEMO_ACCOUNTS.md). Le coordinateur affecte l’encadrant. L’étudiant, l’entreprise et le coordinateur consultent le PDF de la version courante, cochent leur consentement et signent chacun depuis leur session. Après la troisième approbation, télécharger le PDF approuvé et ouvrir **Versions et preuves d’approbation** pour consulter les trois preuves et l’empreinte de la version. Utiliser une autre convention pour montrer le dépôt manuel d’un PDF signé et son enregistrement par le coordinateur.

Pour montrer le recrutement par filière, soumettre une offre IID et GI avec une entreprise autorisée dans les deux filières. Approuver l’offre en IID et la refuser avec un motif en GI. Vérifier sa présence dans le catalogue IID et son absence du catalogue GI. Après avoir planifié puis reporté un entretien, attendre le nouveau créneau et enregistrer sa réalisation avant d’accepter la candidature.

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

Pour un jeu neuf, créer un schéma dédié et le laisser installer par Flyway selon le [README](../README.md). Provisionner le coordinateur initial sur la filière de démonstration. Le script `scripts/seed-recruitment-demo.ps1` accepte l’URL locale à la racine de Tomcat ou sous `/stageensa`. Exécuter la commande PowerShell avec un PDF fictif local.

```powershell
.\scripts\seed-recruitment-demo.ps1 -BaseUrl 'http://127.0.0.1:8080/' `
    -CoordinatorEmail 'coordinateur@example.test' `
    -CoordinatorPassword (Read-Host 'Mot de passe du coordinateur' -AsSecureString) `
    -DemoPassword (Read-Host 'Mot de passe des comptes fictifs' -AsSecureString) `
    -Batch 'demo100' -PdfPath '.\recette-fictive.pdf'
```

Remplacer l’adresse de l’exemple par celle du coordinateur provisionné et le chemin du PDF par le fichier de test choisi. Mailpit affiche les notifications de démonstration sur [sa boîte locale](http://localhost:8025/).

Pour reproduire l’état avancé des conventions, rapports et PV, restaurer un instantané de la base fictive et son répertoire de documents sur une instance de démonstration isolée. Les deux copies doivent être prises au même point de recette. Vérifier le compte connecté, une convention signée, un rapport, les versions de PV et les exports avant la présentation. Conserver les identifiants MySQL, les mots de passe de démonstration et l’instantané hors Git.

Arrêter les écritures avant d’exporter le SQL et de copier les PDF. Suivre la [procédure de sauvegarde et de restauration](../README.md#reprise-dune-base-v7). Une sauvegarde autonome contient déjà l’historique Flyway. Pour un instantané antérieur à Flyway au schéma v7, utiliser la commande de comparaison et de baseline sur la copie avant le premier démarrage du JAR.

Les PDF institutionnels officiels restent à obtenir. Les documents générés portent la mention de modèle provisoire.
