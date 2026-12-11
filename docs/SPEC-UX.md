# Spécification UX — NadfriPTV sur Android TV

Issue de la maquette validée le 2026-11-29 (sources dans `docs/design/`, maquette en ligne :
https://claude.ai/artifact/Cfmr5SAorVZKBkwWzZc8nN). En cas de doute entre la maquette et ce document,
**ce document fait foi** ; signaler l'écart.

## 1. Règles générales

- **Un seul élément focalisé à la fois**, toujours visible : anneau de 2 dp à la couleur d'accent, décalé de 2 dp,
  **sans zoom** (il cassait l'alignement des grilles et des boutons). Sur une carte, l'anneau entoure seulement
  l'affiche.
- **Aucun défilement horizontal**, sauf la grille horaire du guide TV. Pas de rangées « carrousel ».
- Navigation 100 % D-pad : OK = valider, Retour = revenir / fermer, flèches = déplacer le focus. Le focus revient
  là où il était quand on revient sur un écran.
- Format de conception 1920 × 1080 px = 960 × 540 dp (× 2). Marges de sécurité 96 × 54 px (48 × 27 dp).
- Texte minimum 22 px (11 sp) ; texte courant 24–26 px.
- Barre de navigation à gauche : réduite 112 px (icônes), ouverte 320 px (icônes + libellés) quand elle a le focus.
  Ouverte, elle passe par-dessus le contenu (rien ne se décale) et le contenu derrière est assombri.
  Entrées : Recherche, Accueil, TV en direct, Guide TV, Films, Séries, Ma liste, Paramètres.
  Un onglet choisi dans le rail s'ouvre en haut, même s'il est déjà affiché ; Retour, lui, retrouve l'écran tel
  qu'il était.
  Elle reste accessible sur les fiches Film et Série, avec l'onglet d'origine sélectionné, même
  quand on ouvre une autre fiche depuis la première. Depuis le bouton « Retour », ◀ ouvre le menu.
  Le lecteur plein écran et la connexion initiale n'affichent pas le menu.

## 2. Couleurs et typographie (thème par défaut « Ambre de minuit »)

| Rôle | Valeur |
|---|---|
| Fond | `#0A0C10` |
| Surface 1 / 2 | `#12151C` / `#1A1E27` |
| Texte / secondaire / tertiaire | `#F2F4F8` / `#A9B0BE` / `#7C8494` |
| Accent (sélection) | `#FFB547` |
| Direct | `#FF5D52` |
| Titres | Space Grotesk 600 |
| Texte | Inter 400–700 |

### Thèmes

Ambre de minuit `#FFB547` (défaut) · Aurore boréale `#5EF2B8` · Lagon `#4CC9F0` · Braise `#FF7A45` ·
Lavande de minuit `#B79CFF` · Néon rose `#FF6FB5` · Dune `#E8C27A` · Graphite (accent neutre clair).
Plus : couleur d'accent personnalisée, mode contraste élevé, animations réduites.

## 3. Écrans

| N° | Écran | Fichier maquette | Points clés |
|---|---|---|---|
| 00 | Fondations | `Main.dc.html` | Couleurs, typo, focus, règles |
| — | Barre de navigation | `NavRail.dc.html` | Réduite / ouverte |
| 01 | Connexion | `Connexion.dc.html` | Xtream (serveur, utilisateur, mot de passe), lien M3U, fichier local |
| 02 | Synchronisation | `Synchronisation.dc.html` | Progression par type (chaînes, films, séries, guide) |
| 03 | Accueil | `Accueil.dc.html` | Reprendre, nouveaux épisodes, ajouts récents ; tri par dernier accès ; bouton mettre à jour |
| 04 | TV en direct | `Live.dc.html` | Catégories à gauche, liste des chaînes, aperçu + programme |
| 05 | Guide TV | `Guide.dc.html` | Grille horaire ◀ ▶ (exception au défilement horizontal) |
| 06 | Films | `Films.dc.html` | Catégories à gauche, grille d'affiches verticale |
| 07 | Fiche film | `FicheFilm.dc.html` | Lire / Reprendre, Bande-annonce (si le fournisseur la donne), Ma liste, Lire avec…, résumé, distribution |
| 08 | Fiche série | `Serie.dc.html` | Bande-annonce (si le fournisseur la donne) et pastille « nouveau » dans la rangée des actions, onglets de saison avec point, épisodes |
| 09a | Lecteur, commandes masquées | `LecteurPlein.dc.html` | Image seule |
| 09 | Lecteur, commandes | `Lecteur.dc.html` | Voir § 5 |
| 10 | Réglages de lecture | `ReglagesLecture.dc.html` | Panneau latéral droit |
| 11 | Reprendre la lecture | `Reprise.dc.html` | Reprendre / Depuis le début, compte à rebours 6 s |
| 12 | Choisir le lecteur | `ChoixLecteur.dc.html` | Interne, VLC, MX Player, autres ; « toujours utiliser » |
| 13 | Recherche | `Recherche.dc.html` | Clavier système Android (AZERTY) + micro |
| 13b | Recherche vocale | `RechercheVocale.dc.html` | Écoute en cours, transcription |
| 14 | Ma liste | `MaListe.dc.html` | Favoris + historique ; les séries gardées avec du neuf en tête des favoris |
| 15 | Paramètres — langue et mise à jour | `ParamGeneral.dc.html` | Voir § 7 |
| 16 | Paramètres — lecteurs | `Parametres.dc.html` | Lecteur par défaut, ajouter un lecteur externe |
| 17 | Paramètres — catégories | `ParamCategories.dc.html` | Renommer, masquer, réordonner, qualité préférée |
| 18 | Paramètres — thèmes | `ParamThemes.dc.html` | 8 thèmes + options |
| 19 | Paramètres — test de connexion | `ParamTestDebit.dc.html` | Débit, latence, verdict |
| — | Menu des paramètres | `ParamMenu.dc.html` | Composant partagé des écrans 15–19 |

## 4. Pastilles « nouveaux épisodes » (séries suivies)

Détection : à chaque mise à jour, comparer les identifiants d'épisodes enregistrés à ceux reçus.
Une série est suivie si elle est en favoris ou si un de ses épisodes a déjà été lancé.

| Cas | Texte |
|---|---|
| 1 nouvel épisode | « É5 disponible » |
| 2 à 9 épisodes | « 3 nouveaux épisodes » |
| 10 épisodes ou plus | « 12 nouveaux épisodes » |
| Nouvelle saison (prioritaire) | « Saison 4 disponible » |
| Nouvelle saison + épisodes d'une saison existante | « Saison 3 + 1 épisode » |

- Affichées sur l'Accueil (y compris « Voir tout »), dans Ma liste, sur les affiches de Séries
  (catégories du fournisseur, « Nouveautés » et « Favoris ») et sur la fiche série
  (pastille + point sur l'onglet de saison). Aucune catégorie supplémentaire.
- Un film ou une série non suivie apparu lors d'une mise à jour de la playlist (absent du chargement précédent)
  porte la pastille « Nouveau » pendant 7 jours, partout où son affiche paraît. Jamais au tout premier chargement
  d'une playlist : rien n'est nouveau sans chargement précédent. La date du fournisseur n'y joue aucun rôle.
- Disparaissent quand l'épisode concerné est lancé, ou au bout de 14 jours.
- Désactivables dans Paramètres › Mise à jour.

## 5. Lecteur intégré

- Dans la galerie du Direct, OK lance la chaîne dans l'aperçu. Un deuxième OK sur la même chaîne
  passe en plein écran sans rouvrir le flux ; Retour retrouve l'aperçu. Le focus seul ne change pas de flux.
  L'aperçu se joue toujours dans le lecteur intégré ; le plein écran s'ouvre dans le lecteur choisi avec
  « Toujours utiliser ce lecteur » s'il y en a un (VLC désentrelace les chaînes en 1080i), comme depuis le Guide.
- Si une chaîne ne joue toujours pas 20 s après l'ouverture du flux,
  le lecteur affiche une erreur permettant de réessayer au lieu de rester sur le chargement.
- À l’ouverture d’un flux, **NadfriPTV** est centré sur fond noir uni (pas de dégradé : redessiné à chaque image de l’anneau), suivi d’un anneau animé autour
  d’une icône Lecture fixe. Pas de texte de chargement à l’écran. Si la lecture s’interrompt,
  la version compacte apparaît après 300 ms et laisse la vidéo visible. L’indicateur ne prend
  pas le focus et reste fixe en mode « Animations réduites ».
- OK affiche les commandes, qui disparaissent après 5 s sans touche. Sur l'image d'un film ou d'un
  épisode, sans les commandes, ◀ recule de 10 s (« −10 s » à gauche) et ▶ avance de 10 s
  (« +10 s » à droite). Le texte flotte sur un voile sombre qui se fond dans l'image depuis le bord
  concerné. L'indicateur disparaît seul et les commandes restent masquées.
  Quand on passe à l'épisode suivant ou précédent, les commandes se ferment sans attendre.
- En direct, le bouton « Chaînes » ouvre une liste verticale de la catégorie regardée, avec le focus sur la
  chaîne en cours. La vidéo continue pendant la navigation (▲ ▼). OK choisit la chaîne et ferme la liste ;
  Retour ferme la liste sans changer de flux.
- Barre : épisode précédent, −30 s, lecture/pause, +30 s, épisode suivant ; puis piste audio (drapeau),
  sous-titres (drapeau), vitesse, qualité, format d'image (icône seule), « Lire avec… ».
  **Audio avant sous-titres.**
- Épisode suivant automatique : carte avec compte à rebours de 10 s sur les 10 dernières secondes (aucun repère de générique chez les fournisseurs).
- Reprise : fenêtre « Reprendre à 34:12 / Depuis le début », lancement automatique au bout de 6 s.
- Vitesse (0,5× à 2×) mémorisée par série et par film, d'une session à l'autre.
- Format d'image : Ajuster, Remplir, Zoom, 16:9, 4:3.

### Langues par défaut

- Piste audio : la langue de l'app en premier si elle existe ; dans la liste, cette langue est placée en tête.
- Sous-titres : si l'audio choisi n'est pas en français (langue de l'app), activer les sous-titres français s'ils existent ;
  sinon désactivés. Même règle d'ordre dans la liste.
- Choix manuel de l'utilisateur mémorisé pour le contenu.

## 6. Lecteurs externes et reprise

1. NadfriPTV ouvre le lecteur externe directement à la position enregistrée.
2. VLC (`org.videolan.vlc`) et MX Player renvoient la position au retour → enregistrée telle quelle.
   Extras à vérifier dans leur documentation au moment du codage (VLC : `position` en entrée, `extra_position` /
   `extra_duration` en sortie ; MX Player : `position` + `return_result`, renvoie `position` / `duration`).
3. Autre lecteur qui ne renvoie rien → position estimée = départ + temps passé hors de NadfriPTV, proposée
   à l'ajustement dans la fenêtre de reprise.

## 7. Paramètres — mise à jour du contenu

- Bouton « Mettre à jour maintenant » + date et volume de la dernière mise à jour.
- Fréquence automatique : À chaque démarrage · Tous les jours (défaut) · Tous les 3 jours · Chaque semaine · Jamais (manuel).
- Guide TV : réglage séparé, quotidien par défaut.
- Interrupteur « Signaler les nouveaux épisodes ».
- **Ligne de mise à jour de l'Accueil** : pendant une mise à jour, chaque étape avec ce qu'elle a lu
  (« Chaînes ✓ 1 240 · Films 3 120… · Séries en attente ») et une fine barre animée ; le bouton devient « En cours… »
  et garde le focus. Après : « Mis à jour il y a 2 min · 12 nouveaux films, 3 nouvelles séries » (« rien de nouveau »
  sinon ; aucun compte après le premier chargement). Échec : la cause en clair sous le titre rouge, et « Réessayer ».
- **Mise à jour automatique** (au démarrage, ou planifiée) : sa fin s'annonce 6 s dans un coin de l'écran
  (« Catalogue mis à jour » + ce qu'elle a apporté, ou la cause de l'échec), sans prendre le focus. Pas sur
  l'Accueil (sa ligne le dit déjà), ni pendant la lecture, ni pendant la première synchronisation.

## 8. Catégories et qualités

- Chaque catégorie et chaque chaîne du fournisseur est une entrée à part, sous son nom d'origine : « Sport HD » et
  « Sport FHD », « TF1 SD », « TF1 FHD » et « TF1 HEVC » ne sont plus fusionnés (décision du 2026-12-08). Le zapping
  reste dans la catégorie regardée ; Réglages › Qualité ne propose que les pistes vidéo du flux.
- Qualité préférée et regroupement éventuel : à revoir à l'étape 10 (paramètres des catégories).
- Catégories : renommer, masquer, réordonner (Live, Films et Séries séparément).
- **TV › Direct** : « Favoris » reste en tête, même sans chaîne favorite, et s'ouvre par défaut s'il en a une. Films et
  Séries s'ouvrent sur « Nouveautés ». Le Guide TV est inchangé.

## 9. Notes, nouveautés et tri (films et séries)

Décidé avec le propriétaire le 2026-11-30.

- **Badge de note** sur chaque affiche de film et de série : note du fournisseur sur 10, une décimale
  (« 7,8 »), dans un coin de l'affiche. Pas de badge quand le fournisseur ne donne pas de note (ou une note à 0).
- Dans les deux grilles, l'année figure sous le titre si elle est renseignée dans le catalogue
  ou identifiable dans le nom fourni. Sinon, elle reste masquée.
- **Accueil** : après « Continuer à regarder » et les nouveaux épisodes, quatre rangées dans cet ordre :
  « Nouvelles séries » (par dernière mise à jour), « Séries les mieux notées », « Nouveaux films » (par date d'ajout),
  « Films les mieux notés ». Une rangée vide n'est pas affichée. Une carte « Continuer à regarder » lance la lecture
  par-dessus la fiche du titre : Retour ramène à la fiche (choisir un autre épisode), puis à l'Accueil. Les fournisseurs ne donnent aucune audience : l'app n'affiche jamais « les plus regardés ».
  Chaque rangée finit par une carte « Voir tout » de la taille d'une affiche : les affiches des trois titres
  suivants posées en éventail, puis « Voir tout » et le nombre de titres de la liste complète (« 128 films »).
  Au focus, seul l'anneau la marque et le libellé passe à la couleur d'accent ; l'éventail ne bouge pas.
- **Films et Séries** : « Nouveautés », puis « Favoris », précèdent les catégories du fournisseur.
  « Nouveautés » affiche jusqu'à 40 titres selon le même ordre que l'Accueil. « Favoris » montre les titres
  favoris de la section sur la playlist active, du favori le plus récemment ajouté au plus ancien.
- **Colonne des catégories** (TV en direct, Films, Séries) : en tête, « Mettre à jour » puis « Rechercher », puis
  les entrées de l'app et enfin les catégories du fournisseur. Les entrées de l'app sont en minuscules, avec une
  icône devant, toutes de la même taille : actualiser, loupe, cœur (Favoris), horloge (Vus récemment), étoile
  (Nouveautés). « Mettre à jour » ne met à jour que le type de l'écran ; avec le focus, il devient vert translucide,
  sans bordure, pour ne pas se lire comme une catégorie. L'état s'affiche à droite (« il y a 2 h », « 8 412 », « échec »).
- **Tri** des grilles Films et Séries : **Plus récents** (par défaut), **Mieux notés**, **A → Z**.
  Les éléments sans date ou sans note passent en fin de liste. Le tri des catégories du fournisseur
  est mémorisé et ne s'applique pas à « Nouveautés » ni à « Favoris ».
