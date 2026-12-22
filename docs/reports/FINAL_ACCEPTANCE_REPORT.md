# Recette finale StageENSA

**Dernière vérification · NO-GO pour la version finale.** Les suites isolée et MySQL comptent chacune 27 tests réussis, dont la nouvelle régression de clôture. La preuve RG13 inter-instance porte le total à 77 PASS et 7 PARTIAL. Les résultats de cette mission et les preuves restant à obtenir figurent dans le [rapport de préparation à la livraison](FINAL_RELEASE_REPORT.md).

Ce relevé distingue les résultats vérifiés et les travaux restant à clôturer avant validation académique. Voir le [rapport Phase 6.1](PHASE_06_01_REPORT.md) et la [matrice des exigences](../design/REQUIREMENTS_TRACEABILITY.md).

| Porte de sortie | Résultat |
|---|---|
| 36 fonctionnalités et 48 règles traçables | 77 PASS et 7 PARTIAL. Chaque entrée a un résultat et une référence de vérification. |
| Suites automatisées et installation | PASS |
| Restauration MySQL et PDF | PASS |
| Recette HTTP stage d’été | PASS |
| Recette HTTP PFE | PASS, note initiale et note révisée vérifiées après redéploiement |
| Revue de l’interface desktop et mobile | PASS pour les quatre tableaux, à trois largeurs, et le menu clavier. Les captures et parcours métier Playwright sont détaillés dans le rapport RC1. |
| Démonstration | [Scénario et reproduction](../DEMO_SCENARIO.md) |
| Analyse Java | Inventaire OSV de 76 artefacts interrogé et quatre suites d’avis évaluées dans le backlog. |
| Révocation inter-instance | PASS, deux processus WildFly sur la même base MySQL. |
| Concurrence inter-instance | PARTIAL. Dernière place et confirmation rejouées en HTTP sur deux WildFly, avec vérification MySQL de la convention unique. La clôture planifiée par capacité (RG13) a été observée avec deux workers simultanément bloqués sur la même offre. Les courses de conventions, de soutenances et d’archivage restent à compléter. |
| Validation académique | À valider par Yassine et Aya |
