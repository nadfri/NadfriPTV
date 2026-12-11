« Mettre à jour » en haut de la colonne des catégories de TV en direct, Films et Séries (au-dessus de « Rechercher »).
Le bouton ne met à jour que le type de l'écran : les chaînes, les films ou les séries seuls (Xtream). Une playlist M3U
est un seul fichier, donc elle est relue en entier. Focus en vert translucide, sans bordure, pour que la ligne ne se
lise pas comme une catégorie. L'état s'affiche à droite (« il y a 2 h », « 8 412 », « échec ») et une fine barre
apparaît pendant la mise à jour. Maquettes des trois emplacements étudiés : https://claude.ai/artifact/JCDmLVZmDe46GfAVfRuE9Q
(privée, captures de la vraie playlist).

Décision : base de données en version 8, avec une date de dernière mise à jour par type (`liveSyncAt`, `movieSyncAt`,
`seriesSyncAt`). Une mise à jour partielle ne touche pas `lastSyncAt`, qui reste la date du catalogue entier : elle
sert à la mise à jour automatique au démarrage et à l'accueil. La date affichée sur un écran est la plus récente des
deux. Le guide TV n'est relu qu'après une mise à jour des chaînes, et les épisodes des séries suivies qu'après une
mise à jour des séries.

Décision : dans les colonnes de catégories, les entrées de l'app passent en minuscules (« Favoris », « Vus récemment »,
« Nouveautés »), avec une icône devant (cœur, horloge, étoile) de la même taille que celles de « Rechercher » et de
« Mettre à jour ». Raison : l'icône les distingue désormais des catégories du fournisseur, souvent en majuscules.
Comparaison sur captures réelles : https://claude.ai/artifact/5CUyi2czS5dTSccmmqzUv7 (privée).
