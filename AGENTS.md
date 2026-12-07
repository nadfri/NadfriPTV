# AGENTS.md — NadfriPTV, lecteur IPTV pour Android TV

Référence pour tout agent (Claude, Codex, Cursor…) sur ce dépôt ; `CLAUDE.md` renvoie ici. À lire en entier avant de coder.

## Produit

**NadfriPTV** est un **lecteur** IPTV : il lit les playlists que l'utilisateur possède déjà (Xtream Codes, M3U,
fichier local). Aucun contenu fourni, **aucune publicité**, aucune limite payante. Cible : Android TV / Google TV /
Fire TV au D-pad, puis téléphone et tablette (même code métier). Interface en français d'abord, i18n dès le départ.

Ce que l'app ne fait pas : fournir, indexer ou recommander une source ; reprendre le nom, le code ou l'apparence
d'une autre app IPTV ; contourner une protection (DRM, licences).

## Documents

- `docs/PLAN.md` : état du projet, étapes et retouches ouvertes. **Point de départ de chaque session.**
- `docs/journal/` : une note par PR, en attente de regroupement. À lire avec le plan.
- `docs/HISTORY.md` : étapes faites et décisions passées, pour comprendre un choix ancien.
- `docs/SPEC-UX.md` : comportement de chaque écran ; `docs/design/` : maquette HTML
  (en ligne : https://claude.ai/artifact/Cfmr5SAorVZKBkwWzZc8nN, privée).

## Règles non négociables

1. **Architecture lisible** : pas de classe « Dieu », pas de logique métier dans les composables ni les Activities,
   pas de singleton statique caché.
2. **Tests** : toute logique métier arrive avec ses tests dans le même commit ; un bug corrigé = un test qui le reproduit d'abord.
3. **Rapide sur une vieille TV** : budget ci-dessous ; en cas de doute, mesurer (Macrobenchmark).
4. **Aucun défilement horizontal**, sauf la grille horaire du guide TV.
5. **Aucune pub, aucun tracker, aucune télémétrie** sans accord explicite de l'utilisateur.
6. **Identifiants de playlist** sur l'appareil seulement (chiffrés), jamais dans les logs.

## Pile

Kotlin 2.x, coroutines + Flow · Compose + `androidx.tv:tv-material` · Media3 / ExoPlayer · OkHttp +
kotlinx.serialization, **parsing en flux**, sans Retrofit · Room (FTS4) + Paging 3 · DataStore · secrets en AES-GCM,
clé Keystore (`CredentialStore`) · WorkManager + hilt-work · Navigation 3, routes `@Serializable` dans `app` ·
Coil 3 (taille de décodage toujours fixée) · Hilt · ktlint, detekt, Lint en erreur · Baseline Profiles, Macrobenchmark, R8.

`io.github.nadfri.nadfriptv`, `minSdk 24` (imposé par Compose), `targetSdk 37`, `compileSdk 37.2`, bytecode Java 17,
JDK d'Android Studio (`/Applications/Android Studio.app/Contents/jbr/Contents/Home`). Versions dans
`gradle/libs.versions.toml`.

## Architecture

Multi-module, flux unidirectionnel, dépendances vers le bas : `app` · `benchmark` ·
`core:` model, common, network, database, datastore, data, domain, player, designsystem, ui, testing ·
`feature:` onboarding, home, live, epg, movies, series, player, search, favorites, settings.

- Un `feature` ne dépend **jamais** d'un autre `feature` (code partagé dans `core:ui`) ; navigation dans `app`.
- Écran = `XxxScreen` (sans état) + `XxxRoute` + `XxxViewModel` exposant **un seul** `StateFlow<XxxUiState>` immuable.
- Room est la **source de vérité** : le réseau la remplit, l'UI la lit, tout marche hors ligne.
- `core:domain` : fonctions ou classes pures, sans Android, testées en JVM. `core:model` : aucune dépendance Android.
- Dispatchers injectés (jamais `Dispatchers.IO` en dur) ; ni `GlobalScope` ni `runBlocking` hors tests.
- Rien de coûteux à la création d'un objet injecté sur le fil principal (`OkHttpClient` via `dagger.Lazy`).
- Fichier > 300 lignes ou fonction > 40 lignes = signal de découpage.
- Composants du système de design préfixés **`Np`** ; les écrans n'utilisent jamais `Card`, `Button`… directement.
- Un module applique un plugin de convention de `build-logic/` (`nadfriptv.android.feature`, `.room`, `.hilt`,
  `.quality`, `.coverage`…), jamais sa propre config Android ou Kotlin.

## Performance

Budget (vieille box Android TV, 1,5 à 2 Go de RAM ; mesures réelles sur la Wanbo X7 Pro Max) : démarrage à froid
≤ 1,5 s · défilement 60 i/s, 0 image > 32 ms en P95 · zapping ≤ 1 s jusqu'à la première image · tas Java ≤ 180 Mo ·
import de 50 000 entrées sans gel (lots en arrière-plan).

- Jamais de disque ni de réseau sur le fil principal (StrictMode en debug).
- Listes `Lazy…` avec `key` stable et `contentType` ; Paging 3 au-delà de quelques centaines d'éléments.
- États stables (`@Immutable`, collections immuables), lambdas mémorisées, pas de lecture d'état inutile.
- Images à taille cible (affiche ≈ 240 × 360 px) ; animations de focus légères, « animations réduites » respecté.
- Mesurer sur le build `benchmark` (R8), jamais en debug (≈ 8 fois plus lent). Baseline Profile régénéré quand une
  étape touche au démarrage ou aux écrans principaux.

## Économie de contexte

- Lire des extraits, pas des fichiers entiers : `grep -n` pour situer, puis seulement la plage utile
  (`sed -n 'a,bp'` ou lecture avec offset). Toujours limiter les recherches (`| head`, chemins précis).
- Exploration de départ (« où est géré X dans les écrans ? ») : la confier à un sous-agent bon marché qui ne
  renvoie qu'un résumé avec fichiers et lignes. Pour Claude Code : agent `Explore` avec `model: haiku`.
- Une session par PR : ouvrir une nouvelle session pour la tâche suivante plutôt que d'enchaîner.

## Tests

JUnit, Turbine, Truth / AssertK, **fakes plutôt que mocks** ; Room en mémoire et Compose UI Test sous Robolectric ;
Macrobenchmark pour démarrage, défilement, zapping. Couverture ≥ 80 % (Kover) sur `core:domain`, le parsing et les
ViewModels. Données de test anonymisées dans `core/testing`.

Avant chaque commit : `./gradlew ktlintCheck detekt lint testDebugUnitTest`.

## Conventions

- Code, identifiants et commits en **anglais** ; textes de l'interface en **français** dans `strings.xml`.
- Commits courts, au présent, un sujet chacun (`feat(live): merge quality variants into one category`).
  `main` stable, une branche par étape (`step-09-search`…).
- **Documents partagés sans conflit** : une PR n'écrit jamais dans « Où en est le projet » ni dans `docs/HISTORY.md` ;
  elle ajoute sa note `docs/journal/AAAA-MM-JJ-<branche>.md` et peut cocher les cases de son étape. Regroupement par
  une PR `chore(plan)` quand aucune autre n'est ouverte (`docs/journal/README.md`).
- Aucun secret, identifiant de playlist ou URL de fournisseur réel dans le dépôt ni les tests.
- Pas de dépendance sans justification (taille de l'APK, vieilles TV). Toute dépendance, plugin ou action ajouté prend
  la **dernière version stable vérifiée en ligne**, jamais de mémoire. Une PR Dependabot dont la CI échoue est adaptée
  sur sa branche ou fermée, raison notée dans le journal.
