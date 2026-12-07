# AGENTS.md — NadfriPTV, lecteur IPTV pour Android TV

Ce fichier est la référence pour tout agent (Claude, Codex, Cursor…) qui travaille sur ce dépôt.
Le lire en entier avant de coder. `CLAUDE.md` renvoie ici.

## Le produit en une phrase

**NadfriPTV** est un **lecteur** IPTV pour Android TV, puis téléphone : il lit les playlists
que l'utilisateur possède déjà (Xtream Codes, M3U, fichier local). Il ne fournit **aucun contenu**,
n'a **aucune publicité** et aucune limite payante.

- Cible 1 : **Android TV / Google TV / Fire TV**, navigation 100 % télécommande (D-pad).
- Cible 2 (plus tard) : téléphone et tablette, même code métier.
- Langue de l'interface : français d'abord, i18n prévue dès le départ (aucun texte en dur).

## Documents à lire

| Fichier | Contenu |
|---|---|
| `docs/PLAN.md` | Plan de réalisation par étapes, avec critères de fin. **Point de départ de chaque session.** |
| `docs/HISTORY.md` | Étapes terminées et journal des décisions passées. À lire pour comprendre un choix ancien. |
| `docs/journal/` | Une note par PR (décision, « Reste »), en attente de regroupement dans le plan. À lire avec lui. |
| `docs/SPEC-UX.md` | Règles d'ergonomie et comportement de chaque écran, issus de la maquette validée. |
| `docs/design/` | Sources HTML de la maquette (un fichier par écran), référence visuelle. |
| Maquette en ligne | https://claude.ai/artifact/Cfmr5SAorVZKBkwWzZc8nN (privée, propriétaire seulement) |

## Règles non négociables

1. **Architecture moderne et lisible.** Pas de code spaghetti : pas de classe « Dieu », pas de logique
   métier dans les composables ni dans les Activities, pas de singletons statiques cachés.
2. **Tests obligatoires.** Toute logique métier arrive avec ses tests dans le même commit.
   Un bug corrigé = un test qui le reproduit d'abord.
3. **Rapide sur une vieille TV.** Chaque fonctionnalité respecte le budget de performance ci-dessous.
   En cas de doute, mesurer (Macrobenchmark) plutôt que supposer.
4. **Aucun défilement horizontal dans l'interface** (règle produit). Grilles et listes verticales
   uniquement. Seule exception assumée : la grille horaire du guide TV (◀ ▶ dans le temps).
5. **Aucune pub, aucun tracker, aucune télémétrie** sans accord explicite de l'utilisateur.
6. **Les identifiants de playlist restent sur l'appareil** (stockage chiffré), jamais dans les logs.

## Pile technique

| Besoin | Choix | Pourquoi |
|---|---|---|
| Langage | Kotlin 2.x, coroutines + Flow | Standard Android |
| UI | Jetpack Compose + `androidx.tv:tv-material` | Focus D-pad natif, composants TV |
| Lecture vidéo | AndroidX **Media3 / ExoPlayer** (+ extension FFmpeg si besoin de codecs audio) | HLS, TS, MPEG-DASH, pistes audio/sous-titres, vitesse |
| Réseau | OkHttp + kotlinx.serialization (**parsing en flux**, jamais tout en mémoire), sans Retrofit | Catalogues Xtream de plusieurs dizaines de Mo |
| Base locale | Room (FTS4 pour la recherche) + Paging 3 | Catalogue hors ligne, grilles paginées |
| Préférences | DataStore (Proto ou Preferences) | Remplace SharedPreferences |
| Secrets | AES-GCM, clé dans l'Android Keystore, stocké via DataStore (`CredentialStore`) | Identifiants Xtream et liens M3U |
| Tâches de fond | WorkManager (+ `androidx.hilt:hilt-work`) | Mise à jour du catalogue et du guide TV |
| Navigation | Navigation 3 (`androidx.navigation3`), routes `@Serializable` dans `app` | Pile d'écrans simple, typée |
| Images | Coil 3, taille de décodage toujours fixée | Mémoire limitée des TV |
| Injection | Hilt | Standard, compatible tests |
| Qualité | ktlint + detekt, Android Lint en erreur | Style et règles appliqués en CI |
| Perf | Baseline Profiles + Macrobenchmark, R8 complet | Démarrage et défilement |

- Identifiant d'application : `io.github.nadfri.nadfriptv` (définitif dès la première publication).
- `minSdk 24` (Android 7) : minimum imposé par Compose 1.13 ; Android 5 et 6 ne sont plus possibles.
  `targetSdk 37`, `compileSdk 37.2` (Compose exige la plateforme 37.1 ou plus).
- JDK : celui d'Android Studio (`/Applications/Android Studio.app/Contents/jbr/Contents/Home`) ; bytecode cible Java 17.
- Gestion des dépendances : **version catalog** `gradle/libs.versions.toml`, plugins de convention dans `build-logic/`.

## Architecture

Découpage **multi-module**, flux de données unidirectionnel (UDF), dépendances vers le bas uniquement.

```
app/                      point d'entrée, navigation, injection
build-logic/              plugins Gradle de convention (android-library, compose, feature, test)
core/
  model/                  modèles purs Kotlin (Channel, Movie, Series, Episode, EpgProgram…) — aucune dépendance Android
  common/                 utilitaires (Result, dispatchers injectés, normalisation de texte)
  network/                clients Xtream et M3U, parsing en flux
  database/               Room : entités, DAO, FTS, migrations
  datastore/              préférences utilisateur
  data/                   repositories (source de vérité = base locale)
  domain/                 cas d'usage purs et testables (regroupement qualités, nouveaux épisodes, reprise…)
  player/                 enveloppe Media3, lecteurs externes, mémorisation position/vitesse
  designsystem/           thème, couleurs, typo, composants TV focusables
  testing/                fakes, données de test, règles JUnit communes
feature/
  onboarding/  home/  live/  epg/  movies/  series/  player/  search/  favorites/  settings/
benchmark/                Macrobenchmark + génération de Baseline Profile
```

Règles d'architecture :
- Un module `feature` ne dépend **jamais** d'un autre module `feature`. Navigation par routes typées dans `app`.
- Chaque écran = `XxxScreen` (composable sans état) + `XxxRoute` (branche le ViewModel) + `XxxViewModel`
  qui expose **un seul** `StateFlow<XxxUiState>` immuable et reçoit des événements.
- La base Room est la **source de vérité** : le réseau la remplit, l'UI la lit. L'interface fonctionne hors ligne.
- Les cas d'usage de `core:domain` sont des fonctions pures ou des classes sans dépendance Android → tests JVM rapides.
- Dispatchers injectés (jamais `Dispatchers.IO` en dur), pour des tests déterministes.
- Pas de `GlobalScope`, pas de `runBlocking` hors tests.
- Rien de coûteux à la création d'un objet injecté sur le fil principal (ex. `OkHttpClient` via `dagger.Lazy`).
- Mesures de performance sur le build `benchmark` (R8), jamais sur le build debug (≈ 8 fois plus lent).
- Fichier > 300 lignes ou fonction > 40 lignes = signal de découpage.
- Composants du système de design préfixés **`Np`** (`NpTheme`, `NpCard`, `NpButton`…), pour ne jamais les confondre
  avec ceux de Material / TV Material. Les écrans n'utilisent que des composants `Np`, jamais `Card` ou `Button` directement.
- Plugins de convention Gradle : `nadfriptv.android.application`, `nadfriptv.android.library`, `nadfriptv.android.compose`,
  `nadfriptv.android.feature`, `nadfriptv.android.room`, `nadfriptv.jvm.library`, `nadfriptv.hilt`, `nadfriptv.quality`,
  `nadfriptv.coverage` (Kover, plancher 80 %).
  Un module n'écrit jamais lui-même sa config Android ou Kotlin : il applique un plugin de convention.

## Budget de performance (appareil de référence : box Android TV 9, 1,5 à 2 Go de RAM, SoC Amlogic S905X)

| Mesure | Budget |
|---|---|
| Démarrage à froid jusqu'au premier écran utilisable | ≤ 1,5 s (mesuré par Macrobenchmark) |
| Défilement des grilles et listes | 60 i/s, 0 image > 32 ms en P95 |
| Zapping d'une chaîne à l'autre | ≤ 1 s jusqu'à la première image (réseau correct) |
| Mémoire en navigation | ≤ 180 Mo de tas Java |
| Import d'un catalogue de 50 000 entrées | sans gel de l'UI, insertion par lots en arrière-plan |

Pratiques imposées :
- Jamais de travail disque ou réseau sur le thread principal (StrictMode activé en debug).
- Listes : `LazyVerticalGrid` / `LazyColumn` avec `key` stable et `contentType`. Paging 3 au-delà de quelques centaines d'éléments.
- Compose : états stables (`@Immutable`, collections immuables), lambdas mémorisées, pas de lecture d'état inutile → recompositions vérifiées avec le Layout Inspector.
- Images : toujours une taille cible (affiche ~ 240 × 360 px), cache disque, pas d'animation coûteuse.
- Animations de focus légères (échelle + anneau) ; option « animations réduites » respectée.
- Baseline Profile régénéré à chaque étape qui touche au démarrage ou aux écrans principaux.

## Tests

| Niveau | Outils | Quoi |
|---|---|---|
| Unitaires JVM | JUnit 5 (ou 4), Turbine, Truth/AssertK, **fakes** plutôt que mocks | Cas d'usage, parsing M3U/Xtream, ViewModels, normalisation |
| Base de données | Room en mémoire (Robolectric) | DAO, FTS, migrations |
| UI | Compose UI Test (+ Robolectric) | Navigation au D-pad, focus, états d'écran |
| Performance | Macrobenchmark sur appareil réel ou émulateur TV | Démarrage, défilement, zapping |

- Couverture visée : ≥ 80 % sur `core:domain`, `core:network` (parsing) et les ViewModels.
- Jeux de données de test dans `core/testing` (M3U et réponses Xtream réalistes, anonymisés).
- Commande de vérification avant chaque commit : `./gradlew ktlintCheck detekt lint testDebugUnitTest`.

## Conventions

- Code, identifiants et commits en **anglais** ; textes de l'interface en **français** dans `strings.xml` (traduisibles).
- Commits courts, au présent, un sujet par commit (`feat(live): merge quality variants into one category`).
- Branches : `main` stable, une branche par étape du plan (`step-02-data-layer`…).
- **Pas de conflit entre PR sur les documents partagés.** Une PR n'écrit jamais dans « Où en est le projet » ni
  dans `docs/HISTORY.md` (ni une autre liste commune où chaque PR ajouterait sa ligne
  au même endroit) : elle ajoute sa propre note `docs/journal/AAAA-MM-JJ-<branche>.md`. Les notes sont regroupées
  dans le plan par une PR `chore(plan)` à part, ouverte quand aucune autre PR n'est en cours
  (règles dans `docs/journal/README.md`). Cocher une case de son étape reste permis : chaque étape a ses lignes.
- Aucun secret, identifiant de playlist ou URL de fournisseur réel dans le dépôt ni dans les tests.
- Pas de dépendance ajoutée sans justification (taille de l'APK et performance sur vieilles TV).
- **Versions toujours récentes** : toute dépendance, plugin Gradle ou action GitHub ajoutée prend la **dernière version
  stable, vérifiée en ligne** au moment de l'ajout (Maven, Gradle Plugin Portal, page des releases GitHub),
  jamais une version écrite de mémoire. Dependabot ouvre ensuite une PR par semaine pour les mises à jour.
- Une PR Dependabot dont la CI échoue (souvent une version majeure) n'est pas fusionnée : un agent l'adapte
  sur sa branche ou la ferme en notant la raison dans le journal du plan.

## Ce que l'app ne fait pas

- Ne fournit, n'indexe et ne recommande aucune source de contenu.
- Ne reprend ni le nom, ni le code, ni l'apparence d'une autre application IPTV existante.
- Ne contourne aucune protection (DRM, licences).
