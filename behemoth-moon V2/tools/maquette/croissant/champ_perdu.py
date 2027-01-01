"""Un champ abandonné : les bêtes sauvages l'ont repris."""
from croissant.lieu import *
L = Lieu(13); r = random.Random(4)
L.cloture(0,0,14,10,(7,10),'south',True,{(3,0),(4,0),(14,5),(14,6),(14,7),(0,8),(11,10)})
L.p(4,1,-1,'crescent_log[axis=x]')
for x in range(1,14):
    for z in range(1,10):
        if z == 5 and 2 <= x <= 12: L.T[x,0,z] = ('eau' if x not in (6,7,8) else 'crescent_moss', VIE); continue
        if x == 7 or (x > 9 and z > 6): continue
        if (x,z) in ((4,3),(9,3),(10,7),(6,8),(12,8),(11,8),(10,3),(9,4),(5,3),(3,3)): continue      # les bêtes, et la table
        if r.random() < .78:
            L.T[x,0,z] = ('selenian_farmland[moisture=%d]' % (7 if abs(z-5) < 3 else 0), VIE); k = r.random()
            if k < .34: L.p(x,1,z,f'culture_seigle_embruns[age={r.choice([2,4,7,7])}]')
            elif k < .42: L.p(x,1,z,'prunellier_du_croissant[age=4]')
        elif r.random() < .6: L.p(x,1,z,r.choice(['violet_tuft','violet_tuft','moon_violet']))
for x, z in ((1,1),(2,1),(13,1)):
    L.T.pop((x,1,z), None); L.T[x,0,z] = ('crescent_moss', VIE); L.p(x,1,z,'crescent_leaves')
# la cabane à outils : deux murs de toile encore debout, le toit à moitié tombé
for x, h in ((17,3),(21,1)):
    for z in (1,4):
        for y in range(1,h+1): L.p(x,y,z,'croissant_piquet')
for x in (18,19,20): L.p(x,1,1,'croissant_toile_nuit','north',raccord=0)
L.p(18,2,1,'croissant_toile_nuit','north',raccord=0)
for z in (2,3): L.p(17,1,z,'croissant_toile_nuit','west',raccord=0); L.p(17,2,z,'croissant_toile_nuit','west',raccord=0); L.p(17,3,z,'croissant_pente_nuit','east')
L.p(18,1,2,'croissant_fardeaux','south'); L.p(19,1,2,'croissant_voiles','south'); L.p(20,1,3,'croissant_duvet','south')
L.deux('croissant_brouette',16,1,8,'south'); L.p(18,1,8,'croissant_fardeaux','east'); L.p(19,1,5,'croissant_pouf','south')
L.p(12,1,8,'croissant_table','west'); L.p(12,2,8,'croissant_meduse')    # la lampe brûle encore
L.gens((4,1,3,'sautefaille_du_croissant','broute',40),(9,1,3,'sautefaille_du_croissant','repos-couche',130),(10,1,7,'sautefaille_du_croissant','broute@1.6',260),(2,1,-3,'sautefaille_du_croissant','veille',350),(6,1,8,'picore_lune','picore',90))
L.chemin((7,12),(8,22),1.1,.65); L.chemin((7,12),(18,6),1.1,.6)
L.finir(globals(), 'Le champ perdu', 'Semé, jamais récolté', '<p>Ils sont partis avant la moisson, la clôture est tombée et les Sautefailles sont entrées. Le seigle repousse tout seul.</p><p>Le détail à retenir : le portillon est resté ouvert, et la lampe est encore allumée sur la table.</p>',
    (7,1,13), None, None, buts={'portillon': (7,1,10), 'cabane': (18,1,3), 'table': (11,1,8)})
