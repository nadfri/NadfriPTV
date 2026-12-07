Décision : la mise à jour se lit sur l'Accueil (variante A, choisie parmi quatre maquettes) : chaque étape avec ses
compteurs, puis ce qu'elle a apporté (« 12 nouveaux films, 3 nouvelles séries »), ou la cause d'un échec avec
« Réessayer ». Une mise à jour automatique annonce sa fin dans un coin (`NpToast`, 6 s, jamais focalisable), sauf sur
l'Accueil et pendant la lecture. La tâche planifiée ne synchronise plus elle-même : elle lance la synchro unique,
étiquetée « automatique », que les écrans suivent ; les messages d'erreur de synchro passent dans `core:ui`.
