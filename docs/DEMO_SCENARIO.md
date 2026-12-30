# Démonstration StageENSA

Prévoir 10 à 15 minutes. Avec la configuration Compose par défaut, ouvrir [StageENSA Démonstration](http://localhost:8080/). Utiliser une copie isolée du jeu fictif et son répertoire PDF correspondant. Préparer un compte fictif pour chacun des quatre rôles.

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
| 2 min | Étudiant | Ouvrir un stage d’été terminé puis une soutenance PFE avec ses résultats. Télécharger le PV validé. |
| 2 min | Coordinateur | Choisir une année dans les indicateurs, exporter les soutenances en CSV et consulter l’année archivée. Montrer le refus d’une modification liée à cette année. |

## Reproduction

1. Préparer un schéma vierge et un dossier documentaire vide, ou un projet Compose avec des volumes dédiés. Charger le [jeu fictif](../README.md#4-données-de-démonstration-reproductibles) avant de démarrer l’application.
2. Exécuter le vérificateur du seed. Il contrôle 40 étudiants, 15 entreprises, 40 offres, 100 candidatures et 328 PDF fictifs. Le jeu couvre les filières IID et GI et contient une année archivée.
3. Ouvrir la sonde de santé puis se connecter avec les [comptes fictifs](../DEMO_ACCOUNTS.md). Vérifier un rapport, une convention signée, le téléchargement d’un PV et les trois exports CSV. Les dates du jeu sont construites à partir d’un calendrier de référence. Les tâches planifiées traitent les échéances selon l’horloge réelle.
4. Utiliser le profil Compose `demo` et [Mailpit](http://127.0.0.1:8025/) si la démonstration couvre les e-mails. Préparer des copies distinctes pour rejouer les décisions irréversibles de la démonstration.

Les versions de PV à **14,40/20** et **14,80/20** proviennent de l’instantané de recette historique. Les résultats présents dans une installation neuve sont ceux du seed. [Preuves de migration](reports/ARCHITECTURE_MIGRATION_REPORT.md)

Les PDF institutionnels officiels restent à obtenir. Les documents générés portent la mention de modèle provisoire.
