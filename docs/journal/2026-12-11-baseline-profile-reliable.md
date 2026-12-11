Décision : génération du Baseline Profile fiabilisée. Causes des échecs intermittents sur l'émulateur téléphone :
l'écran tournait en portrait (taille forcée 2400x1080 + rotation 1), où l'écran Connexion n'a plus de place (« Sync
never finished ») ; des appuis D-pad perdus ou en trop dans la colonne des catégories (« Films 0 · never appeared ») ;
une base Room plus récente laissée par une autre branche faisait planter l'app au démarrage. Les parcours remettent
le paysage, attendent que le focus ait vraiment bougé après chaque appui (appui perdu refait, jamais un de trop),
vont aux onglets du rail par leur nom, attendent la synchro tant que son écran avance, et gardent une capture et
l'arbre des vues en cas d'échec. Skill `nadfriptv-baseline-profile` (vérifs, délai, cause lue, 3 essais, émulateur
relancé s'il bloque, app désinstallée avant).
