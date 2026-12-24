# Système de design StageENSA

StageENSA adopte la présentation d’un dossier de suivi universitaire. Le bandeau vert situe l’utilisateur dans son espace et les échéances, dossiers ou mesures de placement portent le contenu de la page. La navigation met en avant les étapes du stage puis l’administration selon le rôle.

## Fondations

| Jeton | Valeur | Usage |
|---|---|---|
| `--forest` | `#123a30` | Navigation et accueil authentifié |
| `--accent` | `#c9e99a` | Repère de sélection et lien sur fond vert |
| `--green` | `#186147` | Actions principales et liens sur fonds clairs |
| `--ink` | `#172e28` | Titres et texte courant |
| `--canvas` | `#f2f6f3` | Fond des pages |
| `--surface` | `#ffffff` | Conteneurs, champs et dialogues |

Les jetons `--muted`, `--control-border`, `--focus` et les paires de couleurs sémantiques sont définis dans [style.css](frontend/src/style.css). Les statuts conservent leur libellé, y compris dans les listes et tableaux. Les graphiques affichent les valeurs à côté des barres et la couleur accompagne la mesure.

Segoe UI et les fontes système servent à l’interface. Les titres de page varient entre 2 et 3,2 rem, les titres de section entre 1,22 et 1,5 rem. Le corps et la saisie restent à 1 rem. Les nombres des indicateurs et des tableaux s’alignent en chiffres tabulaires. Les dates et nombres du tableau de bord utilisent la locale française marocaine et les horaires concernés sont présentés dans le fuseau de Casablanca.

L’échelle d’espacement suit des multiples de 4 px. Les gouttières s’adaptent entre 16 et 44 px. À partir de 1024 px, le menu latéral reste accessible au défilement. Sous ce seuil, le bandeau donne accès au menu repliable. Sous 768 px, les colonnes métier se succèdent. Les formulaires passent à une colonne sous 512 px. Les tables larges défilent dans une zone dédiée, accessible au clavier.

## Composants et états

| Élément | Utilisation |
|---|---|
| Bouton et lien d’action | Utiliser un bouton pour déclencher une opération et un lien pour naviguer. `.secondary` marque l’action complémentaire. Les contrôles visent une hauteur minimale de 44 px. |
| Champ | `Field` fournit un libellé natif et la saisie adaptée. Les sélecteurs et zones de texte conservent leurs éléments HTML natifs. |
| Carte et indicateur | `.card` délimite une section. `.indicator` relie une mesure à son module. Les listes de dossiers ont un lien individuel vers la fiche. |
| Tableau et pagination | `TableScroll` nomme la zone de défilement et `Paged` regroupe chargement, erreur, résultat vide et navigation. |
| Badge | `.badge` porte le statut en toutes lettres. Les classes sémantiques donnent une couleur aux états d’attente, de succès et de refus. |
| Dialogue | Utiliser `<dialog>` avec `showModal()`, un titre relié par `aria-labelledby` et un bouton d’annulation. Échap ferme le dialogue de refus. |
| Aide contextuelle | `.help-tip` et `<details>` exposent le texte au clic, au toucher et au clavier, comme pour le calcul du taux de placement. |
| Alerte et confirmation | `Feedback` emploie `role="alert"` pour une erreur et `role="status"` pour une confirmation. `useAction({ toast: true })` affiche une confirmation fermable, utilisée lors du marquage d’une notification. |
| Absence de résultats | `EmptyState` explique ce qui manque dans le contexte de la vue. |
| Chargement | `Loading` annonce l’opération, sans animation continue. Les mutations désactivent les actions concernées pendant le traitement. |

Les styles sont partagés via [style.css](frontend/src/style.css) et les primitives React via [ui.tsx](frontend/src/ui.tsx). Le lien d’évitement arrive avant le menu et la navigation interne place le focus sur le contenu. Les libellés importants restent visibles et les actions sont utilisables sans survol.
