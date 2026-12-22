"""v2.35.0 - a still of a GLB (z-buffered, textured, its glow added): item icons and previews. icon(src, size, ...) -> PIL RGBA."""
import io
import numpy as np
from PIL import Image
import slim, probe


def still(src, clip=None, t=0.0, joints_scale=None, textures=None):
    m = probe.M(src); j, bn = m.j, m.b; p = j['meshes'][0]['primitives'][0]
    if j.get('skins'):
        v = m.verts(clip or '', t)
    else:
        v = slim.acc(j, bn, p['attributes']['POSITION']).astype(float)
    uv = slim.acc(j, bn, p['attributes']['TEXCOORD_0']).astype(float); I = slim.acc(j, bn, p['indices'])[:, 0].astype(int).reshape(-1, 3)
    mat = j['materials'][p['material']]; im = textures or slim.images(src)
    col = np.asarray(Image.open(io.BytesIO(im[mat['pbrMetallicRoughness']['baseColorTexture']['index']])).convert('RGBA'), float) / 255
    glow = np.asarray(Image.open(io.BytesIO(im[mat['emissiveTexture']['index']])).convert('RGBA'), float) / 255 if 'emissiveTexture' in mat else None
    return v, uv, I, col, glow


def render(parts, size=256, yaw=-35, pitch=25, span=None, center=None, bg=(0, 0, 0, 0), light=(0.35, 0.85, 0.45), ss=2):
    """parts: list of still() results (each may carry an offset as a 6th item)."""
    a, b = np.radians(yaw), np.radians(pitch)
    R = np.array([[1, 0, 0], [0, np.cos(b), -np.sin(b)], [0, np.sin(b), np.cos(b)]]) @ np.array([[np.cos(a), 0, np.sin(a)], [0, 1, 0], [-np.sin(a), 0, np.cos(a)]])
    allv = np.concatenate([(x[0] + (x[5] if len(x) > 5 else 0)) @ R.T for x in parts]); lo, hi = allv.min(0), allv.max(0)
    c = (lo + hi) / 2 if center is None else R @ np.array(center, float); s = max(hi[0] - lo[0], hi[1] - lo[1]) * 1.04 if span is None else span
    n = size * ss; img = np.zeros((n, n, 4)); img[:] = np.array(bg) / 255.0; z = np.full((n, n), -1e9)
    L = np.array(light) / np.linalg.norm(light)
    for x in parts:
        v, uv, I, col, glow = x[:5]; v = (v + (x[5] if len(x) > 5 else 0)) @ R.T
        X = (v[:, 0] - c[0]) / s * n + n / 2; Y = -(v[:, 1] - c[1]) / s * n + n / 2; Z = v[:, 2]; H, W = col.shape[:2]
        for tri in I:
            xs, ys = X[tri], Y[tri]; x0, x1 = int(max(0, np.floor(xs.min()))), int(min(n - 1, np.ceil(xs.max()))); y0, y1 = int(max(0, np.floor(ys.min()))), int(min(n - 1, np.ceil(ys.max())))
            if x1 < x0 or y1 < y0:
                continue
            d = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
            if abs(d) < 1e-9:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
            w0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / d; w1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / d; w2 = 1 - w0 - w1
            ok = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6); zz = w0 * Z[tri[0]] + w1 * Z[tri[1]] + w2 * Z[tri[2]]
            sub = z[y0:y1 + 1, x0:x1 + 1]; ok &= zz > sub
            if not ok.any():
                continue
            t = w0[..., None] * uv[tri[0]] + w1[..., None] * uv[tri[1]] + w2[..., None] * uv[tri[2]]
            ui = np.clip((t[..., 0] % 1.0 * W).astype(int), 0, W - 1); vi = np.clip((t[..., 1] % 1.0 * H).astype(int), 0, H - 1); q = col[vi, ui]; ok &= q[..., 3] > 0.1
            N = np.cross(v[tri[1]] - v[tri[0]], v[tri[2]] - v[tri[0]]); N = N / max(1e-9, np.linalg.norm(N)); N = N if N[2] > 0 else -N
            sh = 0.5 + 0.55 * max(0, float(N @ L)); rgb = q[..., :3] * sh
            if glow is not None:
                rgb = np.minimum(1, rgb + glow[vi, ui, :3] * glow[vi, ui, 3:])
            sub[ok] = zz[ok]; dst = img[y0:y1 + 1, x0:x1 + 1]; dst[ok, :3] = rgb[ok]; dst[ok, 3] = 1
    out = img.reshape(size, ss, size, ss, 4); al = out[..., 3:].mean((1, 3)); rgb = (out[..., :3] * out[..., 3:]).sum((1, 3)) / np.maximum(1e-6, out[..., 3:].sum((1, 3)))
    return Image.fromarray((np.concatenate([rgb, al], -1) * 255).round().astype('u1'), 'RGBA')
