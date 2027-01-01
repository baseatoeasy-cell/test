from croissant import commun, radeau_plan as R, radeaux_plan as Q
commun.module(globals(), 'Le pêcheur de nuit', 'Un voyageur seul', '<p>Il pêche la nuit, par un trou dans le pont.</p><p>Le détail à retenir : la lampe méduse au-dessus du trou. Elle attire le poisson, comme les vraies méduses.</p>', *Q.pecheur(), (2,1,9),
    {'tente': (2,1,2)}, {'trou de pêche': (1,1,6), 'étendoir': (3,1,5), 'coffre': (2,1,1), 'pouf': (1,1,7)}, [(0,1,1,4,1,2),(1,2,1,3,2,2),(2,3,1,2,3,2)], y0=R.EAU, lieu='radeau')
