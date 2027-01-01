"""Géode fendue : le générateur de bêtes du Croissant (même rôle que le brasier de levée de la Légion). Textures déjà dans le mod."""
import json, os
R = os.path.join(os.path.dirname(os.path.realpath(__file__)), 'assets/behemothmoon/')
def b(a, c, t, lum=0, rot=None):
    x,y,z = a; X,Y,Z = c
    d = dict(up=[x,z,X,Z], down=[x,z,X,Z], north=[16-X,16-Y,16-x,16-y], south=[x,16-Y,X,16-y], west=[z,16-Y,Z,16-y], east=[16-Z,16-Y,16-z,16-y])
    if lum: w,h,l = X-x,Y-y,Z-z; d = dict(up=[4,2,4+w,2+l], down=[4,2,4+w,2+l], **{k: [3,2,3+(w if k in ('north','south') else l),min(16,2+h)] for k in ('north','south','east','west')})      # les reflets verticaux des pointes
    e = {'from': list(a), 'to': list(c), 'faces': {k: dict(texture='#'+t, uv=u, **({'cullface': 'down'} if k == 'down' and y == 0 else {})) for k, u in d.items()}}
    if lum: e['shade'] = False; e['forge_data'] = {'block_light': lum, 'sky_light': 0}
    if rot: e['rotation'] = dict(origin=rot[0], axis=rot[1], angle=rot[2])
    return e
def geode(eveil):
    c = 'coeur' if eveil else 'geode'; l = 13 if eveil else 0
    e = [b([0,0,0],[16,3,16],'roche'), b([0,3,0],[5,9,6],'roche'), b([11,3,0],[16,7,5],'roche'), b([0,3,11],[4,8,16],'roche'), b([10,3,10],[16,11,16],'roche'), b([5,3,0],[11,6,3],'roche'), b([4,3,13],[10,5,16],'roche'), b([0,3,6],[2.5,9,11],'roche'), b([14,3,5],[16,7,10],'roche'),
         b([5,3.01,3],[6.2,8,6.5],'geode'), b([9.5,3.01,9],[10,9.5,14],'geode'), b([4,3.01,10],[5,7,13],'geode'), b([10,3.01,3.5],[11,8.5,6],'geode'),
         b([6.6,3.02,6.6],[9.4,15.5 if eveil else 6.5,9.4],c,l,([8,3,8],'z',22.5)), b([5.4,3.03,7.4],[7.2,13 if eveil else 5.5,9.2],c,l,([6,3,8],'x',-22.5)), b([8.6,3.03,5.2],[10.4,12.5 if eveil else 5,7],c,l,([9,3,6],'z',-22.5))]
    return e
def ecrit():
    T = {'roche':'behemothmoon:block/deep_lunar_stone', 'geode':'behemothmoon:block/crescent_geode', 'coeur':'behemothmoon:block/crescent_spike'}
    for n, v in (('geode_fendue',True),('geode_fendue_eteinte',False)): json.dump({'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{**T,'particle':T['geode']},'elements':geode(v)}, open(R+f'models/block/croissant/{n}.json','w'))
    json.dump({'variants': {f'eveillee={v}': dict(model='behemothmoon:block/croissant/geode_fendue'+('' if v == 'true' else '_eteinte')) for v in ('true','false')}}, open(R+'blockstates/croissant_geode_fendue.json','w'), indent=1)
if __name__ == '__main__': ecrit(); print('ok')
