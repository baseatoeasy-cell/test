"""v2.33.0 - the Vesh elytra's wings, redone: one painted dragon wing (membranes with scalloped trailing edge, grey
finger bones, ember veins) on a 256x256 texture, plus its glow. The mesh that folds, spreads and beats it is built in
VeshWingsMesh.java from the same keypoints (SPREAD below, in blocks: u outward from the shoulder, v up)."""
import math, sys, cairocffi as cairo

SPREAD = {  # mesh vertices of the spread wing
    'S': (0.0, 0.03), 'E': (0.42, 0.25), 'W': (0.85, 0.45),
    'T1': (1.56, 0.31), 'T2': (1.46, -0.30), 'T3': (1.10, -0.80), 'T4': (0.62, -1.05), 'B': (0.02, -0.80)}
BONES = [((0.0, 0.0), (0.42, 0.22), 10, 9), ((0.42, 0.22), (0.85, 0.42), 9, 8),
         ((0.85, 0.42), (1.56, 0.30), 7, 2.5), ((0.85, 0.42), (1.46, -0.30), 6, 2),
         ((0.85, 0.42), (1.10, -0.80), 6, 2), ((0.85, 0.42), (0.62, -1.05), 5, 2)]
N = 256

def px(p):
    return 8 + p[0] * 150, 12 + (0.48 - p[1]) * 150

def toward(a, b, f):
    return a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f

def membrane(ctx):
    P = SPREAD
    ctx.move_to(*px(P['S']))
    for k in ('E', 'W', 'T1'):
        ctx.line_to(*px(P[k]))
    for a, b, f in (('T1', 'T2', .30), ('T2', 'T3', .30), ('T3', 'T4', .28), ('T4', 'B', .22)):
        mid = toward(P[a], P[b], .5)
        c = toward(mid, P['W'], f)
        x0, y0 = px(P[a]); cx, cy = px(c); x1, y1 = px(P[b])
        ctx.curve_to(x0 + (cx - x0) * 2 / 3, y0 + (cy - y0) * 2 / 3, x1 + (cx - x1) * 2 / 3, y1 + (cy - y1) * 2 / 3, x1, y1)
    ctx.close_path()

def taper(ctx, a, b, w0, w1):
    (x0, y0), (x1, y1) = px(a), px(b)
    d = math.hypot(x1 - x0, y1 - y0); nx, ny = -(y1 - y0) / d, (x1 - x0) / d
    ctx.move_to(x0 + nx * w0 / 2, y0 + ny * w0 / 2); ctx.line_to(x1 + nx * w1 / 2, y1 + ny * w1 / 2)
    ctx.line_to(x1 - nx * w1 / 2, y1 - ny * w1 / 2); ctx.line_to(x0 - nx * w0 / 2, y0 - ny * w0 / 2); ctx.close_path()

def rgb(h, a=1.0):
    return int(h[1:3], 16) / 255, int(h[3:5], 16) / 255, int(h[5:7], 16) / 255, a

def paint(out, glow_out):
    import random
    random.seed(7)
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, N, N); c = cairo.Context(s)
    W = SPREAD['W']
    # membrane: dark crimson at the body, bright scarlet to the edge
    membrane(c)
    g = cairo.RadialGradient(*px((0.1, 0.2)), 10, *px((0.1, 0.2)), 250)
    g.add_color_stop_rgba(0, *rgb('#560c10')); g.add_color_stop_rgba(.45, *rgb('#8a1719'))
    g.add_color_stop_rgba(.8, *rgb('#bf2622')); g.add_color_stop_rgba(1, *rgb('#e84a33'))
    c.set_source(g); c.fill_preserve()
    c.save(); c.clip()
    # veins fanning from the wrist and the elbow
    for (o, targets) in ((W, [(1.5, 0.0), (1.3, -0.55), (0.9, -0.95), (0.35, -0.95)]), ((0.42, 0.22), [(0.3, -0.8), (0.15, -0.6)])):
        for t in targets:
            for k in range(3):
                q = (t[0] + random.uniform(-.12, .12), t[1] + random.uniform(-.1, .1))
                c.move_to(*px(o)); m = toward(o, q, .5)
                c.curve_to(*px((m[0] + random.uniform(-.06, .06), m[1] + random.uniform(-.06, .06))), *px(m), *px(q))
                c.set_source_rgba(*rgb('#3d080b', .45)); c.set_line_width(1.2); c.stroke()
    # mottling
    for _ in range(420):
        x, y = random.uniform(0, N), random.uniform(0, N)
        c.arc(x, y, random.uniform(.6, 1.8), 0, 6.3)
        c.set_source_rgba(*rgb(random.choice(['#a73524', '#891b18', '#e84a33']), .35)); c.fill()
    # ember streaks along the fingers (the icon's orange)
    for a, b, w0, w1 in BONES[2:]:
        for off in (7.5, -7.5):
            (x0, y0), (x1, y1) = px(a), px(b)
            d = math.hypot(x1 - x0, y1 - y0); nx, ny = -(y1 - y0) / d * off, (x1 - x0) / d * off
            c.move_to(x0 + nx * .4, y0 + ny * .4); c.line_to(x1 + nx * .2, y1 + ny * .2)
            c.set_source_rgba(*rgb('#ff6a1e', .75)); c.set_line_width(2.6); c.stroke()
    c.restore()
    # dark rim, thicker on the trailing edge
    membrane(c); c.set_source_rgba(*rgb('#2a0507')); c.set_line_width(3.0); c.stroke()
    # bones: outline, grey, light ridge
    for a, b, w0, w1 in BONES:
        taper(c, a, b, w0 + 3, w1 + 3); c.set_source_rgba(*rgb('#18161a')); c.fill()
    for a, b, w0, w1 in BONES:
        taper(c, a, b, w0, w1); c.set_source_rgba(*rgb('#68636c')); c.fill()
        taper(c, a, b, w0 * .38, w1 * .38); c.set_source_rgba(*rgb('#8f8a91')); c.fill()
    for j, r in (((0.42, 0.22), 6.5), (W, 6.0)):
        c.arc(*px(j), r + 1.5, 0, 6.3); c.set_source_rgba(*rgb('#18161a')); c.fill()
        c.arc(*px(j), r, 0, 6.3); c.set_source_rgba(*rgb('#8f8a91')); c.fill()
    # the wrist claw and the shoulder clasp
    x, y = px(W)
    c.move_to(x - 2, y - 3); c.curve_to(x + 1, y - 10, x + 7, y - 11, x + 12, y - 9); c.curve_to(x + 7, y - 7, x + 4, y - 4, x + 4, y + 1)
    c.close_path(); c.set_source_rgba(*rgb('#18161a')); c.fill_preserve(); c.set_source_rgba(*rgb('#b76b49')); c.set_line_width(1); c.stroke()
    c.arc(*px((0.0, 0.0)), 7, 0, 6.3); c.set_source_rgba(*rgb('#18161a')); c.fill()
    c.arc(*px((0.0, 0.0)), 5, 0, 6.3); c.set_source_rgba(*rgb('#ff9566')); c.fill()
    # v2.34.0 - the bone strip for the 3D finger bones (u 160..250, v 244..254): dark edges, grey, light ridge
    g2 = cairo.LinearGradient(0, 244, 0, 254)
    for t, col in ((0, '#18161a'), (0.18, '#5d5a63'), (0.45, '#8f8a91'), (0.6, '#a9a4ad'), (0.82, '#68636c'), (1, '#18161a')):
        g2.add_color_stop_rgba(t, *rgb(col))
    c.rectangle(160, 244, 90, 10); c.set_source(g2); c.fill()
    s.write_to_png(out)
    # glow: the ember streaks and a faint warmth along the trailing edge
    gsurf = cairo.ImageSurface(cairo.FORMAT_ARGB32, N, N); c = cairo.Context(gsurf)
    membrane(c); c.save(); c.clip()
    for a, b, w0, w1 in BONES[2:]:
        for off in (7.5, -7.5):
            (x0, y0), (x1, y1) = px(a), px(b)
            d = math.hypot(x1 - x0, y1 - y0); nx, ny = -(y1 - y0) / d * off, (x1 - x0) / d * off
            c.move_to(x0 + nx * .4, y0 + ny * .4); c.line_to(x1 + nx * .2, y1 + ny * .2)
            c.set_source_rgba(*rgb('#ff6a1e', .8)); c.set_line_width(1.6); c.stroke()
    c.restore()
    x, y = px((0.0, 0.0)); c.arc(x, y, 4, 0, 6.3); c.set_source_rgba(*rgb('#ff9566', .9)); c.fill()
    gsurf.write_to_png(glow_out)

if __name__ == '__main__':
    paint(sys.argv[1], sys.argv[2])
