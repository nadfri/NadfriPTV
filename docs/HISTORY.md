# Historique — NadfriPTV

Étapes terminées et décisions passées, sorties de `docs/PLAN.md` pour l'alléger. On n'y lit que pour comprendre
pourquoi quelque chose est fait ainsi. Les nouvelles décisions y arrivent par la PR de regroupement
(`docs/journal/README.md`).

## Étape 0 — Cadrage (fait)

- [x] Maquette UI/UX TV validée (24 écrans et composants) → `docs/design/`, `docs/SPEC-UX.md`
- [x] Règles d'architecture, de test et de performance → `AGENTS.md`
- [x] Dépôt git initialisé

## Étape 1 — Squelette du projet (`step-01-skeleton`)

Objectif : un projet multi-module qui compile, se lance sur Android TV et affiche un écran provisoire,
avec toute l'outillage qualité branché dès le départ. (La barre de navigation arrive à l'étape 2.)

- [x] Wrapper Gradle 9.9.3, `settings.gradle.kts`, version catalog `gradle/libs.versions.toml`
- [x] `build-logic/` : plugins `nadfriptv.android.application`, `.android.library`, `.android.compose`,
      `.android.feature`, `.jvm.library`, `.hilt`, `.quality` (SDK centralisés dans `AndroidSdk.kt`)
- [x] Modules créés selon l'arborescence d'`AGENTS.md` (`core:*`, `feature:*`, `benchmark`), vides sauf
      `core:designsystem` (couleurs + `NpTheme` minimal) et `app`
- [x] `app` : manifeste TV (`LEANBACK_LAUNCHER`, bannière, `touchscreen required=false`, aucune sauvegarde cloud),
      Hilt, StrictMode en debug, R8 + réduction des ressources en release, type de build `benchmark`
- [x] ktlint, detekt 2 (`config/detekt/detekt.yml`), Lint `warningsAsErrors`
- [x] Règle « un `feature` ne dépend pas d'un autre `feature` » : erreur de build, vérifiée à la main
- [x] Test Compose + Robolectric de l'écran provisoire (preuve que la chaîne de tests UI fonctionne)
- [x] CI GitHub Actions écrite (`.github/workflows/ci.yml`), lancée sur la PR 1
- [x] Module `benchmark` avec `StartupBenchmark` (démarrage à froid) — compile, **pas encore exécuté**
- [x] Installation vérifiée sur l'émulateur Android TV `NadfriTV_API31` (Android 12, API 31) : l'app apparaît dans le lanceur TV et s'ouvre.
      Les images TV API 24 à 30 n'existent pas pour Mac Apple Silicon : API 24 sera testée sur une vraie box.
- [x] Démarrage à froid mesuré (build `benchmark`, voir Mesures ci-dessous)
- [x] CI verte sur GitHub (PR 1, 4 min) et fusion dans `main`

**Critères de fin** : tous remplis ✅ — étape 1 terminée le 2026-11-29.

Mesures (2026-11-29, émulateur Android TV API 31 sur Mac, `StartupBenchmark`, 5 itérations, temps jusqu'au premier affichage) :

| Mode | Min | Médiane | Max |
|---|---|---|---|
| Sans compilation | 186 ms | 330 ms | 419 ms |
| Compilation partielle | 281 ms | 306 ms | 371 ms |

Budget : ≤ 1 500 ms. Chiffres d'émulateur sur un Mac puissant, à refaire sur la box de référence.

## Étape 2 — Système de design TV (`step-02-designsystem`)

Tout est dans `core/designsystem` ; démo dans `app/src/debug/.../catalog` (lanceur TV « Catalogue Np », debug seulement).

- [x] `NpTheme(settings)` : couleurs, typographie (Space Grotesk titres, Inter texte, embarquées dans `res/font`,
      licences dans `docs/licenses/`), `NpDimens` (marges 48 × 27 dp, espacements, formes)
- [x] 8 thèmes (`NpThemeId`) + couleur d'accent personnalisée + contraste élevé (`npColors`, contraste WCAG testé
      pour chaque thème)
- [x] Composants : `NpButton`, `NpPill`, `NpCard` (affiche, pastille, barre de reprise), `NpChannelRow`, `NpRadioRow`,
      `NpSwitch` (ligne entière focusable), `NpNavRail` + `NpNavigationScaffold`, icônes `NpIcons`
- [x] Focus unique : zoom 1,06 + anneau d'accent dessiné à l'extérieur (`npFocusRing`), sans décaler le texte voisin.
      Les lignes pleine largeur (chaînes, réglages) ne zooment pas : fond éclairci + anneau
- [x] `npClickable` : focusable partout, OK / Entrée déclenche au relâchement, jamais sur l'appui qui a ouvert l'écran
- [x] Option « animations réduites » (`NpThemeSettings.reducedMotion`) : plus de zoom ni d'animation
- [x] Écran de démonstration (debug) : vérifié à la télécommande sur l'émulateur TV, captures dans `docs/screenshots/`

**Critères de fin** : tests de focus D-pad sur chaque composant ✅ (Robolectric, rendu natif) ; captures comparées
à la maquette ✅ ; aucun texte en dur ✅ ; CI verte ⏳.

Reste pour plus tard : brancher les préférences de thème sur DataStore (étape 10) ; images réelles des affiches (étape 7).

## Étape 3 — Couche données (`step-03-data-layer`)

Le cœur du projet. Tout en JVM pur sauf Room.

- [x] `core:model` : `Playlist`, `PlaylistConnection` (secrets masqués dans `toString`), `Category`, `Channel`, `Movie`,
      `MovieDetails`, `Series`, `Season`, `Episode`, `EpgProgram`, `PlaybackPosition`, `Quality`, `UserPreferences`
- [x] `core:network` : `XtreamClient` (`player_api.php` : authentification, catégories, `get_live_streams`,
      `get_vod_streams`, `get_vod_info`, `get_series`, `get_series_info`, `get_short_epg`) ; URL `xmltv.php` construite
      (`XtreamUrls.xmltv`), sa lecture viendra avec le guide (étape 6)
- [x] Parseur M3U / M3U8 en flux ligne à ligne (`M3uParser`, `ExtInfParser`) + tri direct / film / épisode (`M3uClassifier`)
- [x] Parsing JSON en flux (`Json.decodeToSequence`), émis par lots de 500 ; champs Xtream tolérants (`12`, `"12"`, `""`, `[]`)
- [x] `core:database` : entités, DAO, index, tables FTS4 (`unicode61`, sans accents), une transaction par lot de 500,
      schéma exporté dans `core/database/schemas/`
- [x] **Synchronisation rapide** (`core:data/sync`) :
      - appels Xtream **en parallèle** (chaînes, films, séries en même temps), gzip géré par OkHttp ;
      - JSON lu **en flux** et inséré au fil de l'eau ;
      - **mise à jour différentielle** (`CatalogDiffer`) : seuls les ajouts, changements et suppressions sont écrits,
        les identifiants de lignes restent stables (favoris et reprises survivent à une mise à jour) ;
      - suppressions faites seulement si toute la source a été lue (un téléchargement coupé ne vide rien) ;
      - premier import : table FTS **construite en une fois à la fin** ; les index SQL restent en place (mesuré, voir
        ci-dessous : inutile de les recréer) ;
      - fiches et épisodes Xtream chargés **à la demande** (`CatalogSyncer.syncEpisodes`, `PlaybackRepository.movieDetails`).
- [x] `core:datastore` : préférences (`UserPreferencesDataSource`, valeurs par défaut de SPEC-UX § 7)
- [x] Stockage chiffré des identifiants (`CredentialStore` : AES-256-GCM, clé dans l'Android Keystore, fichier à part)
- [x] `core:data` : `PlaylistRepository`, `CatalogRepository` (lecture + recherche), `PlaybackRepository`, `CatalogSyncer`
- [x] Jeux de données de test anonymisés dans `core:testing` (`testdata/`, `CatalogGenerator` jusqu'à 50 000 entrées)

**Critères de fin** : parseur M3U testé sur les cas tordus (BOM, CRLF, CR seul, guillemets simples, virgules, titre
absent, page HTML) ✅ ; Xtream testé sur réponses enregistrées et serveur factice ✅ ; import de 50 000 entrées mesuré ✅ ;
DAO testés sur Room en mémoire ✅ ; migrations : aucune en v1, le test viendra avec la v2 (schéma déjà exporté) ; CI verte ⏳.

**Mesures** (`LargeImportTest`, Robolectric sur Mac M-series ; à refaire sur une vraie box) :

| Cas | Durée | Tas max. pendant le test |
|---|---|---|
| Premier import, 50 000 entrées (30 000 chaînes, 15 000 films, 5 000 séries) | 1,5 s | 167 Mo* |
| Nouvelle synchro sans changement | 0,08 s | 138 Mo* |

\* Inclut les ~10 Mo de JSON factice gardés en mémoire par le test et le serveur factice, et Robolectric lui-même :
pas représentatif de l'app. La mémoire réelle sera mesurée sur l'émulateur TV à l'étape 5.

Reste pour plus tard : `Paging 3` sur les grandes listes (étape 6, avec les écrans) ; cache des fiches films (étape 7) ;
lecture du guide XMLTV (étape 6) ; interfaces + fakes des repositories pour les tests de ViewModels (étape 5).

## Étape 4 — Logique métier (`step-04-domain`)

Cas d'usage purs dans `core:domain`, testés à ≥ 80 %.

- [x] **Regroupement des qualités** : retirer les marqueurs (`SD`, `HD`, `FHD`, `UHD`, `4K`, `HEVC`, `H265`, `|FR|`, `FR:`…)
      des noms de catégories et de chaînes, normaliser (accents, casse, espaces), fusionner les variantes.
      Lecture : qualité préférée, sinon la meilleure disponible.
- [x] **Nouveaux épisodes** : comparer les épisodes connus et reçus d'une série suivie, produire la pastille
      (règles exactes dans `SPEC-UX.md` § Pastilles), expiration 14 jours, effacement au lancement de l'épisode
- [x] **Reprise** : position enregistrée par contenu, seuil « vu » à 95 %, pas de reprise sous 30 s
- [x] **Vitesse mémorisée** par série et par film
- [x] **Langues par défaut** : piste audio = langue de l'app si disponible ; sous-titres français activés
      si l'audio n'est pas en français
- [x] **Épisode suivant** : calcul à travers les saisons
- [x] **Tri « dernier accès »** et historique
- [x] Catégories : renommer, masquer, réordonner (persisté)

**Critères de fin** : chaque règle de `SPEC-UX.md` a au moins un test qui la nomme ; couverture ≥ 80 % mesurée (Kover).

**Fait** : tests nommés « spec 3/4/5/8 - … » ; Kover : 100 % des lignes, 91 % des branches de `core:domain`.
Les règles d'interface pure (focus, défilement, écrans) seront testées avec leurs écrans aux étapes 5 à 10.

## Étape 5 — Connexion et synchronisation (`step-05-onboarding`)

- [x] Écrans 01 Connexion (Xtream / lien M3U / fichier local) et 02 Synchronisation (progression par type de contenu)
- [x] Synchronisation dans un `CoroutineWorker` (WorkManager), progression exposée en Flow
- [x] Ordre de priorité : chaînes d'abord, puis films et séries (appels Xtream désormais **à la suite**) ;
      l'app reste utilisable sur l'ancien catalogue pendant la mise à jour (chaque lot dans sa transaction).
      Guide TV : tâche séparée, reportée à l'étape 6 avec l'écran Guide.
- [x] Planification selon la fréquence choisie (démarrage, 1 j, 3 j, 7 j, manuel) ; synchro au démarrage si la
      dernière est en retard ; réseau requis sauf fichier local. Guide TV quotidien : étape 6.
- [x] Gestion d'erreurs : identifiants faux, compte expiré, serveur injoignable, erreur serveur, adresse invalide,
      réponse qui n'est pas une playlist, fichier illisible. La source est vérifiée **avant** d'enregistrer la playlist.
- Reportés : panneau « saisir depuis le téléphone » (QR) de la maquette, champ facultatif d'URL du guide (EPG).

**Critères de fin** : tests des ViewModels (Turbine) ✅ ; test WorkManager (`work-testing`) ✅ ;
durée de la première synchro mesurée ✅. **Reportés à l'étape 6** : fluidité pendant l'import vérifiée par
Macrobenchmark (l'émulateur montre des images lentes, voir ci-dessous), et mise à jour sans changement mesurée
sur l'appareil (le bouton « Mettre à jour » arrive avec l'Accueil ; 0,08 s mesuré sous Robolectric à l'étape 3).

**Mesures** (2026-11-29, émulateur Android TV API 31 sur Mac, serveur factice local, 10 000 chaînes + 25 000 films
+ 15 000 séries, 40 catégories chacun ; build `benchmark` optimisé R8 ; à refaire sur une vraie box) :

| Mesure | Résultat |
|---|---|
| Synchro complète (tâche WorkManager) | 6,6 à 14 s selon les essais (5 essais) |
| Direct utilisable après « Se connecter » | 5 à 10 s |
| Tas Java pendant et après la synchro | 14 à 22 Mo (budget 180 Mo) |
| Images pendant la synchro (`gfxinfo`) | médiane 20–29 ms, P95 73–97 ms ; 0 échéance manquée selon le compteur moderne ; au repos : 5–6 ms |
| Build debug, pour comparaison | synchro ≈ 56 s : ne jamais mesurer les performances sur le build debug |

Les images lentes pendant la synchro viennent de la concurrence pour le processeur (pas du ramasse-miettes : un seul
GC pendant la synchro). Piste si la vraie box confirme : threads de synchro en priorité basse.

## Étape 6 — Accueil, TV en direct, guide (`step-06-browse`)

- [x] 03 Accueil : Reprendre et ajouts récents, en rangées courtes (6 affiches, 7 reprises) dans une liste verticale.
      « Séries avec nouveaux épisodes » reportée à l'étape 7 (il faut d'abord charger les épisodes des séries suivies).
- [x] Accueil, demande du propriétaire (décidé le 2026-11-30, SPEC-UX § 9) : rangées **Nouveautés** (films par
      date d'ajout, séries par dernière mise à jour) et **Les mieux notés** (note Xtream sur 10). Aucune audience
      n'existe chez les fournisseurs : « les plus regardés » = les mieux notés. Nombre d'éléments par rangée : non
      tranché, le propriétaire jugera à l'usage.
- [x] Reprises de l'étape 5 : synchro du guide TV (XMLTV du fournisseur, tâche séparée, quotidienne) ; mise à jour
      sans changement mesurée via le bouton « Mettre à jour ». Fluidité **pendant** l'import : non mesurée par
      Macrobenchmark (les parcours le permettent désormais), à faire à l'étape 11.
- [x] 04 TV en direct : catégories à gauche, chaînes en liste, aperçu, programme en cours et suivant.
      Vidéo dans l'aperçu : étape 8.
- [x] 05 Guide TV : grille horaire (seul défilement horizontal autorisé), fenêtre de 3 h qui avance par demi-heure,
      3 jours. Requête par fenêtre horaire et par chaînes affichées (pas de Paging : quelques centaines de cases).
- [ ] Zapping haut/bas en plein écran : **reporté à l'étape 8** (il faut le lecteur).
- Reportés : guide d'une playlist M3U (`url-tvg`), retour du focus sur l'élément quitté en revenant sur un écran,
  nombre de chaînes par catégorie dans la colonne de gauche.

**Critères de fin** : tests de navigation au D-pad ✅ ; Macrobenchmark de défilement sur la liste des chaînes
(0 image > 32 ms en P95) ✅ ; Baseline Profile régénéré ✅ (2026-12-01, émulateur téléphone API 37 en paysage : la collecte exige API 33+
ou `adb root`, l'émulateur TV de référence est en API 31).

**Mesures** (2026-11-30, émulateur Android TV API 31 sur Mac, serveur factice : 10 000 chaînes en 4 qualités,
25 000 films, 15 000 séries, guide de 3 jours ; build `benchmark` optimisé R8 ; à refaire sur une vraie box) :

| Mesure | Résultat |
|---|---|
| Défilement de la liste des chaînes (40 × ▼, 5 essais, `FrameTimingMetric`) | temps CPU par image : médiane 7,3 ms, P95 19,6 ms, P99 25 ms (373 images) ; dépassement d'échéance P95 3,4 ms |
| Même mesure, compilation partielle (sans profil disponible) | médiane 7,5 ms, P95 19,4 ms, P99 23 ms |
| Mise à jour sans changement (« Mettre à jour ») | 4,4 à 4,6 s |
| Synchro du guide (≈ 160 000 programmes, 2 500 chaînes) | 1,1 s |
| Tas Java en navigation | ≈ 11 Mo (budget 180 Mo) |
| Démarrage à froid (`am start`, TotalTime) | 252 ms |

## Étape 7 — Films et séries (`step-07-vod`)

- [x] 06 Films : catégories à gauche, grille paginée d'affiches (Paging 3 + Coil, décodage 240 × 360)
- [x] Films et séries : badge de note sur 10 sur chaque affiche ; tri **Plus récents** (défaut), **Mieux notés**,
      **A → Z** (SPEC-UX § 9), index SQL adaptés pour paginer chaque tri sans lenteur
- [x] 07 Fiche film, 08 Fiche série (saisons en colonne verticale plutôt qu'en onglets : pas de défilement horizontal
      avec beaucoup de saisons ; épisodes, reprise). **Reporté** : pastilles « nouveau » et point sur la saison.
- [x] Fiches enrichies par les infos du fournisseur. **Reporté** : TMDB, bande-annonce, « Lire avec… ».
- [x] Favoris et « Ma liste » (14) : favoris + historique, filtres Tout / Chaînes / Films / Séries.
      **Reporté** : filtre Nouveautés, « Effacer l'historique », ajout d'une chaîne aux favoris depuis le Direct.

Mesures (émulateur API 31, Mac saturé en mémoire pendant la mesure, build `benchmark`) : grille Films P50 39 ms,
P95 82 ms ; dans la même séance la liste des chaînes faisait P95 67 ms (19,6 ms à l'étape 6 sur machine au calme).
Le coût est surtout le dessin (RenderThread), identique aux deux écrans : **à refaire au calme / sur une vraie box**.
Mémoire après 2 min de défilement (1 009 appuis) : tas Java 13,7 Mo (PSS), budget 180 Mo ✅ (affiches factices non chargées).

**Critères de fin** : Macrobenchmark de défilement de la grille de films ; mémoire ≤ 180 Mo après 2 minutes de défilement.

## Étape 8 — Lecteur (`step-08-player`)

- [x] `core:player` : enveloppe Media3 ExoPlayer, un seul lecteur réutilisé, `LoadControl` adapté aux petites mémoires
      (tampon 15 à 30 s, plafond 32 Mo)
- [x] 09a lecture commandes masquées, 09 commandes (apparaissent sur OK ou flèche, disparaissent après 5 s)
- [x] ±30 s, épisode précédent / suivant, enchaînement automatique avec compte à rebours de 10 s ;
      en direct, ▲▼ et CH+/CH− changent de chaîne dans la catégorie (fusionnée)
- [x] 10 Réglages : piste audio (en premier), sous-titres (taille), vitesse (gardée par film / par série), qualité
      (variantes de la chaîne en direct, pistes vidéo sinon), format d'image (icône seule), « Lire avec… ».
      **Reporté** : décalage des sous-titres et fichier .srt.
- [x] 11 Reprendre la lecture : compte à rebours de 6 s, ◀ ▶ déplacent la position de 30 s
- [x] 12 Lecteurs externes : VLC et MX Player avec position de départ et lecture de la position au retour ;
      autres lecteurs : position estimée, ajustable ; « Toujours utiliser ce lecteur »
- [ ] Extension FFmpeg seulement si un codec audio courant (AC3/E-AC3/DTS) manque sur l'appareil de référence :
      **non ajoutée** (rien ne manque sur l'émulateur ; à vérifier sur une vraie box, « Lire avec… » en attendant)

**Critères de fin** : tests de la logique de reprise et des intents externes (contrats vérifiés dans la doc de VLC et MX Player) ;
zapping ≤ 1 s mesuré ; pas de fuite du lecteur (LeakCanary en debug).

Mesures (émulateur API 31, build `benchmark`, `ZapBenchmark`, serveur factice en local) : zapping de la touche à la
première image (section de trace « NpZap ») médiane 0,61 s, pire cas 0,64 s ✅. Sur un vrai fournisseur, le réseau
s'ajoute : à refaire sur une vraie box. LeakCanary (debug) : aucun objet retenu après plusieurs ouvertures, sorties
et zappings ✅. Tests : reprise et retour des lecteurs externes (`ExternalReturnTest`, `ExternalPlayersTest`,
contrats tirés du wiki VideoLAN « Android Player Intents » et de la page API de MX Player).

## Étape 11 — Retouches faites

- [x] Retour depuis une fiche (série, film) : le focus revient sur la carte d'où l'on est parti (#18).
- [x] Anneau de focus coupé au bord des listes et des grilles (Films, Séries, Direct, Guide, saisons, épisodes) :
      `npFocusRoom` agrandit la zone de dessin de la liste sans la déplacer.
- [x] Guide TV sans aucun programme : le focus restait sur la barre de navigation ; il va sur la catégorie choisie.
- [x] Écarts avec la maquette (#15, #19) : bouton « Retour » en haut à gauche des fiches film et série (absent de l'app),
      épisodes avec vignette et résumé (l'app n'affiche que titre et durée), colonne des saisons plus étroite
      (140 dp contre 160), lignes de catégorie plus basses (32 dp contre 40).
- [x] Guide TV : une chaîne sans programme a une case « Pas de programme » sur toute la ligne ; OK la lance.
- [x] Nom de catégorie tronqué « FR ✪ FILMS[ » : corrigé avant (#13, « FILMS[4K] » devient « FILMS ») ; en vérifiant
      les noms réels, « ANIME [VF] » perdait son « [VF] » (lu comme une langue) : VF et VO sont gardés.
- [x] Favoris des chaînes : OK maintenu ajoute ou retire une chaîne, un cœur suit son nom (#19).
      **Reste** : la catégorie « Favoris » dans le guide TV (faite en TV en direct).
- [x] Titres des cartes (Accueil, grilles, « Dans la même veine », Favoris) : nettoyés comme sur les fiches.
- [x] Pastilles d'initiales des lecteurs invisibles dans « Lire avec… » (même couleur que la fenêtre).

---

## Journal des décisions


| Date | Décision |
|---|---|
| 2026-11-29 | Maquette TV validée. Aucun défilement horizontal sauf guide TV. Thème par défaut « Ambre de minuit ». |
| 2026-11-29 | Langue de l'app prioritaire pour l'audio ; sous-titres FR auto si audio non FR. |
| 2026-11-29 | Fréquence de mise à jour réglable (démarrage / 1 j / 3 j / 7 j / manuel), guide TV quotidien. |
| 2026-11-29 | Nom de l'app : **NadfriPTV**, identifiant `io.github.nadfri.nadfriptv`. |
| 2026-11-29 | Préfixe `Np` pour les composants du système de design (évite les conflits avec Material). |
| 2026-11-29 | `minSdk 24` : Compose 1.13 l'impose (l'objectif API 21 est abandonné). `compileSdk 37.2`, `targetSdk 37`. |
| 2026-11-29 | detekt **2.0.0-alpha.6** au lieu de 1.23.8 : la 1.23 plante sur le JDK 25 d'Android Studio et ne suit pas Kotlin 2.4. Repasser en 2.0 stable dès sa sortie. |
| 2026-11-29 | AGP 9 : Kotlin intégré à AGP, pas de plugin `kotlin-android`. Bytecode Java 17. |
| 2026-11-29 | Fusion des étapes par auto-merge GitHub, CI `verify` obligatoire sur `main`, branche supprimée après fusion. |
| 2026-11-29 | Polices embarquées (≈ 1,5 Mo) plutôt que téléchargeables : pas de Play Services sur Fire TV. |
| 2026-11-29 | La barre de navigation ouverte passe **par-dessus** le contenu (`NpNavigationScaffold`) : aucun recalcul de mise en page quand elle prend le focus. |
| 2026-11-29 | Tests Compose sous Robolectric en `graphicsMode=NATIVE` : vraies tailles de texte, donc navigation D-pad fiable. |
| 2026-11-29 | Réseau : OkHttp seul, sans Retrofit (quelques GET dont le corps est lu en flux) : une dépendance de moins. |
| 2026-11-29 | Identifiants : AES-GCM avec clé Android Keystore + DataStore, car EncryptedSharedPreferences est obsolète. La base ne contient aucune information de connexion ; les liens de flux M3U, eux, restent en clair dans la base privée (non sauvegardée) : les chiffrer coûterait trop cher à 50 000 entrées. |
| 2026-11-29 | Synchro différentielle par empreinte de contenu (`contentHash`) et identifiant fournisseur ; tables FTS remplies par la synchro, pas par des triggers Room. |
| 2026-11-29 | Émulateur de référence : Android TV API 31 (`NadfriTV_API31`), le plus ancien disponible sur Apple Silicon. |
| 2026-11-29 | Regroupement des qualités : la langue (`FR:`, `\|UK\|`…) reste dans la clé de groupe, pour que « FR: Sport HD » et « UK: Sport HD » ne fusionnent pas. Un nom sans marqueur de qualité compte comme HD. |
| 2026-11-29 | Catégories personnalisées repérées par leur clé de groupe (stable d'une synchro à l'autre), stockées en JSON dans DataStore par playlist et par type ; une catégorie nouvelle se place après celles que l'utilisateur a rangées. |
| 2026-11-29 | Kover 0.9.11 via le plugin `nadfriptv.coverage` (plancher 80 % des lignes, vérifié par `testDebugUnitTest`). Il déclenche un avertissement Gradle `Task.getAnt()` (retiré en Gradle 10) : à surveiller dans les PR Dependabot. |
| 2026-11-29 | Synchro Xtream **séquentielle** (chaînes, puis films, puis séries) au lieu de parallèle : le direct est prêt en premier. Une seule synchro à la fois (`CatalogSyncer` singleton + `Mutex`), lancée par WorkManager (travail unique par playlist, `KEEP`). |
| 2026-11-29 | HTTP en clair autorisé (`network_security_config.xml`) : les serveurs IPTV sont presque tous en http, sur des hôtes choisis par l'utilisateur. |
| 2026-11-29 | Navigation 3 (`androidx.navigation3`) avec routes `@Serializable` dans `app` ; ViewModels attachés à chaque écran. |
| 2026-11-29 | `PlaylistRepository` devient une interface (implémentation Room interne) : les ViewModels se testent avec des fakes. |
| 2026-11-29 | Champ texte TV (`NpTextField`) : les échos de sa propre saisie renvoyés en retard par le parent sont ignorés (sinon des caractères disparaissaient en tapant vite). |
| 2026-11-29 | OkHttp créé paresseusement (`dagger.Lazy`) au premier appel réseau : sa création (TLS) bloquait le fil principal 0,8 s à l'ouverture de l'écran Connexion (StrictMode). |
| 2026-11-29 | Nombres formatés dans la langue de l'interface (`np_number_locale`), pas celle de l'appareil : « 6 500 » même sur une TV en anglais. |
| 2026-11-30 | « Les plus regardés » remplacé par **les mieux notés** (note du fournisseur) : Xtream et M3U ne donnent aucune audience, et aucun service externe n'est ajouté. Badge de note sur 10 et tri Plus récents / Mieux notés / A → Z pour les films et les séries. |
| 2026-11-30 | Base en version 2 (table des programmes du guide). Guide téléchargé par son propre client (`XmltvClient`, lu en flux et filtré sur les chaînes connues), dépôt `GuideRepository` séparé du catalogue. |
| 2026-11-30 | `BrowseRepository` : une interface unique pour ce que lisent Accueil, Direct et Guide, testée avec des fakes dans chaque module `feature`. `LiveSelection` (domaine) partagé par le Direct et le Guide. |
| 2026-11-30 | Guide : on ne remonte pas avant l'heure en cours (`MIN_OFFSET = 0`), 3 jours vers l'avant. Le libellé du jour suit le milieu de la fenêtre affichée. |
| 2026-11-30 | Images : Coil 3.6.3 avec le client OkHttp de l'app (créé paresseusement), cache mémoire à 15 % ; `NpRemoteImage` décode toujours à la taille affichée. |
| 2026-11-30 | Baseline Profile : plugin `androidx.baselineprofile` 1.5.0, génération manuelle (`automaticGenerationDuringBuild = false`), profil fusionné dans `main`. |
| 2026-11-30 | Mesures : l'horloge de l'émulateur retarde d'environ 10 h 30 sur le Mac ; le serveur factice commence donc son guide 15 h plus tôt plutôt que de modifier l'émulateur. Les parcours Macrobenchmark passent par le D-pad et `input text` (le toucher ne déclenche pas les boutons de l'app) ; défilement mesuré sans mode de démarrage, car `COLD` tue l'app entre la préparation et la mesure. |
| 2026-11-30 | Étape 7 : module `core:ui` (grille Films/Séries, parties de fiche) car un `feature` ne dépend pas d'un autre ; fakes partagés dans `core:testing` ; base v3 (`sortName`, index par tri) ; Paging 3.5.3 ; `NpTabs.selectedFocus` ; `NpEpisodeRow`. Les chaînes de ressources des fiches sont préfixées par module (`movie_sheet_*`, `series_sheet_*`) : deux modules avec le même nom se remplaçaient à la fusion. |
| 2026-11-30 | Lecteur : Media3 1.11.1, **un seul ExoPlayer** pour toute l'app (créé à la première lecture, gardé ; `stop()` libère les décodeurs) ; `LoadControl` plafonné à 32 Mo pour tenir dans le budget de 180 Mo. Sous-titres dessinés par l'app à partir des cues (taille choisie) ; les sous-titres en image ne sont pas gérés. |
| 2026-11-30 | Lecteur : la carte « Épisode suivant » apparaît sur les 10 dernières secondes (aucun repère de générique chez les fournisseurs). En direct, ▲▼ zappent comme CH+/CH− et les boutons précédent / suivant changent de chaîne. |
| 2026-11-30 | Reprise : « Reprendre » (fiche, Accueil) reprend directement ; la fenêtre avec compte à rebours (11) s'ouvre depuis une ligne d'épisode. `PlayStart` (début / reprise / demander) dans `core:model`. |
| 2026-11-30 | Lecteurs externes : position exacte (VLC, MX) enregistrée puis retour à la fiche ; sinon position estimée (départ + temps passé dehors), ajustable de ±30 s avant enregistrement. Les autres lecteurs reçoivent l'extra `position` façon MX. Lecteur par défaut via « Toujours utiliser ce lecteur ». |
| 2026-11-30 | Lecteur : la touche Retour est traitée par l'écran lui-même (appui relâché) : laissée à Compose, elle ramenait d'abord le focus sur la racine focusable et un appui sur deux était perdu. |
| 2026-11-30 | Zapping mesuré par une section de trace asynchrone « NpZap » (de l'appui à la première image, API 29+) ; le serveur factice (`tools/fake-xtream`, versionné) sert des vidéos générées par ffmpeg, et le direct comme un flux sans fin (sans taille ni Range), comme un vrai Xtream. |
| 2026-11-30 | LeakCanary 2.14 en `debugImplementation` seulement. |
| 2026-11-30 | Erreurs de lecture : un refus HTTP du serveur (503, 403…) est distingué d'un serveur muet et affiché avec son code ; Retour quitte en un appui quand une erreur est affichée, et la boîte a un bouton « Retour ». |
| 2026-11-30 | Mesures sur la Wanbo X7 Pro Max (MediaTek MT5896, GPU Mali, Android 14, 1080p, build `benchmark`) : le fil principal reste sous 1 ms par image, c'est le GPU qui sature, car chaque image d'un déplacement du focus redessine tout l'écran. Chaque couche plein écran coûte cher : fond de fenêtre retiré après le lancement, voile du fond flou dessiné dans sa vignette de 24 × 36 px. Sans fond flou, 60 i/s stables ; avec, ~48 i/s (38 pendant son fondu). |
| 2026-11-30 | Titres sous les affiches : sans langue, année ni qualité (`ProviderTitle.card`), la fiche les montre en faits et badges. VF et VO entre crochets restent dans les noms de catégorie : ce sont des versions, pas des langues. |
| 2026-12-01 | Wanbo : l'interface est limitée par le GPU. Fond flou : le nouveau fond apparaît par-dessus l'ancien avec `ModulateAlpha` (sans calque intermédiaire), 17 → 8,7 ms de GPU par image. Fiche : les deux dégradés plein écran sont peints une fois dans l'image (`SheetFades`, à sa résolution d'origine), 33 → 6 ms (16 → 60 i/s), l'image apparaît en fondu de 0,2 s (#29). |
| 2026-12-01 | Base v5 : la fiche du fournisseur (`movie_details`, `series_details`) est gardée à chaque ouverture et montrée tout de suite la fois suivante, avant la nouvelle réponse et hors ligne (#29). |
| 2026-12-01 | Direct et Guide : la liste (chaînes et programmes) est construite hors du fil principal (`flowOn(default)`) ; un déplacement du focus ne fait que choisir l'aperçu et garde la même liste (#30). |
| 2026-12-01 | Android 17 (`targetSdk 37`) bloque l'accès au réseau local sans la permission `ACCESS_LOCAL_NETWORK` : une playlist sur `10.0.2.2` ou `192.168.x.x` échoue **sans message**. Les parcours de mesure passent par `adb reverse` et `127.0.0.1`. À corriger dans l'app (permission + message d'erreur). |
| 2026-12-01 | Baseline Profile généré et committé (`app/src/main/generated/baselineProfiles/`) : Accueil, Films, Séries et leurs fiches, Direct, Guide. Wanbo, build `benchmark` en `speed-profile` contre non compilé : déplacements sur l'Accueil 27 → 15 ms par image (p50), défilement de la grille Films 25 → 12 ms, fiche 20 → 10,5 ms, ouverture de Films 28 → 16 ms ; équivalent à une compilation complète (`speed`), avec un démarrage plus court (≈ 400 contre 580 ms). Migration 4 → 5 vérifiée sur la Wanbo, données gardées. |
| 2026-12-01 | Réseau local (Android 17) : permission `ACCESS_LOCAL_NETWORK` déclarée. Un intercepteur OkHttp refuse tout de suite un serveur du réseau local (IPv4 privées, lien local, IPv6 ULA ; la boucle locale reste ouverte) tant qu'elle n'est pas accordée, au lieu d'une attente muette. La Connexion demande alors la permission et se reconnecte seule ; refusée, un message dit où l'autoriser. Vérifié sur l'émulateur API 37 avec `10.0.2.2`. Les parcours de mesure gardent `adb reverse`, sans fenêtre de permission. |
| 2026-12-01 | Films et Séries : grille de 5 colonnes (le menu replié laisse la place ; les affiches gardent leurs 120 dp). La première affiche demande elle-même le focus une fois posée, une seule fois par écran : demandé par l'écran dès l'arrivée des titres, il restait parfois sur les catégories (vu pendant la génération du profil, non reproduit sur l'émulateur TV ni la Wanbo). |
| 2026-12-01 | Changement d'onglet sans passage au noir : un seul fond flou pour les écrans du menu (`NpBackdropHost`), gardé d'un écran à l'autre jusqu'à ce que le focus du nouvel écran choisisse son affiche (Direct et Guide n'en montrent pas) ; OK dans le menu le ferme tout de suite, voile compris, même s'il garde le focus jusqu'à ce que l'écran le prenne. Films / Séries : « aucun titre » n'apparaît plus pendant le chargement. |
| 2026-12-01 | Accueil : ◀ depuis « Reprendre » ouvre le menu au lieu d'aller sur la carte « Continuer à regarder » en dessous à gauche (recherche géométrique). Le cadre de navigation expose la destination du menu (`npRailFocus`) aux contrôles éloignés du bord gauche. |
| 2026-12-01 | Films et Séries, changement de catégorie : les affiches de l'ancienne catégorie passent sous un voile (celui du menu) si les nouvelles tardent plus de 150 ms, avec trois points après 600 ms (proposition A). La pagination (lecture Room et conversion des titres en affiches) tourne sur `dispatchers.default` au lieu du fil principal. |
| 2026-12-01 | Wanbo, profil simpleperf : changer de catégorie bloque le fil principal ≈ 0,6 s et revenir d'une fiche ≈ 0,8 s. La pagination n'en prenait qu'environ 0,1 s ; le reste est la composition des cartes de la grille (≈ 20 cartes) et, au retour, de tout l'écran Films (Navigation 3 le retire pendant la fiche). Profil plat, code déjà compilé : pas de coupable unique. Les données arrivant en moins de 150 ms, le voile ne paraît pas avant ce gel. |
| 2026-12-01 | Fiches par-dessus l'écran qui les ouvre (`SheetOver`, scène superposée de Navigation 3) : Films, Séries, Favoris et Accueil restent construits sous la fiche, ni placés ni dessinés, et Back les retrouve tels quels, focus compris (mémorisé avant que l'écran soit caché). Wanbo, retour d'une fiche vers Films : fil principal occupé 0,78 → 0,26 s. Une fiche ouverte depuis une fiche est reconstruite au retour, comme avant ; le lecteur reste un écran plein (tout est reconstruit après). Le fond partagé ne se dessine plus derrière une fiche. |
| 2026-12-01 | Films et Séries : une autre catégorie ou un autre tri repart du haut de la grille (elle gardait la position de la précédente). Reconstruit avec la même catégorie (après le lecteur), l'écran garde sa position. |
| 2026-12-01 | Affiches enrichies (proposition B) : la qualité lue dans le nom (4K, FHD, HD, SD) sous la note, dorée, même taille qu'elle, « -- » à la place d'une note absente ; en bas, la langue si ce n'est pas celle de l'interface et le nombre de saisons des séries dont la fiche a déjà été ouverte (épisodes gardés) ; « Nouveau » sur un film ajouté depuis moins de 7 jours. Rien de demandé au fournisseur en plus. Playlist de test : 99 % des films annoncent leur qualité, 1 % des séries seulement (toutes en 4K). Plus tard : regrouper les versions d'un même titre pour afficher toutes ses qualités (3 924 films en ont plusieurs). |
| 2026-12-01 | Voile du changement de catégorie à 0 ms, sans fondu (pour qu'il couvre le gel de la Wanbo) : essayé sur la box et refusé, il apparaît d'un coup et c'est laid. On garde 150 ms avec le fondu ; la vraie piste reste de réduire le gel. |
| 2026-12-01 | Retour d'un lecteur externe (VLC) : la fiche affichait la position d'avant et Retour sautait Films (ou quittait l'app depuis une fiche ouverte de l'Accueil). Cause : une fiche réaffichée après une scène pleine (le lecteur) ne récupère plus son cycle de vie dans Navigation 3 (resté à INITIALIZED), donc elle ne lit plus son état et son Retour est inactif. Le lecteur s'ouvre maintenant lui aussi par-dessus l'écran qui l'appelle (`SheetOver`), qui reste construit dessous. Position estimée d'un film : enregistrée avec la durée connue de sa fiche (elle valait 0, d'où « il reste 0 min » et rien dans « Continuer ») ; sans durée, la fiche dit « Arrêté à 0:47 ». Vérifié sur la Wanbo. |
| 2026-12-01 | « Lire avec… » : « Toujours utiliser ce lecteur » démarre désactivé, même ouvert depuis le bouton « Lecteur » d'une fiche. Choisir un lecteur pour un titre ne change plus le lecteur par défaut sans le vouloir. |
| 2026-12-01 | Pastilles des affiches : la note et les qualités dessous ont toutes la même largeur (« -- » aligné sur « FHD ») ; seul 4K reste doré, FHD, HD et SD s'écrivent comme la note. |
| 2026-12-01 | Grille Films : un film entamé montre sa progression sous l'affiche (même barre et même règle que l'Accueil : rien sous 30 s ni au-delà de 95 %). Les positions sont lues une fois pour toute la grille. |
| 2026-12-01 | Badge « nouveaux épisodes » des séries suivies (favoris ou commencées, 40 au plus) : après chaque mise à jour du catalogue, leurs épisodes sont redemandés et comparés à ceux connus (table `new_episodes`, migration 5 → 6). Pastille sur les cartes « Continuer » de l'Accueil, les séries de Ma liste et la fiche série (à côté des actions, point sur l'onglet de la saison). Elle disparaît pour un épisode quand il est lancé, et après 14 jours ; rien si « Signaler les nouveaux épisodes » est coupé. Pas encore : playlists M3U (pas d'épisodes par série), rangée d'Accueil dédiée et filtre « Nouveautés » (propositions de design à faire). |
| 2026-12-01 | Nouveaux épisodes, suite (propositions Accueil A et Ma liste A validées) : rangée « Nouveaux épisodes » sous « Continuer à regarder », seulement s'il y a du neuf (5 séries, sans celles déjà dans « Continuer »), avec « S3 É1 à voir » ; onglet « Nouveaux épisodes · 3 » de Ma liste (nom changé : l'Accueil a déjà « Nouveautés »), affiché seulement s'il y a du neuf, avec toutes les séries suivies, même hors favoris. La pastille passe en bas de l'affiche, loin de la note et des qualités. La fiche s'ouvre sur la saison qui porte le point. |
| 2026-12-01 | « Continuer à regarder » : une série n'a plus qu'une carte, celle de l'épisode regardé en dernier (GET JIRO apparaissait deux fois, S1 É2 et S1 É3) ; si cet épisode est fini, les épisodes plus anciens laissés en cours ne reviennent pas. Sous-titre des cartes raccourci : « S1 É2 · 14 min » (« … restantes » était tronqué). |
| 2026-12-01 | Accueil, à-coups en descendant les rangées (Wanbo, trace Perfetto) : chaque rangée de cartes était composée et mesurée dans l'image où elle entre à l'écran (≈ 165 et ≈ 130 ms). La liste prépare maintenant deux écrans d'avance (`LazyLayoutCacheWindow`) pendant les temps morts entre deux appuis : ≈ 60 et ≈ 50 ms (2 essais sur 3 ; ≈ 100 ms au pire). Démarrage inchangé (≈ 400 ms). Mesuré avec les pastilles dessinées (PR #52). |
| 2026-12-01 | Lecteur : « Lire avec… » depuis le message d'erreur (« Cet appareil ne sait pas lire ce format ») ne faisait rien, la fenêtre restait cachée sous le message. Elle le remplace désormais, et Retour y ramène. Vu sur la Wanbo : les séries 4K HDR10 (HEVC Main 10, niveau 5.0) dépassent son décodeur ; VLC passe alors en décodage logiciel, trop lent (image figée). Pas corrigeable côté app : il faut une autre version (HD/FHD) du titre. |
| 2026-12-02 | Accueil, « Les mieux notés » (proposition A) : un tirage du jour de 5 titres parmi les 60 films et séries les mieux notés à 7,5 ou plus, trié par note. La rangée reste la même toute la journée et change à minuit (heure locale). Avec trop peu de titres à 7,5, les mieux notés comme avant. Les mêmes titres à 10/10 n'occupent plus la rangée en permanence. |
| 2026-12-01 | Bouton du lecteur des fiches film et série : il ne lance plus rien (sur une série, il lançait l'épisode 1). Il ouvre la liste des lecteurs, le choix est seulement mémorisé (lecteur par défaut) et le bouton affiche « ▶ » suivi du nom du lecteur. Le lecteur intégré s'appelle ExoPlayer au lieu de « Défaut », ici et dans « Lire avec… » du lecteur. |
| 2026-12-01 | TV en direct : catégorie « Favoris » en tête de la colonne dès qu'une chaîne est gardée, sélectionnée à l'ouverture. Garder une première chaîne ne fait pas quitter la catégorie affichée ; retirer la dernière ramène à la première catégorie. Le guide TV ne l'a pas encore. |
| 2026-12-01 | Wanbo, trace Perfetto d'un changement de catégorie de Films (build R8 compilé `speed-profile`) : une image de ≈ 490 ms (médiane de 4), dont la composition et la mesure des 15 cartes visibles. Par soustraction : pastilles (note, qualités, tags) ≈ 145 ms, image Coil ≈ 85 ms, état et animation du focus ≈ 0. Les pastilles sont maintenant dessinées sur un seul nœud par affiche (`PosterMarks`, géométrie pure `PosterMarksGeometry` testée en JVM), avec un `TextMeasurer` partagé par le thème dont le cache sert toute la grille (« -- », « FHD », « EN » se répètent) : ≈ 340 ms, rendu identique. Les cartes de l'Accueil en profitent aussi. |
| 2026-12-02 | chaque PR écrit sa propre note dans `docs/journal/` au lieu de modifier « Où en est le projet » et le journal de `docs/PLAN.md` ; une PR `chore(plan)` les regroupe quand aucune autre PR n'est ouverte. Fin des conflits en cascade sur le plan à chaque fusion. |
| 2026-12-02 | « Voir tout » (proposition A validée) : 6ᵉ carte en pointillés au bout de « Nouveautés » et « Les mieux notés ». Elle ouvre une page du même nom, avec le rail sur Accueil : grille verticale de 6 colonnes de tous les films ou toutes les séries de la playlist, toutes catégories confondues, onglets « Films » / « Séries ». Les plus récents d'abord, ou la note décroissante (titres notés seulement). Mêmes pastilles que les grilles (cœur, saisons, progression). |
| 2026-12-02 | Lecteur : après « Épisode suivant » depuis les contrôles, la télécommande ne répondait plus qu'à Retour. Pendant le chargement, le bouton qui avait le focus disparaissait (l'épisode en cours est oublié) et plus rien n'avait le focus. Les contrôles le rendent maintenant à Lecture/Pause dès qu'il les quitte pour de bon. ± 30 s : plusieurs appuis rapides s'additionnent (+30, +60, +90) depuis la position visée, affichée tout de suite, au lieu de repartir de celle où le flux est encore. |
| 2026-12-02 | Lecteur essayé pour de vrai sur un émulateur TV vierge (`NadfriTV_Test`, playlist factice `demo`, vidéos de `tools/fake-xtream`). « Épisode suivant » puis télécommande : OK. ± 30 s en lecture : OK. En pause, après trois « +30 », la barre revenait à la position du début de la pause alors que l'image était bien 90 s plus loin : la position n'était relue qu'en lecture. Elle est maintenant relue à la fin de chaque saut. |
| 2026-12-02 | Fond des écrans (Accueil, Films, Séries, « Voir tout ») : dégradé aux couleurs de l'affiche (3 × 4 couleurs moyennes, saturation × 1,5, luminosité plafonnée à 55 %, voile 82 % → 55 %) au lieu de l'affiche floutée. Choisi par le propriétaire sur la Wanbo parmi six essais. Même coût GPU que l'affiche floutée ; sans fond, l'Accueil n'est pas plus fluide (le fond ne cause pas ses saccades). |
| 2026-12-02 | Carte d'affiche : un rôle fixe par coin (pastille en haut à gauche, note et qualité en haut à droite, tags et progression en bas à gauche, cœur des favoris en bas à droite) ; ajouter un favori ne déplace plus rien. |
| 2026-12-02 | Baseline Profile étendu aux rangées de l'Accueil et au défilement des grilles (Wanbo, Accueil : image la plus longue 165 → 24 ms, 106 → 12 fonctions compilées à la volée ; grille Films P95 70,9 → 64,9 ms). `HomeBenchmark` ajouté. Génération arrêtée après 2 passages identiques (≈ 4 min au lieu de 14), émulateur en paysage (`wm size 2400x1080`). |
| 2026-12-02 | Wanbo, grille Films : 18,8 ms de GPU par image avec le fond dégradé, 8,3 sans (30 i/s au lieu de 60) ; coins, marques, gris des affiches < 1 ms chacun ; dégradé en couleurs de sommets 17,1 ms. Le propriétaire garde le dégradé pour l'instant. |
| 2026-12-02 | Mesurer au lieu de deviner : la version `benchmark` nomme chaque composable dans les traces Perfetto ; `CategoryChangeBenchmark`. Cartes de la grille réutilisées au changement de catégorie (plus de clé par titre). Wanbo, changement de catégorie : 340 → 149 ms, puis 132 ms avec le profil (autant qu'une compilation complète). Aucun service d'accessibilité actif. |
| 2026-12-02 | Tri « Plus récents » d'une catégorie fusionnée : `INDEXED BY` dans `MovieDao` / `SeriesDao.PAGE_NEWEST` (11 → 0,1 ms), plan vérifié par un test. Lecteur, contrôles cachés : la position n'est plus dans l'état de l'écran (66 → 2 recompositions en 32 s). |
| 2026-12-02 | 4K sur la Wanbo : firmware en configuration vidéo 2K, décodeur HEVC limité à 1920 × 1088 ; le pilote refuse le 4K HDR10 (`vdec_decode() - unsupported`), comme les autres lecteurs de la box. Pas corrigeable dans l'app. « Lire avec… » des contrôles affiche « ExoPlayer » au lieu de « Défaut ». Sur un appareil qui porte une vraie playlist, mesures par `adb shell am instrument`, jamais par Gradle (qui désinstalle). |
| 2026-12-03 | Relais local des lecteurs externes (#23, `StreamRelay`) remis en question : ajouté contre un supposé refus du User-Agent de VLC, alors que le serveur l'accepte ; la cause probable est la limite de connexions (VLC ouvre le flux deux fois), que le relais ne règle pas (une connexion chez le fournisseur par requête du lecteur). Seul apport : cacher les identifiants au lecteur. Pratique courante ailleurs : URL directe par `ACTION_VIEW` (`title`, `position`, `headers` pour MX Player). |
| 2026-12-07 | Ajouts faits avec Copilot relus et corrigés (#68) : catégories « Nouveautés » et « Favoris » dans Films et Séries, menu latéral sur les fiches, aperçu vidéo du Direct et panneau des chaînes. Plein écran du Direct dans le lecteur par défaut. Chaîne déclarée bloquée après 20 s sans lecture. Lecteur de l'aperçu lié à l'écran Direct. |
| 2026-12-07 | « Nouveau » = titre apparu lors d'une mise à jour (jamais au premier chargement), pendant 7 jours ; table `new_titles` remplie par la synchro (base v7). Accueil en quatre rangées : nouvelles séries, séries les mieux notées, nouveaux films, films les mieux notés. « Continuer à regarder » ouvre le lecteur par-dessus la fiche. Baseline Profile couvre l'aperçu du Direct. |
