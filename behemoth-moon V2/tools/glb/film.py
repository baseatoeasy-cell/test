"""v2.36.0 - strips of an animated GLB, fast: python3 tools/glb/film.py model.glb out.jpg [--view side|front|34|back] [--size 240] [--span 6] [--cols 8] clip:t0-t1/n ..."""
import ctypes, io, os, subprocess, sys
import numpy as np
from PIL import Image, ImageDraw
H = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, H)
import slim, probe
SO = '/tmp/tri.so'
if not os.path.exists(SO) or os.path.getmtime(SO) < os.path.getmtime(H + '/tri.c'):
    subprocess.check_call(['gcc', '-O3', '-march=native', '-ffast-math', '-shared', '-fPIC', '-o', SO, H + '/tri.c', '-lm'])
C = ctypes.CDLL(SO)
VIEW = {'side': (90, 0), '34': (35, 14), 'front': (0, 6), 'back': (180, 8), '34b': (145, 14), 'left': (-90, 0), 'top': (0, 80)}


class Film:
    def __init__(s, path, extra=None):
        s.m = probe.M(path); j, b = s.m.j, s.m.b; s.prims = []; im = slim.images(path) if j.get('textures') else []
        base = j['asset'].get('extras', {}).get('base')
        if base:
            tex = im; s.m = probe.M(os.path.join(os.path.dirname(path), base + '.glb')); clips = probe.M.__new__(probe.M); j, b = s.m.j, s.m.b; im = tex
        o = 0
        for me in j['meshes']:
            for p in me['primitives']:
                n = j['accessors'][p['attributes']['POSITION']]['count']; I = slim.acc(j, b, p['indices'])[:, 0].astype(np.int32) if 'indices' in p else np.arange(n, dtype=np.int32)
                uv = slim.acc(j, b, p['attributes']['TEXCOORD_0']).astype(np.float32) if 'TEXCOORD_0' in p['attributes'] else np.zeros((n, 2), np.float32)
                mat = j['materials'][p['material']]; bc = mat.get('pbrMetallicRoughness', {}).get('baseColorTexture'); em = mat.get('emissiveTexture')
                col = np.asarray(Image.open(io.BytesIO(im[bc['index']])).convert('RGBA')) if bc else np.full((1, 1, 4), 200, np.uint8)
                gl = np.asarray(Image.open(io.BytesIO(im[em['index']])).convert('RGBA').resize(col.shape[1::-1], 0)) if em else np.zeros_like(col)
                s.prims.append((o, n, I, np.ascontiguousarray(uv), np.ascontiguousarray(col), np.ascontiguousarray(gl))); o += n

    def draw(s, clip, t, view='34', size=240, span=6.0, center=(0, None, 0), offset=None):
        v = s.m.verts(clip, t).astype(np.float32); a, b = (np.radians(x) for x in VIEW[view])
        cy = span * 0.42 if center[1] is None else center[1]; v = v - np.array([center[0], cy, center[2]], np.float32)
        Ry = np.array([[np.cos(a), 0, -np.sin(a)], [0, 1, 0], [np.sin(a), 0, np.cos(a)]]); Rx = np.array([[1, 0, 0], [0, np.cos(b), -np.sin(b)], [0, np.sin(b), np.cos(b)]])
        q = (v @ (Rx @ Ry).T).astype(np.float32); k = size / span; P = np.stack([q[:, 0] * k + size / 2, -q[:, 1] * k + size / 2, -q[:, 2] * k], 1).astype(np.float32).copy()
        img = np.full((size, size, 3), 46, np.uint8); z = np.full((size, size), 1e9, np.float32); L = np.array([-0.3, -0.8, -0.52], np.float32)
        gy = int(cy * np.cos(b) * k + size / 2)
        if 0 <= gy < size:
            img[gy:gy + 1] = (90, 100, 70)
        f = lambda x: x.ctypes.data_as(ctypes.c_void_p)
        for o, n, I, uv, col, gl in s.prims:
            C.draw(len(I) // 3, f(I), f(np.ascontiguousarray(P[o:o + n])), f(uv), f(L), f(col), f(gl), col.shape[1], col.shape[0], size, size, f(img), f(z))
        return Image.fromarray(img)


def strip(path, out, shots, view='34', size=240, span=6.0, cols=8, center=(0, None, 0)):
    fm = path if isinstance(path, Film) else Film(path); ims = []
    for c, t in shots:
        for w in view.split(','):
            i = fm.draw(c, t, w, size, span, center); ImageDraw.Draw(i).text((4, 3), f'{c.split(".")[-1]} {t:.2f}', fill=(255, 220, 90)); ims.append(i)
    r = (len(ims) + cols - 1) // cols; o = Image.new('RGB', (cols * size, r * size))
    for k, i in enumerate(ims):
        o.paste(i, (k % cols * size, k // cols * size))
    o.save(out, quality=86); print(out, o.size)


if __name__ == '__main__':
    a = sys.argv[1:]; o = {'view': '34', 'size': '240', 'span': '6', 'cols': '8'}; pos = []
    while a:
        x = a.pop(0)
        if x.startswith('--'):
            o[x[2:]] = a.pop(0)
        else:
            pos.append(x)
    shots = []
    for s in pos[2:]:
        c, r = s.rsplit(':', 1)
        if '/' in r:
            rr, n = r.split('/'); t0, t1 = map(float, rr.split('-')); shots += [(c, float(t)) for t in np.linspace(t0, t1, int(n))]
        else:
            shots.append((c, float(r)))
    strip(pos[0], pos[1], shots, o['view'], int(o['size']), float(o['span']), int(o['cols']))
