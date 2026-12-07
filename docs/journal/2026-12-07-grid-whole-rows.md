# Grilles d'affiches : rangées entières seulement

**Décision.** Les grilles Films, Séries et « Voir tout » ne montrent jamais une demi-carte. La grille prend la
hauteur exacte d'un nombre entier de rangées (2 au moins) et défile d'une rangée entière à chaque ▲ ▼. Quand deux
rangées complètes ne tiennent pas (cas de l'écran 960 × 540 dp), les affiches rétrécissent un peu, en gardant
leur format 2:3 (environ 165 dp au lieu de 180 dp de haut).

**Comment.** `WholeRows.fit` (calcul pur, testé) donne le nombre de rangées, la hauteur des cartes et celle de
la grille ; `NpCard` prend un `posterHeight` ; la grille utilise `NpScrollOnlyIfHidden` avec pour seule marge sa
place de focus, pour que chaque défilement tombe pile sur une rangée.

**Reste.** L'accueil (rangées de cartes dans une `LazyColumn`) et Favoris montrent encore des cartes coupées en
bas de l'écran.
