# Plan de réalisation — NadfriPTV (Android TV)

Point de départ de chaque session : lire `AGENTS.md`, puis reprendre **la première étape non cochée**.
Chaque étape se fait sur sa branche (`step-NN-nom`), se termine par la commande de vérification
(`./gradlew ktlintCheck detekt lint testDebugUnitTest`) au vert, puis est fusionnée dans `main`.

Une étape n'est **terminée** que si tous ses critères de fin sont remplis. Cocher la case dans ce fichier
dans le commit de fusion, et noter en dessous ce qui a été décidé ou reporté.

---

## Étape 0 — Cadrage (fait)

- [x] Maquette UI/UX TV validée (24 écrans et composants) → `docs/design/`, `docs/SPEC-UX.md`
- [x] Règles d'architecture, de test et de performance → `AGENTS.md`
- [x] Dépôt git initialisé

## Étape 1 — Squelette du projet (`step-01-skeleton`)

Objectif : un projet multi-module qui compile, se lance sur un émulateur Android TV et affiche un écran vide
avec la barre de navigation, avec toute l'outillage qualité branché dès le départ.

- [ ] Wrapper Gradle, `settings.gradle.kts`, version catalog `gradle/libs.versions.toml`
- [ ] `build-logic/` : plugins de convention `nadfriptv.android.application`, `nadfriptv.android.library`,
      `nadfriptv.android.compose`, `nadfriptv.android.feature`, `nadfriptv.jvm.library`, `nadfriptv.hilt`
- [ ] Modules vides créés selon l'arborescence d'`AGENTS.md` (`core:*`, `feature:*`, `benchmark`)
- [ ] `app` : manifeste TV (`LEANBACK_LAUNCHER`, bannière 320 × 180, `touchscreen required=false`),
      Hilt, StrictMode en debug, R8 complet en release
- [ ] ktlint, detekt (config dans `config/detekt/`), Lint `warningsAsErrors`
- [ ] Règle de dépendances entre modules vérifiée (un `feature` ne dépend pas d'un autre `feature`)
- [ ] CI GitHub Actions : vérification + `assembleRelease` sur chaque PR
- [ ] Module `benchmark` avec un premier test de démarrage à froid

**Critères de fin** : `./gradlew build` passe ; l'app s'installe sur un émulateur Android TV API 21 et API 34 ;
la CI est verte ; le démarrage à froid est mesuré et noté ici.

## Étape 2 — Système de design TV (`step-02-designsystem`)

- [ ] Thème `NadfriTheme` : couleurs, typographie (Space Grotesk titres, Inter texte, embarquées en `res/font`),
      formes, espacements, marges de sécurité 48 dp / 27 dp
- [ ] 8 thèmes de couleur + couleur d'accent personnalisée + contraste élevé (voir `SPEC-UX.md` § Thèmes)
- [ ] Composants focusables : `NadfriCard` (affiche), `NadfriChannelRow`, `NadfriButton`, `NadfriPill`, `NadfriSwitch`,
      `NadfriRadioRow`, `NadfriNavRail` (réduite 56 dp / ouverte 160 dp)
- [ ] Indication de focus unique : échelle 1,06 + anneau d'accent, sans décaler le texte voisin
- [ ] Option « animations réduites » lue depuis les préférences
- [ ] Écran de démonstration des composants (debug uniquement)

**Critères de fin** : tests Compose de focus (D-pad haut/bas/gauche/droite) sur chaque composant ;
captures d'écran comparées à la maquette ; aucun texte en dur.

## Étape 3 — Couche données (`step-03-data-layer`)

Le cœur du projet. Tout en JVM pur sauf Room.

- [ ] `core:model` : `Playlist`, `Category`, `Channel`, `Movie`, `Series`, `Season`, `Episode`, `EpgProgram`,
      `PlaybackPosition`, `Quality`
- [ ] `core:network` : client Xtream (`player_api.php` : authentification, catégories, `get_live_streams`,
      `get_vod_streams`, `get_vod_info`, `get_series`, `get_series_info`, `get_short_epg`, `xmltv.php`)
- [ ] Parseur M3U / M3U8 (`#EXTINF`, `tvg-id`, `tvg-logo`, `group-title`) en flux ligne à ligne
- [ ] Parsing JSON en flux (`Json.decodeToSequence`) : un catalogue de 50 000 entrées ne doit jamais être chargé d'un bloc
- [ ] `core:database` : entités, DAO, index, table FTS4 pour la recherche, insertion par lots de 500 dans une transaction
- [ ] `core:datastore` : préférences (langue, qualité préférée, fréquence de mise à jour, thème, lecteur par défaut)
- [ ] Stockage chiffré des identifiants de playlist
- [ ] `core:data` : repositories, la base comme source de vérité, synchronisation incrémentale
- [ ] Jeux de données de test anonymisés dans `core:testing` (petit, moyen, 50 000 entrées)

**Critères de fin** : tests du parseur M3U (cas tordus : attributs manquants, guillemets, BOM, fins de ligne CRLF) ;
tests Xtream sur réponses enregistrées ; import de 50 000 entrées en test mesuré (temps et mémoire notés ici) ;
tests de DAO et de migration sur Room en mémoire.

## Étape 4 — Logique métier (`step-04-domain`)

Cas d'usage purs dans `core:domain`, testés à ≥ 80 %.

- [ ] **Regroupement des qualités** : retirer les marqueurs (`SD`, `HD`, `FHD`, `UHD`, `4K`, `HEVC`, `H265`, `|FR|`, `FR:`…)
      des noms de catégories et de chaînes, normaliser (accents, casse, espaces), fusionner les variantes.
      Lecture : qualité préférée, sinon la meilleure disponible.
- [ ] **Nouveaux épisodes** : comparer les épisodes connus et reçus d'une série suivie, produire la pastille
      (règles exactes dans `SPEC-UX.md` § Pastilles), expiration 14 jours, effacement au lancement de l'épisode
- [ ] **Reprise** : position enregistrée par contenu, seuil « vu » à 95 %, pas de reprise sous 30 s
- [ ] **Vitesse mémorisée** par série et par film
- [ ] **Langues par défaut** : piste audio = langue de l'app si disponible ; sous-titres français activés
      si l'audio n'est pas en français
- [ ] **Épisode suivant** : calcul à travers les saisons
- [ ] **Tri « dernier accès »** et historique
- [ ] Catégories : renommer, masquer, réordonner (persisté)

**Critères de fin** : chaque règle de `SPEC-UX.md` a au moins un test qui la nomme ; couverture ≥ 80 % mesurée (Kover).

## Étape 5 — Connexion et synchronisation (`step-05-onboarding`)

- [ ] Écrans 01 Connexion (Xtream / lien M3U / fichier local) et 02 Synchronisation (progression par type de contenu)
- [ ] Synchronisation dans un `CoroutineWorker` (WorkManager), progression exposée en Flow
- [ ] Planification selon la fréquence choisie : à chaque démarrage, tous les jours, tous les 3 jours, chaque semaine, manuel ;
      guide TV quotidien séparé ; contraintes réseau
- [ ] Gestion d'erreurs : identifiants faux, serveur injoignable, compte expiré, réponse invalide

**Critères de fin** : tests des ViewModels (Turbine) pour chaque état ; test WorkManager (`work-testing`) ;
l'UI reste fluide pendant l'import du jeu de 50 000 entrées (vérifié par Macrobenchmark ou trace).

## Étape 6 — Accueil, TV en direct, guide (`step-06-browse`)

- [ ] 03 Accueil : Reprendre, séries avec nouveaux épisodes, ajouts récents — en grilles verticales
- [ ] 04 TV en direct : catégories à gauche, chaînes en liste, aperçu, programme en cours et suivant
- [ ] 05 Guide TV : grille horaire (seul défilement horizontal autorisé), Paging par tranche horaire
- [ ] Zapping haut/bas en plein écran

**Critères de fin** : tests de navigation au D-pad ; Macrobenchmark de défilement sur la liste des chaînes
(0 image > 32 ms en P95) ; Baseline Profile régénéré.

## Étape 7 — Films et séries (`step-07-vod`)

- [ ] 06 Films : catégories à gauche, grille paginée d'affiches (Paging 3 + Coil, décodage 240 × 360)
- [ ] 07 Fiche film, 08 Fiche série (saisons en onglets, épisodes, pastilles, point sur l'onglet de saison)
- [ ] Fiches enrichies : d'abord les infos du fournisseur (`get_vod_info`), TMDB en option (clé saisie par l'utilisateur,
      jamais dans le dépôt)
- [ ] Favoris et « Ma liste » (14) avec filtre Nouveautés

**Critères de fin** : Macrobenchmark de défilement de la grille de films ; mémoire ≤ 180 Mo après 2 minutes de défilement.

## Étape 8 — Lecteur (`step-08-player`)

- [ ] `core:player` : enveloppe Media3 ExoPlayer, un seul lecteur réutilisé, `LoadControl` adapté aux petites mémoires
- [ ] 09a lecture commandes masquées, 09 commandes (apparaissent sur OK ou flèche, disparaissent après 5 s)
- [ ] ±30 s, épisode précédent / suivant, enchaînement automatique avec compte à rebours de 10 s
- [ ] 10 Réglages : piste audio (en premier), sous-titres (taille, décalage, fichier .srt), vitesse, qualité,
      format d'image (icône seule), « Lire avec… »
- [ ] 11 Reprendre la lecture : compte à rebours de 6 s
- [ ] 12 Lecteurs externes : VLC et MX Player avec position de départ et lecture de la position au retour ;
      autres lecteurs : position estimée, ajustable (voir `SPEC-UX.md` § Lecteurs externes)
- [ ] Extension FFmpeg seulement si un codec audio courant (AC3/E-AC3/DTS) manque sur l'appareil de référence

**Critères de fin** : tests de la logique de reprise et des intents externes (contrats vérifiés dans la doc de VLC et MX Player) ;
zapping ≤ 1 s mesuré ; pas de fuite du lecteur (LeakCanary en debug).

## Étape 9 — Recherche (`step-09-search`)

- [ ] 13 Recherche : clavier système Android, résultats instantanés via FTS4 (insensible aux accents), debounce 250 ms
- [ ] 13b Recherche vocale : `RecognizerIntent` / bouton micro de la télécommande
- [ ] Intégration à la recherche globale d'Android TV (optionnel)

**Critères de fin** : requête FTS < 50 ms sur le jeu de 50 000 entrées ; tests de normalisation.

## Étape 10 — Paramètres (`step-10-settings`)

- [ ] 15 Langue et mise à jour, 16 Lecteurs, 17 Catégories (renommer, masquer, réordonner, qualité préférée),
      18 Thèmes, 19 Test de connexion (débit, latence)
- [ ] Contrôle parental (code à 4 chiffres) — à confirmer
- [ ] Plusieurs playlists — à confirmer

**Critères de fin** : chaque préférence a un test de persistance ; changement de thème sans redémarrage.

## Étape 11 — Finition et performance (`step-11-polish`)

- [ ] Baseline Profile final, R8, taille de l'APK notée (objectif < 15 Mo hors FFmpeg)
- [ ] Mesures complètes sur l'appareil de référence, tableau du budget rempli ici
- [ ] Accessibilité : TalkBack, contrastes, tailles de texte
- [ ] Traduction anglaise de `strings.xml`
- [ ] Nom définitif, icône, bannière TV

## Étape 12 — Téléphone et tablette (plus tard)

- [ ] Mise en page adaptative (tailles de fenêtre), navigation tactile, mêmes modules `core`
- [ ] Maquette téléphone à faire avant de coder

---

## Journal des décisions

| Date | Décision |
|---|---|
| 2026-11-29 | Maquette TV validée. Aucun défilement horizontal sauf guide TV. Thème par défaut « Ambre de minuit ». |
| 2026-11-29 | Langue de l'app prioritaire pour l'audio ; sous-titres FR auto si audio non FR. |
| 2026-11-29 | Fréquence de mise à jour réglable (démarrage / 1 j / 3 j / 7 j / manuel), guide TV quotidien. |
| 2026-11-29 | Nom de l'app : **NadfriPTV**, identifiant `io.github.nadfri.nadfriptv`. |
