#version 150

in vec2 uv;
in vec4 col;
flat in int genre;
flat in float graine;
flat in float param;
in float loin;

uniform float Temps;

out vec4 fragColor;

float h(vec2 p) {
    p = fract(p * vec2(0.1031, 0.1030));
    p += dot(p, p.yx + 33.33);
    return fract((p.x + p.y) * p.x * 7.13);
}

float n(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(h(i), h(i + vec2(1, 0)), f.x), mix(h(i + vec2(0, 1)), h(i + vec2(1, 1)), f.x), f.y);
}

float fbm(vec2 p) {
    return 0.55 * n(p) + 0.29 * n(p * 2.03 + 7.1) + 0.16 * n(p * 4.1 + 3.7);
}

// black, dark red, red, orange, gold, almost white
vec3 feu(float c) {
    vec3 a = mix(vec3(0.10, 0.0, 0.0), vec3(0.62, 0.045, 0.015), smoothstep(0.0, 0.28, c));
    a = mix(a, vec3(1.0, 0.24, 0.03), smoothstep(0.22, 0.48, c));
    a = mix(a, vec3(1.0, 0.62, 0.14), smoothstep(0.45, 0.72, c));
    return mix(a, vec3(1.0, 0.95, 0.76), smoothstep(0.72, 1.0, c));
}

// big square pixels, as everything in this world
vec2 grille(vec2 p, vec2 k) {
    return (floor(p * k) + 0.5) / k;
}

vec4 flamme(vec2 p, float rangs, bool noire) {
    vec2 q = grille(p, vec2(max(4.0, rangs * 0.24), max(6.0, rangs)));
    float y = q.y, t = Temps * 1.55 + graine * 0.37;
    float penche = 0.42 * y * (n(vec2(y * 1.7 - t * 1.4, graine)) - 0.5) * 2.0;
    float x = q.x + penche;
    float d = fbm(vec2(x * 1.7 + graine * 1.31, y * 2.3 - t * 1.9));
    float large = (0.34 + 0.66 * sqrt(max(0.0, 1.0 - y))) * smoothstep(0.0, 0.10, y + 0.05);
    float c = 1.0 - abs(x) / max(0.02, large * 0.92);
    float f = c * 0.95 + (d - 0.52) * 1.75 - y * 0.62 + 0.10;
    f *= smoothstep(1.0, 0.80, y);
    float a = smoothstep(0.03, 0.17, f);
    if (noire) {
        vec3 k = mix(vec3(0.95, 0.10, 0.03), vec3(0.02, 0.004, 0.008), smoothstep(0.10, 0.30, f));
        return vec4(k, 0.96) * a;
    }
    float chaud = clamp(f * 1.22 + 0.06, 0.0, 1.0);
    vec3 k = feu(chaud);
    return vec4(k * a, a * mix(0.86, 0.94, chaud));
}

vec4 trou(vec2 p, float leve, float force) {
    // p: in radii of the ball. leve: sine of the angle the disc is seen under (over 0: from below)
    vec2 g = grille(p, vec2(26.0));
    float r = length(g), t = Temps;
    float s = max(0.09, abs(leve));
    vec2 q = vec2(g.x + 0.10 * g.y, g.y / s);                      // the disc is a little tilted
    float rho = length(q), an = atan(q.y, q.x);
    // long arms of fire that wind round it: they change slowly along the turn, faster across
    // (the inside turns faster: two layers take turns, each starts again before it is wound too tight)
    float raies = 0.0;
    for (int k = 0; k < 2; k++) {
        float u = fract(t / 16.0 + 0.5 * float(k)), poids = 1.0 - abs(2.0 * u - 1.0);
        float tour = an + 2.6 / max(rho, 1.0) + (u - 0.5) * 16.0 * 1.35 / max(rho, 1.0) + t * 0.10472;
        vec2 cs = vec2(cos(tour), sin(tour));
        raies += poids * (0.58 * n(cs * 1.15 + vec2(rho * 3.4 + 5.0 * float(k), rho * 0.9)) + 0.42 * n(cs * 2.1 + vec2(4.0 + rho * 0.8, rho * 6.2 + 9.0 * float(k))));
    }
    raies = smoothstep(0.24, 0.76, raies);
    float lame = smoothstep(1.28, 1.55, rho) * (1.0 - smoothstep(2.3, 4.15, rho));
    float vif = lame * (0.12 + 0.80 * raies) * (0.92 + 0.30 * cos(an + 0.5)) * mix(1.12, 0.72, smoothstep(1.5, 3.6, rho));
    bool devant = q.y * leve > 0.0;
    vec4 c = vec4(0.0);
    // the air is drunk around it
    float ombre = exp(-max(0.0, r - 1.0) * 1.15) * 0.62 * smoothstep(4.4, 3.0, r);
    c = vec4(vec3(0.05, 0.004, 0.008) * ombre, ombre);
    float halo = exp(-max(0.0, r - 1.0) * 1.7) * 0.55 * smoothstep(4.4, 2.6, r);
    c.rgb += vec3(0.85, 0.14, 0.05) * halo * force;
    vec4 dq = vec4(feu(0.80 * (1.0 - exp(-1.75 * vif))) * smoothstep(0.05, 0.35, vif), smoothstep(0.05, 0.45, vif) * 0.92);
    if (!devant) {
        c = dq + c * (1.0 - dq.a);
    }
    // the light that bends over the top: a crown of fire round the ball
    float cour = exp(-pow((r - 1.20) / 0.115, 2.0)) * (0.62 + 0.55 * n(vec2(g / max(r, 0.01) * 2.6 + vec2(t * 0.5, r * 6.0))));
    c = vec4(feu(clamp(0.35 + 0.70 * cour, 0.0, 1.0)) * cour, cour * 0.92) + c * (1.0 - clamp(cour * 0.92, 0.0, 1.0));
    float boule = 1.0 - step(1.035, r);
    c = mix(c, vec4(0.0, 0.0, 0.0, 1.0), boule);
    float trait = step(0.955, r) * boule + exp(-pow((r - 1.055) / 0.03, 2.0));
    c.rgb = mix(c.rgb, vec3(1.0, 0.90, 0.66), clamp(trait, 0.0, 1.0));
    if (devant) {
        c = dq + c * (1.0 - dq.a);
    }
    return c;
}

vec4 marque(vec2 p, float u, float pressee, float rayon) {
    vec2 q = grille(p, vec2(max(8.0, rayon * 8.0)));
    float r = length(q), an = atan(q.y, q.x), e = 1.0 / max(4.0, rayon * 5.0);
    if (r > 1.0) {
        return vec4(0.0);
    }
    float bord = smoothstep(1.0 - 2.2 * e, 1.0 - 1.2 * e, r);
    float rempli = step(r, u);
    float front = smoothstep(u - 2.6 * e, u - 0.4 * e, r) * rempli;
    float dents = step(0.62, fract(an * 6.0 / 3.14159 + Temps * 0.35)) * step(1.0 - 5.0 * e, r) * step(r, 1.0 - 3.0 * e);
    vec3 k = mix(vec3(0.93, 0.07, 0.03), vec3(1.0, 0.66, 0.16), pressee);
    float bat = 0.80 + 0.20 * sin(Temps * mix(7.0, 24.0, pressee));
    float a = 0.32 + 0.34 * rempli + 0.62 * front + 0.75 * bord * bat + 0.45 * dents;
    a = min(a, 1.0);
    vec3 fond = mix(vec3(0.20, 0.0, 0.0), k, clamp(0.35 * rempli + front + bord + dents, 0.0, 1.0));
    return vec4(fond * a, a * 0.88);
}

vec4 mur(vec2 p, float rangs) {
    vec2 q = vec2((floor(p.x * 6.0) + 0.5) / 6.0, (floor(p.y * max(5.0, rangs)) + 0.5) / max(5.0, rangs));
    float t = Temps * 2.0;
    float haut = 0.42 + 0.62 * fbm(vec2(q.x * 0.95 + graine, t * 0.9));
    float d = fbm(vec2(q.x * 1.35 + graine, q.y * 2.4 - t * 1.6));
    float f = (haut - q.y) * 1.5 + (d - 0.5) * 1.15;
    float a = smoothstep(0.02, 0.20, f);
    return vec4(feu(clamp(f * 0.95 + 0.10, 0.0, 1.0)) * a, a * 0.92);
}

vec4 fissures(vec2 p, float pousse, float chaud, float rayon) {
    vec2 q = grille(p, vec2(max(10.0, rayon * 8.0)));
    float r = length(q), an = atan(q.y, q.x) + 3.14159;
    float N = 9.0, w = 0.0;
    for (int k = 0; k < 2; k++) {
        float a = an + 0.75 * (n(vec2(r * (5.0 + 5.0 * float(k)), graine + 13.0 * float(k))) - 0.5) + float(k) * 0.33;
        float c = floor(a * N / 6.28318), x = fract(a * N / 6.28318) - 0.5;
        float long_ = (0.55 + 0.45 * h(vec2(c, graine + float(k)))) * (k == 0 ? 1.0 : 0.62);
        float e = abs(x) * 6.28318 / N * r;
        float l = 0.052 * (1.0 - r / max(0.05, long_ * pousse));
        w = max(w, smoothstep(l, l * 0.35, e) * step(r, long_ * pousse));
    }
    w = max(w, smoothstep(0.17, 0.05, r) * step(0.05, pousse));
    float bord = w * (0.7 + 0.3 * n(q * 9.0 + Temps * 0.7));
    vec3 k = mix(vec3(0.05, 0.004, 0.004), feu(clamp(chaud * (0.60 + 0.55 * (1.0 - r)), 0.0, 1.0)), smoothstep(0.0, 0.35, chaud));
    return vec4(k * bord, bord * 0.92);
}

void main() {
    vec4 c = vec4(0.0);
    if (genre == 0) {
        c = flamme(uv, param, false) * col.a;
        c.rgb *= col.rgb;
    } else if (genre == 1) {
        float r = dot(uv, uv), f = max(0.0, 1.0 - r);
        f = f * f * col.a;
        c = vec4(col.rgb * f, f * param);
    } else if (genre == 2) {
        c = marque(uv, col.r, col.g, param) * col.a;
    } else if (genre == 3) {
        c = mur(uv, param) * col.a;
        c.rgb *= col.rgb;
    } else if (genre == 4) {
        float x = abs(uv.x), coeur = smoothstep(0.34, 0.16, x), halo = pow(max(0.0, 1.0 - x), 2.4);
        // (param: the bond between him and his dead, a red thread; without it, lightning)
        c = vec4(mix(col.rgb * halo, param > 0.5 ? vec3(1.0, 0.30, 0.16) : vec3(1.0, 0.97, 0.92), coeur), max(coeur, halo * 0.42)) * col.a;
    } else if (genre == 5) {
        c = fissures(uv, col.r, col.g, param) * col.a;
    } else if (genre == 6) {
        vec2 q = vec2(uv.x, (floor(uv.y * param) + 0.5) / param);
        float large = 0.10 + 0.90 * q.y * q.y, d = fbm(vec2(uv.x * 2.1 + graine, q.y * 5.0 + Temps * 6.0));
        float f = (1.0 - abs(uv.x) / large) * 0.9 + (d - 0.5) * 1.3 - (1.0 - q.y) * 0.45;
        float a = smoothstep(0.02, 0.22, f);
        c = vec4(feu(clamp(f * (0.55 + 0.65 * q.y), 0.0, 1.0)) * a, a * 0.92) * col.a;
        c.rgb *= col.rgb;
    } else if (genre == 7) {
        vec2 q = grille(uv, vec2(7.0));
        float r = length(q), f = smoothstep(1.0, 0.35, r + 0.55 * (n(q * 2.6 + graine) - 0.5));
        c = vec4(col.rgb * f, f) * col.a;
    } else if (genre == 8) {
        c = trou(uv, col.r * 2.0 - 1.0, col.g) * col.a;
    } else if (genre == 9) {
        vec2 q = (floor(uv * 6.0) + 0.5) / 6.0;
        float d = fbm(q * 0.55 + vec2(0.0, Temps * 0.12)), f = fbm(q * 1.5 - Temps * 0.25);
        float veine = smoothstep(0.075, 0.0, abs(d - 0.5)) + 0.55 * smoothstep(0.58, 0.85, f);
        c = vec4(mix(vec3(0.10, 0.008, 0.006), feu(clamp(veine, 0.0, 1.0)), smoothstep(0.05, 0.6, veine)), 0.90) * col.a;
        c.rgb *= c.a > 0.0 ? 1.0 : 0.0;
        c.rgb *= 0.90;
    } else if (genre == 10) {
        c = vec4(col.rgb, 1.0) * col.a;
    } else if (genre == 11) {
        c = flamme(uv, param, true) * col.a;
    } else if (genre == 12) {
        vec2 q = (floor(uv * param) + 0.5) / param;
        // basalt, broken: it glows in its cracks and along its edges, never in patches
        float d = n(q * 2.6 + graine), v = smoothstep(0.075, 0.0, abs(d - 0.5));
        float arete = smoothstep(0.36, 0.5, max(abs(q.x - 0.5), abs(q.y - 0.5)));
        v = clamp(v + 0.55 * arete * step(0.45, n(q * 4.0 + graine + 3.0)), 0.0, 1.0);
        vec3 k = mix(vec3(0.085, 0.062, 0.070), vec3(0.165, 0.125, 0.130), n(q * 6.0 + graine));
        k = mix(k, vec3(0.34, 0.060, 0.022), 0.45 * col.a);
        c = vec4(mix(k * col.rgb, feu(0.30 + 0.34 * v) * (0.85 + 0.15 * sin(Temps * 9.0 + graine)), v * col.a), 1.0);
    } else if (genre == 13) {
        float x = abs(uv.x), d = fbm(vec2(uv.y * 0.42 - Temps * 7.0, uv.x * 2.2 + graine)), f = 1.12 - x * (1.05 + 0.75 * d);
        float a = smoothstep(0.02, 0.30, f);
        c = vec4(feu(clamp(f * 1.12, 0.0, 1.0)) * a, a * 0.93) * col.a;
    } else if (genre == 14 || genre == 15) {
        vec2 q = grille(uv, vec2(max(12.0, param)));
        float r = length(q), an = atan(q.y, q.x), R = col.r, e = mix(0.16, 0.05, R);
        float x = (r - R) / e, f = exp(-x * x) * (0.72 + 0.5 * n(vec2(an * 7.0 + graine, r * 9.0 - Temps * 2.0)));
        f *= step(r, 1.0);
        float traine = genre == 15 ? smoothstep(R - 0.34, R, r) * step(r, R) * 0.42 * n(vec2(an * 12.0, r * 14.0 - Temps)) : 0.0;
        f = clamp(f + traine, 0.0, 1.0);
        c = vec4(feu(clamp(f * (0.55 + 0.55 * col.g), 0.0, 1.0)) * smoothstep(0.03, 0.4, f), smoothstep(0.03, 0.5, f) * 0.85) * col.a;
    } else if (genre == 16) {
        // a strip of ground where something is about to fall: uv.y in blocks, param half width
        vec2 q = vec2((floor(uv.x * param * 5.0) + 0.5) / (param * 5.0), (floor(uv.y * 5.0) + 0.5) / 5.0);
        float bord = step(1.0 - 1.6 / (param * 5.0), abs(q.x)), fl = step(0.62, fract((q.y - Temps * mix(5.0, 14.0, col.g)) * 0.16 - abs(q.x) * 0.22));
        vec3 k = mix(vec3(0.93, 0.07, 0.03), vec3(1.0, 0.66, 0.16), col.g);
        float al = clamp(0.26 + 0.34 * step(abs(q.x), col.r) + 0.62 * bord + 0.36 * fl, 0.0, 1.0);
        c = vec4(mix(vec3(0.20, 0.0, 0.0), k, clamp(bord + 0.6 * fl + 0.3 * step(abs(q.x), col.r), 0.0, 1.0)) * al, al * 0.88) * col.a;
    }
    // never a wall of fire on the eyes
    // (what lies on the ground must be seen under one's own feet; what stands up must not be a wall before one's eyes)
    bool couche = genre == 2 || genre == 5 || genre == 9 || genre == 15 || genre == 16;
    c *= couche ? smoothstep(0.25, 1.1, loin) : smoothstep(1.1, 4.8, loin);
    if (c.a + c.r + c.g < 0.004) {
        discard;
    }
    fragColor = c;
}
