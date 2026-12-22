# Recette finale StageENSA

## Candidat autonome

Le JAR Maven et Tomcat a démarré sur une installation MySQL vierge et sur une copie v7. Sur Windows, la recette a réussi 27 tests Java isolés, 31 tests MySQL, trois tests Vitest et les parcours Playwright des quatre rôles. Elle a aussi vérifié les versions historiques des PV, le téléchargement privé, l’export CSV et la reprise SMTP. Docker Compose a démarré en conteneurs Linux, avec persistance des deux volumes après recréation. La [recette de migration](ARCHITECTURE_MIGRATION_REPORT.md) détaille les plateformes et limites. Les résultats ci-dessous documentent la référence WildFly.

**Clôture v7 · NO-GO.** La référence RC est sauvegardée dans `ab58ef4`. Le candidat v7 a réussi 27 tests Java isolés, 31 MySQL, trois frontend et le rejeu Playwright sur les quatre rôles. F7.4 a réussi les comparaisons HTTP/SQL sur deux filières. Le total atteint 78 PASS et 6 PARTIAL. Voir les preuves de migration et de régression dans le [rapport de préparation à la livraison](FINAL_RELEASE_REPORT.md).

**Vérification du RC précédent.** Les suites isolée et MySQL comptaient chacune 27 tests réussis. La preuve RG13 inter-instance avait porté le total à 77 PASS et 7 PARTIAL.

Ce relevé distingue les résultats vérifiés et les travaux restant à clôturer avant validation académique. Voir le [rapport Phase 6.1](PHASE_06_01_REPORT.md) et la [matrice des exigences](../design/REQUIREMENTS_TRACEABILITY.md).

| Porte de sortie | Résultat |
|---|---|
| 36 fonctionnalités et 48 règles traçables | 78 PASS et 6 PARTIAL. Chaque entrée a un résultat et une référence de vérification. |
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
