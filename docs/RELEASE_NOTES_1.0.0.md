# StageENSA v1.0.0

StageENSA accompagne les stages et PFE de l’ENSA Khouribga, depuis le recrutement jusqu’à la notation et à l’archivage. La distribution comprend un JAR Spring Boot exécutable, son fichier SHA-256, le code source et une installation Docker Compose.

## Fonctionnalités

- Quatre espaces pour les étudiants, entreprises, enseignants et coordinateurs, avec des accès adaptés au rôle et à la filière.
- Validation des inscriptions étudiantes, recrutement des entreprises par filière et offres dont la publication peut être décidée séparément pour chaque filière.
- Candidatures, entretiens, reports, annulations, constat de présence ou d’absence et confirmation de stage.
- Conventions PDF, dépôt manuel d’une convention signée et approbations électroniques internes sur une version commune du document.
- Affectation des encadrants, rapports d’avancement, commentaires et évaluations du tuteur.
- Soutenances PFE, contrôle des créneaux et des jurys, calcul des notes et procès-verbaux.
- Notifications internes et SMTP, tableaux de bord par filière, année et type de stage, exports CSV et archivage.

## Vérification

La recette 8.3 sur `4f03ff5` a validé les 84 exigences originales et les six extensions. Les neuf essais de charge ont respecté les seuils. Les mesures et contrôles de la distribution sont consignés dans le [rapport de recette](reports/FINAL_ACCEPTANCE_REPORT.md).

Vérifier `stageensa.jar.sha256` après récupération du JAR. Les archives natives et Docker ont des empreintes différentes, en recette 8.3 comme dans la distribution 1.0.0. Pour chaque campagne, les 347 entrées applicatives et de dépendances comparées concordent.

## Limites connues

- Une perte d’acquittement SMTP après acceptation peut entraîner une seconde remise physique. Le risque résiduel a été accepté pour la livraison lors de la recette 8.3.
- L’approbation électronique interne est non certifiée.
- Les modèles institutionnels de convention et de procès-verbal restent provisoires.

[Installation](../README.md) · [Guide de démonstration](DEMO_SCENARIO.md) · [Comptes fictifs](../DEMO_ACCOUNTS.md)
