from croissant import commun, radeau_plan as R, radeaux_plan as Q
commun.module(globals(), 'L’épave', 'Personne', '<p>Éventrée par un bélier de la Légion, dont la pointe est restée plantée dans le flanc.</p><p>Le détail à retenir : c’est le seul radeau avec une lampe orange. Elle brûle encore. La barque n’est plus là.</p>', *Q.epave(), (2,1,7),
    {}, {'coffre': (1,2,4), 'mât cassé': (2,2,4), 'paillasses': (1,2,2), 'éperon': (4,2,4)}, y0=R.EAU, lieu='epave')
