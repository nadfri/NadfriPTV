# Cartes jamais coupées : grilles, Accueil et Favoris

**Décision.** Aucun écran de cartes ne montre une demi-carte en bas (ou en haut) de l'écran.

- **Films, Séries, « Voir tout »** : la grille prend la hauteur exacte d'un nombre entier de rangées (2 au moins)
  et défile d'une rangée entière à chaque ▲ ▼ (`WholeRows`, `PosterGrid`).
- **Accueil et Favoris** (sections de hauteurs différentes) : un élément coupé par le haut ou le bas de la zone
  visible n'est pas dessiné, et le focus fait défiler juste assez pour montrer la section entière, titre
  compris (`npWholeItem`, `NpNoFocusScroll`). L'en-tête de Favoris (titre, onglets) reste fixe au-dessus.
  Le titre d'une section est un élément à part : quand ses cartes ne tiennent pas, il reste visible seul en bas,
  pour montrer qu'on peut encore descendre (essai sur la Wanbo : un grand vide en bas ne le disait pas).
- **Taille des affiches** : chaque écran réduit un peu ses affiches (format 2:3 gardé, `LocalNpPosterHeight`)
  pour que deux rangées tiennent entières sur 960 × 540 dp : environ 165 dp de haut dans les grilles, 154 dp
  sur l'accueil, au lieu de 180 dp.
- **Accueil** : il s'ouvre sur la première rangée ; la ligne « Mis à jour… / Mettre à jour » est juste
  au-dessus, à un ▲. Elle et deux rangées ne tenaient pas ensemble.

**Reste.** Recherche et la rangée « Dans la même veine » des fiches ne suivent pas encore cette règle.
