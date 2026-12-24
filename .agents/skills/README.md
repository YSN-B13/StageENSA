# Skills Codex de StageENSA

Ces skills complètent le workflow [StageENSA Engineering](stageensa-engineering/SKILL.md) pour la conception, la revue et la vérification navigateur. Le périmètre autorisé et les exigences de [AGENTS.md](../../AGENTS.md) s'appliquent à chaque tâche. Depuis la racine du projet, `/skills` affiche les skills disponibles dans Codex. Le préfixe `$` permet de les invoquer par leur nom.

| Skill Codex | Source installée | Licence |
|---|---|---|
| `frontend-design` | [Anthropic, révision 719bc4d](https://github.com/anthropics/skills/tree/719bc4d770751e89b8937629f83a2f87bcdef070/skills/frontend-design) | [Apache 2.0](frontend-design/LICENSE.txt) |
| `ui-ux-pro-max` | [ui-ux-pro-max-cli 2.15.0](https://www.npmjs.com/package/ui-ux-pro-max-cli/v/2.15.0) | [MIT](ui-ux-pro-max/LICENSE) |
| `web-design-guidelines` | [Vercel, révision 18e8440](https://github.com/vercel-labs/agent-skills/tree/18e8440f8e9eebe072fe1617bf19af957e942a97/skills/web-design-guidelines) | MIT, [notice des règles intégrées](web-design-guidelines/references/LICENSE) |
| `vercel-react-best-practices` | [Vercel, révision 18e8440](https://github.com/vercel-labs/agent-skills/tree/18e8440f8e9eebe072fe1617bf19af957e942a97/skills/react-best-practices) | MIT, déclarée dans le [skill](vercel-react-best-practices/SKILL.md) et la [documentation amont](https://github.com/vercel-labs/agent-skills/blob/18e8440f8e9eebe072fe1617bf19af957e942a97/README.md#license) |
| `playwright` | [OpenAI, révision 49f948f](https://github.com/openai/skills/tree/49f948faa9258a0c61caceaf225e179651397431/skills/.curated/playwright) | [Apache 2.0](playwright/LICENSE.txt), [attribution](playwright/NOTICE.txt) |

Frontend Design et Playwright suivent l'installation des skills depuis les sources prévue par Codex. UI/UX Pro Max a été généré avec `uipro init --ai codex --offline` et seul le module demandé a été importé. Les deux skills Vercel ont été générés en mode copie avec `skills@1.12.2 add` pour l'agent `codex`, à partir de la source locale vérifiée.

UI/UX Pro Max requiert Python 3 pour la recherche dans ses données locales. Playwright utilise le wrapper Bash fourni et `npx` pour lancer `@playwright/cli`. Exécuter le wrapper depuis la racine du dépôt avec Git Bash sous Windows. Les exemples Playwright ont été adaptés à ce chemin de projet.
