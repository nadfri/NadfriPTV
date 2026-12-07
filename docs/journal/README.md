# Journal en attente — une note par PR

Une PR ne modifie **jamais** `docs/PLAN.md` (sauf pour cocher une case de son étape) : deux PR ouvertes en même
temps qui touchent les mêmes lignes du plan (« Branche », « Reste », fin du journal) entrent toujours en conflit,
et chaque fusion oblige à rebaser toutes les autres.

À la place, chaque PR ajoute **un fichier à elle** dans ce dossier. Deux PR n'écrivent jamais le même fichier :
plus de conflit.

## Nom du fichier

`AAAA-MM-JJ-<branche>.md`, par exemple `2026-12-02-home-see-all.md`.

## Contenu

```markdown
Décision : une ou deux phrases en français, comme une ligne du « Journal des décisions ».

Reste + : ce qui s'ajoute à « Reste » (facultatif)
Reste − : ce qui en sort, parce que cette PR le règle (facultatif)
```

## Regroupement

Quand le dossier contient des notes **et qu'aucune autre PR n'est ouverte** (`gh pr list`), un agent ouvre une PR
`chore(plan): fold journal notes` qui :

1. ajoute chaque « Décision » au « Journal des décisions » de `docs/HISTORY.md`, dans l'ordre des dates ;
2. applique les « Reste + / − » aux retouches ouvertes de l'étape 11 de `docs/PLAN.md`, et déplace les étapes ou
   retouches terminées dans `docs/HISTORY.md` ;
3. met à jour « Dernière mise à jour », « État » et « Prochaine action » ;
4. supprime les notes regroupées (ce README reste).

Elle est la seule PR à écrire dans « Où en est le projet » et `docs/HISTORY.md` ; une note ajoutée entre-temps par une
autre PR ne la gêne pas (fichier différent), elle sera regroupée la fois suivante.
