Décision : Wanbo, trace Perfetto d'un changement de catégorie de Films (build R8 compilé `speed-profile`) : une image de ≈ 490 ms (médiane de 4), dont la composition et la mesure des 15 cartes visibles. Par soustraction : pastilles (note, qualités, tags) ≈ 145 ms, image Coil ≈ 85 ms, état et animation du focus ≈ 0. Les pastilles sont maintenant dessinées sur un seul nœud par affiche (`PosterMarks`, géométrie pure `PosterMarksGeometry` testée en JVM), avec un `TextMeasurer` partagé par le thème dont le cache sert toute la grille (« -- », « FHD », « EN » se répètent) : ≈ 340 ms, rendu identique. Les cartes de l'Accueil en profitent aussi.

Reste − : changement de catégorie, gel ≈ 0,6 s sur la Wanbo
Reste + : changement de catégorie, gel ≈ 0,34 s sur la Wanbo (image Coil ≈ 85 ms, texte et nœuds des cartes)
Reste + : VLC qui se ferme seul
