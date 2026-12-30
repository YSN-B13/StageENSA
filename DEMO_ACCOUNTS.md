# Comptes fictifs de démonstration — StageENSA 1.0.0

Ces comptes sont créés par le [chargement du jeu fictif](README.md#4-données-de-démonstration-reproductibles) sur une base de démonstration dédiée. Leur mot de passe fictif commun est `StageENSA-Fictif-2027!`.

| Identifiant fictif | Profil | Scénario |
|---|---|---|
| `coord.iid@example.test` | Amina El Karti, coordination IID | Comparer le placement IID entre l’année active et l’année archivée. |
| `coord.gi@example.test` | Jalal Bennani, coordination GI | Consulter les conventions GI en attente et les offres communes. |
| `etudiant.07@example.test` | Nour El Fadili, IID | PFE en fin de stage avec soutenance programmée et rapports commentés. |
| `etudiant.11@example.test` | Ghita El Harrak, IID | Stage en cours avec retard de rapport et notification associée. |
| `etudiant.15@example.test` | Hajar Belkacem, IID | Candidature acceptée à confirmer. |
| `etudiant.27@example.test` | Rania Benchekroun, GI | PFE en fin de stage avec soutenance programmée. |
| `etudiant.32@example.test` | Ismaïl Rahmani, GI | Convention préparée par l’entreprise et conservée en brouillon. |
| `etudiant.36@example.test` | Reda Naciri, GI | Entretien à venir et candidatures en cours. |
| `enseignant.01@example.test` | Souad El Hariri, IID | Consulter les rapports d’encadrement et un prochain jury. |
| `enseignant.06@example.test` | Nadia El Yacoubi, GI | Consulter les rapports d’encadrement et un prochain jury. |
| `entreprise.05@example.test` | Argan Boucle Énergie, Agadir | Suivre une offre PFE avec des candidatures confirmées. |
| `entreprise.09@example.test` | Safranis Agro Systèmes, Meknès | Suivre le recrutement et les stages de la filière GI. |
| `entreprise.14@example.test` | Bab Ocean Studio, Essaouira | Consulter le motif du refus de validation. |
| `entreprise.15@example.test` | Sebou Services Cartographiques, Kénitra | Consulter le compte en attente de validation. |

## Scénarios de recette 8.3

- Coordinateurs fictifs `coord.iid@example.test` et `coord.gi@example.test` pour comparer l’examen des demandes et les tableaux de bord par filière.
- Étudiants fictifs `etudiant.07@example.test` et `etudiant.27@example.test` pour vérifier l’accès aux offres approuvées dans la bonne filière.
- Entreprise fictive `entreprise.05@example.test` pour soumettre une offre commune.
- Étudiant fictif `etudiant.12@example.test`, entreprise fictive `entreprise.08@example.test` et coordinateur IID pour l’approbation de la convention 14 sur une installation neuve du seed. Affecter un encadrant avant la dernière approbation.
- Étudiant fictif `etudiant.31@example.test`, entreprise fictive `entreprise.12@example.test` et coordinateur GI pour consulter la convention 19 sur le seed. Préparer deux copies du jeu de démonstration pour rejouer séparément le dépôt manuel et le circuit électronique.

Les inscriptions créées pendant la recette, la filière QA83 et ses coordinateurs appartiennent aux copies de test. La démonstration IID et GI utilise les comptes du tableau.
