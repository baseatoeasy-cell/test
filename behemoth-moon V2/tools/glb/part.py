"""v2.35.0 - cuts what one joint carries out of a skinned GLB into a model of its own, in that joint's frame (the archer's
arrow, the rider's bolt), centred on `origin` (joint frame), pointing to +Z."""
import json, struct, sys
import numpy as np
import slim


def cut(src, dst, joint, axis='z', yaw=0.0, pose=None, scale=1.0, base=None):
    """joint: one name, or several (then in the model's own frame, as posed by `pose` = (clip, time))."""
    j, bn = slim.load(src); p = j['meshes'][0]['primitives'][0]; sk = j['skins'][0]
    names = [j['nodes'][n]['name'] for n in sk['joints']]; many = not isinstance(joint, str)
    k = None if many else names.index(joint)
    P = slim.acc(j, bn, p['attributes']['POSITION']).astype(float); N = slim.acc(j, bn, p['attributes']['NORMAL']).astype(float); U = slim.acc(j, bn, p['attributes']['TEXCOORD_0'])
    J = slim.acc(j, bn, p['attributes']['JOINTS_0']); W = slim.acc(j, bn, p['attributes']['WEIGHTS_0']); I = slim.acc(j, bn, p['indices'])[:, 0].astype(int)
    IB = slim.acc(j, bn, sk['inverseBindMatrices']).reshape(-1, 4, 4).transpose(0, 2, 1).astype(float); ib = None if many else IB[k]
    mine = np.isin(J[np.arange(len(J)), W.argmax(1)], [names.index(q) for q in joint]) if many else (J[np.arange(len(J)), W.argmax(1)] == k); tri = I.reshape(-1, 3); tri = tri[mine[tri].all(1)]; used, inv = np.unique(tri, return_inverse=True)
    if many:
        import probe
        m = probe.M(src); M = m.world(*pose); Q = np.stack([M[q] @ IB[i] for i, q in enumerate(sk['joints'])]).astype(float)
        S = np.einsum('vk,vkij->vij', W[used].astype(float), Q[J[used].astype(int)])
        v = np.einsum('vij,vj->vi', S, np.c_[P[used], np.ones(len(used))])[:, :3]; n = np.einsum('vij,vj->vi', S[:, :3, :3], N[used])
        lo, hi = v.min(0), v.max(0); v = (v - [(lo[0] + hi[0]) / 2, lo[1], (lo[2] + hi[2]) / 2]) * scale + [0, base or 0, 0]
    else:
        v = (np.c_[P[used], np.ones(len(used))] @ ib.T)[:, :3]; n = N[used] @ ib[:3, :3].T
    n = n; n /= np.linalg.norm(n, axis=1, keepdims=True)
    a = np.radians(yaw); R = np.array([[np.cos(a), 0, np.sin(a)], [0, 1, 0], [-np.sin(a), 0, np.cos(a)]]); v = v @ R.T; n = n @ R.T
    out = bytearray(); views = []; accs = []

    def put(arr, typ, comp, mm=False):
        views.append({'buffer': 0, 'byteOffset': len(out), 'byteLength': arr.nbytes}); out.extend(arr.tobytes())
        while len(out) % 4:
            out.append(0)
        x = {'bufferView': len(views) - 1, 'componentType': comp, 'count': len(arr), 'type': typ}
        if mm:
            x['min'], x['max'] = arr.min(0).tolist(), arr.max(0).tolist()
        accs.append(x); return len(accs) - 1
    at = {'POSITION': put(v.astype('<f4'), 'VEC3', 5126, True), 'NORMAL': put(n.astype('<f4'), 'VEC3', 5126), 'TEXCOORD_0': put(U[used].astype('<f4'), 'VEC2', 5126)}
    ix = put(inv.reshape(-1).astype('<u4'), 'SCALAR', 5125); imgs = []
    for raw in slim.images(src):
        views.append({'buffer': 0, 'byteOffset': len(out), 'byteLength': len(raw)}); out.extend(raw); imgs.append({'bufferView': len(views) - 1, 'mimeType': 'image/png'})
        while len(out) % 4:
            out.append(0)
    g = {'asset': {'version': '2.0'}, 'scene': 0, 'scenes': [{'nodes': [0]}], 'nodes': [{'name': joint if isinstance(joint, str) else 'trophee', 'mesh': 0}],
         'meshes': [{'primitives': [{'attributes': at, 'indices': ix, 'material': 0}]}], 'materials': [j['materials'][p['material']]], 'textures': [{'source': i} for i in range(len(imgs))],
         'images': imgs, 'bufferViews': views, 'accessors': accs, 'buffers': [{'byteLength': len(out)}]}
    js = json.dumps(g, separators=(',', ':')).encode(); js += b' ' * (-len(js) % 4)
    open(dst, 'wb').write(struct.pack('<III', 0x46546C67, 2, 28 + len(js) + len(out)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(out), 0x004E4942) + bytes(out))
    print(dst.split('/')[-1], len(tri), 'triangles', v.min(0).round(2), v.max(0).round(2))
