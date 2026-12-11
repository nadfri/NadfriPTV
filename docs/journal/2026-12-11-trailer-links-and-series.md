Décision : la bande-annonce s'ouvre par le lien web `https://www.youtube.com/watch?v=<id>` et non plus par
`vnd.youtube:<id>`, que YouTube sur Android TV accepte mais sans lancer la vidéo (essai sur la Wanbo). Les fiches séries
ont aussi leur bouton « Bande-annonce » (`youtube_trailer` de `get_series_info`, base en version 9). L'identifiant est
tiré des liens YouTube complets quand un fournisseur en envoie ; sinon pas de bouton. Lire la bande-annonce dans l'app
(lecteur YouTube intégré dans une WebView) est remis à plus tard : les pubs restent celles de YouTube, et extraire le
flux pour ExoPlayer contournerait YouTube, ce que le produit refuse.

Reste + : bande-annonce lue dans l'app, sans sortir vers YouTube : lecteur YouTube officiel (IFrame) en plein écran au-dessus
de la fiche, piloté au D-pad, chargé seulement à l'appui, repli sur l'app YouTube quand la vidéo refuse l'intégration
(erreur 150). Prototype à mesurer d'abord sur la Wanbo : vidéos refusées, pubs, fluidité.
