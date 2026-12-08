# Plan de réalisation — NadfriPTV (Android TV)

Point de départ de chaque session : lire `AGENTS.md`, puis **« Où en est le projet »** ci-dessous et les notes en
attente dans `docs/journal/`, puis reprendre la première case non cochée. Étapes faites et décisions passées :
`docs/HISTORY.md`.

## Comment travailler (pour chaque agent)

1. `git status` et `git log --oneline -5` : vérifier la branche et le dernier commit.
2. Une étape = une branche `step-NN-nom`. Commits petits et testés ; la commande de vérification d'`AGENTS.md`
   passe avant chaque commit.
3. **Appareils** (toujours `-s <serial>` / `ANDROID_SERIAL`, un téléphone est souvent branché en USB) :
   | Serial | Appareil | Usage |
   |---|---|---|
   | `emulator-5554` | AVD TV `NadfriTV_API31` | **Vraie playlist du propriétaire** : jamais d'essai de lecture ni de Gradle `connected…` |
   | `emulator-5556` | AVD TV vierge `NadfriTV_Test` | Essais de lecture et mesures, avec le faux serveur |
   | `emulator-5558` | AVD `Medium_Phone_API_37.0` en paysage | Génération du Baseline Profile (ne décode pas la vidéo) |
   | `IP:PORT` | Wanbo X7 Pro Max (débogage sans fil) | Appareil de référence, porte la vraie playlist |

   Faux serveur Xtream : `tools/fake-xtream/make_media.sh` (une fois), `python3 tools/fake-xtream/xtream.py 10000 25000 15000`,
   puis `adb -s <serial> reverse tcp:8085 tcp:8085` ; playlist `127.0.0.1:8085`, identifiants `demo`. Android 17
   bloque `10.0.2.2` et le réseau local sans permission, d'où `adb reverse`.
   Mesures : `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true`
   (sans `leaveApks…`, Gradle désinstalle l'app et ses données). Sur un appareil qui porte une vraie playlist :
   `adb shell am instrument`, et installer `benchmarkRelease` avec son `.dm` par `adb install-multiple -r`.
   Baseline Profile : `ANDROID_SERIAL=emulator-5558 ./gradlew :app:generateBaselineProfile` (`adb shell wm size 2400x1080`
   d'abord), committer `app/src/main/generated/baselineProfiles/`.
   Pièges : la synchro de `NadfriTV_Test` reste « En attente du réseau » (la forcer :
   `cmd jobscheduler run -f io.github.nadfri.nadfriptv <id>`) ; l'app ne réagit qu'au D-pad ; dans le lecteur, la 1ʳᵉ
   touche après masquage des contrôles ne fait que les afficher ; les chiffres de l'émulateur sont optimistes.
   Plusieurs sessions partagent ces appareils : ne fermer que l'émulateur qu'on a lancé.
4. **En fin de session, toujours** : cocher les cases faites et écrire la note de la PR dans `docs/journal/`, **sans
   toucher** à « Où en est le projet » (règles : `docs/journal/README.md`).
5. Une étape n'est **terminée** que si tous ses critères de fin sont remplis.
6. **Fusion** : pousser, ouvrir une PR vers `main`, activer l'auto-merge (`gh pr merge <n> --auto --squash`) ; GitHub
   fusionne quand la CI `verify` est verte. Le propriétaire ne gère pas les fusions : l'agent s'en charge.
7. **À la fin de chaque étape**, proposer d'office la suivante : son nom, 3 ou 4 apports concrets, ce qui sera
   visible à l'écran, et « on la lance ? ».

## Où en est le projet

| | |
|---|---|
| **Dépôt** | https://github.com/nadfri/NadfriPTV (public) |
| **Étape en cours** | Retouches après essai sur la Wanbo X7 Pro Max, avant l'étape 9 |
| **Dernière mise à jour** | 2026-12-07 |
| **État** | Étapes 1 à 8 fusionnées (détail : `docs/HISTORY.md`), puis les retouches jusqu'à #68 : « Nouveau » après mise à jour, Accueil en quatre rangées, catégories « Nouveautés » et « Favoris », aperçu vidéo du Direct, fond dégradé, Baseline Profile étendu. |
| **Reste** | Les cases non cochées des retouches (étape 11), dans leur ordre. |
| **Prochaine action** | Demander au propriétaire : lancer l'étape 9, recherche (`step-09-search`), ou finir d'abord une retouche. |

---

## Étapes 0 à 8 — faites

Cadrage, squelette, système de design, données, domaine, connexion et synchro, Accueil / Direct / Guide, Films et
Séries, lecteur. Cases, critères et mesures : `docs/HISTORY.md`. Seule case laissée ouverte : extension FFmpeg,
**non ajoutée** (aucun codec audio ne manque ; « Lire avec… » en attendant).

## Étape 9 — Recherche (`step-09-search`)

- [ ] 13 Recherche : clavier système Android, résultats instantanés via FTS4 (insensible aux accents), debounce 250 ms.
      Design B validé (2026-12-08) : page à part, champ en haut et micro, onglets Tout / Chaînes / Films / Séries avec
      leur nombre, une seule grille d'affiches mélangées (pastille FILM / SÉRIE / CHAÎNE), aucun défilement horizontal.
      Filtre « Qualité » à côté de « Langues » : cases des seules qualités présentes dans les résultats (SD, HD, FHD,
      4K, HEVC à part : c'est un format, pas une résolution ; le nom doit le garder au lieu de compter le titre en HD), avec leur nombre ; un titre en plusieurs qualités reste s'il en a une cochée.
- [ ] Recherche depuis une section : ligne « Rechercher » en tête des catégories de Films, Séries et Direct ; ouvre
      la recherche avec l'onglet de la section déjà choisi ; Retour revient à la section, à la même place.
- [ ] Langues du contenu : groupe de langue de chaque catégorie calculé à la synchro (code en tête du nom, région
      rattachée à sa langue, écriture du nom, sinon « Sans langue »), filtre « Langues » de la recherche seulement (cases
      des langues présentes dans les résultats, avec leur nombre ; langue de l'interface et « Sans langue » par défaut).
- [ ] 13b Recherche vocale : `RecognizerIntent` / bouton micro de la télécommande
- [ ] Intégration à la recherche globale d'Android TV (optionnel)

**Critères de fin** : requête FTS < 50 ms sur le jeu de 50 000 entrées ; tests de normalisation.

## Étape 10 — Paramètres (`step-10-settings`)

- [ ] 15 Langue et mise à jour, 16 Lecteurs, 17 Catégories (renommer, masquer, réordonner, qualité préférée),
      18 Thèmes, 19 Test de connexion (débit, latence)
- [ ] Fond des écrans (Accueil, Films, Séries) : fond noir / affiche floutée / dégradé aux couleurs de l'affiche
      (par défaut : dégradé)
- [ ] Contrôle parental (code à 4 chiffres) — à confirmer
- [ ] Plusieurs playlists — à confirmer

**Critères de fin** : chaque préférence a un test de persistance ; changement de thème sans redémarrage.

## Étape 11 — Finition et performance (`step-11-polish`)

- [ ] Baseline Profile final, R8, taille de l'APK notée (objectif < 15 Mo hors FFmpeg)
- [ ] Mesures complètes sur l'appareil de référence, tableau du budget rempli ici
- [ ] Accessibilité : TalkBack, contrastes, tailles de texte
- [ ] Traduction anglaise de `strings.xml`
- [ ] Nom définitif, icône, bannière TV
- [ ] Replay TV (catch-up), d'abord pour Xtream : permettre de remonter aux jours précédents dans le Guide TV
      et de lancer une émission terminée avec « Voir en replay ». N'afficher l'action que si la chaîne annonce
      des archives et que l'émission est encore dans la période d'archivage. Lire le flux fourni par la
      playlist dans le lecteur existant, sans enregistrement local. Support M3U à traiter ensuite, pour les
      playlists qui déclarent des liens de replay.

Retouches ouvertes (essais sur la Wanbo), par priorité proposée :

- [ ] Changement de catégorie de Films : image la plus longue ≈ 132 ms sur la Wanbo (340 au départ).
- [ ] Fond plein écran des grilles Films et Séries : ≈ 10 ms de GPU par image sur la Wanbo (30 i/s au lieu de 60).
      Pistes : ne le dessiner qu'autour des affiches, le figer pendant le défilement, une couche matérielle à part,
      ou un fond uni dans les grilles. Mesurer avant de choisir.
- [ ] Liste des chaînes du Direct : ≈ 27 ms de calcul par image en défilement (P50) ; ouvrir une trace.
- [ ] Accueil : revérifier les à-coups sur la Wanbo depuis le profil étendu (#65 : image la plus longue 165 → 24 ms).
- [ ] Regrouper les versions d'un même titre (toutes ses qualités sur une affiche) et, sur un appareil qui ne décode
      pas un format (4K HDR10 sur la Wanbo), proposer la version FHD ou HD au lieu d'une erreur.
      **Propositions de design au propriétaire d'abord.**
- [ ] Catégorie « Favoris » dans le guide TV (faite dans le Direct).
- [ ] Écarts avec la maquette relevés le 2026-12-08 (rail, Accueil et Favoris gardent la version de l'app) :
  - [ ] Direct : nombre de chaînes de chaque catégorie ; badge de qualité (SD, HD, FHD, 4K) dans le panneau
        de description de la chaîne.
  - [ ] Direct : langues audio et sous-titres. Xtream ne les annonce pas (la langue n'est que dans le nom :
        `FR:`, `|UK|`) ; un flux peut porter plusieurs pistes audio ou des sous-titres DVB / CEA-608, déjà
        choisis dans les réglages du lecteur. Vérifier sur de vrais flux si ça suffit avant d'ajouter quoi que ce soit.
  - [ ] Guide TV : aperçu vidéo de la chaîne choisie (comme le Direct) et logos des chaînes (ceux du Direct).
        Remonter aux jours passés pour les chaînes qui ont le replay : voir « Replay TV » plus haut.
  - [ ] Films et Séries : nombre de titres de chaque catégorie.
  - [ ] Fiches film et série : le bouton « ExoPlayer » devient « Lire avec… » (il ouvre le choix du lecteur).
- [ ] Lecteurs externes et limite de connexions : erreurs 403 / 503, VLC qui se fermait seul (pas reproduit avec
      VLC 3.7.2). Tester VLC avec l'URL directe, ExoPlayer arrêté avant ; si ça passe, revenir à l'URL directe
      (User-Agent par l'extra `headers` de MX Player) et supprimer le relais local ou le garder en option
      « Masquer mes identifiants » (décision du propriétaire). **Accord du propriétaire avant de lire ses flux.**
- [ ] Synchro au lancement pendant une lecture : la repousser tant qu'une vidéo joue.
- [ ] Direct : mesurer sur la Wanbo le démarrage après 0,5 s de tampon (`LiveStartLoadControl`) ; `ZapBenchmark`
      passe maintenant par l'aperçu (chiffres non comparables aux anciens). Profil du plein écran du Direct à
      générer sur un appareil API 33+ qui décode le H.264. À valider à l'usage : Direct ouvert sur « Favoris ».

## Étape 12 — Téléphone et tablette (plus tard)

- [ ] Mise en page adaptative (tailles de fenêtre), navigation tactile, mêmes modules `core`
- [ ] Maquette téléphone à faire avant de coder

## Étape 13 — Distribution hors Play Store (`step-13-distribution`, plus tard)

Diffusion par un lien sur un site dédié et par des stores alternatifs (Amazon Appstore, Aptoide, Uptodown ;
F-Droid ou GitHub Releases + Obtainium si le code devient public).

- [ ] Version `release` : signature par une clé lue hors du dépôt (`local.properties` ou variables d'environnement),
      clé et mot de passe sauvegardés à part ; R8 et réduction des ressources ; numérotation des versions ;
      `profileinstaller` pour que le Baseline Profile s'applique aussi à un APK installé à la main
- [ ] Mise à jour dans l'app : lecture d'un `version.json` statique sur le site, rien n'est envoyé sur
      l'utilisateur, désactivable dans les réglages ; proposer le téléchargement de la nouvelle version
- [ ] Une variante (flavor) par store si l'un d'eux interdit la mise à jour intégrée (Amazon)
- [ ] Site : HTTPS, empreinte SHA-256 de chaque APK, guide d'installation sur TV (sources inconnues,
      code court pour l'app Downloader)

---

## Journal des décisions

Dans `docs/HISTORY.md`. Les décisions récentes attendent dans `docs/journal/` jusqu'au prochain regroupement.
