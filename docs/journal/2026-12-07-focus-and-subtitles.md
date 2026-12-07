Décision : les boutons, onglets, lignes et interrupteurs montrent le focus par leur **remplissage** (fond clair,
texte sombre ; repli sur `surface2` quand le fond au repos est déjà clair, thème Graphite), plus jamais par un
anneau qui déborde sur les voisins. Choix sélectionné = teinte d'accent, sélectionné et focalisé = accent plein.
Seules les images (affiches, carte « Tout voir », épisodes, cases du guide) gardent un anneau de 3 dp, collé à
l'élément et concentrique. Rayons : 12 dp pour boutons et cartes (fin de la pilule, réservée aux badges et à
l'interrupteur). Ligne d'informations des fiches : faits en texte entre points, note et étiquettes dans des
cadres identiques (22 dp, rayon 6 dp). Sous-titres sans fond : Inter SemiBold blanc, contour noir fin et ombre douce.

Reste + : guide TV (anneau intérieur des cases coupé en haut, ligne « maintenant » en rouge direct, alignement) ;
marges et listes (début 24 dp / fin 48 dp après le rail, fondus de défilement, grille des Favoris, lignes de 48 dp).
Reste + : sur les fiches, trancher l'affichage des langues audio et des sous-titres. Piste proposée : une seule
étiquette calculée selon la langue de l'app (VF, MULTI, VOSTFR, VO anglais) sur la fiche, le détail des pistes
(`FR · EN +3`, `CC FR +6`) dans le menu du lecteur ; pas de drapeaux (une langue n'est pas un pays). Source à
choisir : étiquette du nom (VOSTFR, MULTI pas encore reconnus), pistes mémorisées à la première lecture, `get_vod_info`.
