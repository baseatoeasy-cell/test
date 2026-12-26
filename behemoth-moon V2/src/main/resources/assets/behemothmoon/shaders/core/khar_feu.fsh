#version 150

in vec2 uv;
in vec4 col;
flat in int genre;
flat in float graine;
flat in float param;
in float loin;

uniform sampler2D Sampler0;   // noise (joins on all sides): r smooth, g ridges, b wide, a fine ridges
uniform float Temps;

// how hard he fights changes the colour of all that is his. 0: his own fire; 1: blood (hard); 2: violet (the nightmare)
uniform float Teinte;

vec3 teinter(vec3 c) {
    float m = max(c.r, max(c.g, c.b));
    if (Teinte < 0.01 || m < 1.0e-5) {
        return c;
    }
    float blanc = smoothstep(0.30, 0.95, min(c.r, min(c.g, c.b)) / m);
    vec3 sang = mix(vec3(c.r * 1.03, c.g * 0.46, c.b * 0.55 + 0.03 * c.r), c * vec3(1.0, 0.80, 0.78), blanc);
    // (what was dark red goes to dark violet, orange to a violet red, gold to violet fire)
    float q = clamp(1.9 * c.g / m, 0.0, 1.0);
    vec3 nuit = mix(vec3(c.r * (0.47 + 0.46 * q), 0.012 * c.r + 0.27 * c.g, c.r * (0.84 - 0.16 * q) + 0.22 * c.g), c * vec3(0.98, 0.80, 1.05), blanc);
    return Teinte < 1.0 ? mix(c, sang, Teinte) : mix(sang, nuit, Teinte - 1.0);
}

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
    return texture(Sampler0, p * 0.25).r;
}

vec4 br(float x, float y) {
    return texture(Sampler0, vec2(x, y));
}

// black, dark red, red, orange, gold, almost white
vec3 feu(float c) {
    vec3 a = mix(vec3(0.14, 0.0, 0.008), vec3(0.70, 0.022, 0.012), smoothstep(0.0, 0.26, c));
    a = mix(a, vec3(1.0, 0.14, 0.016), smoothstep(0.20, 0.44, c));
    a = mix(a, vec3(1.0, 0.47, 0.06), smoothstep(0.42, 0.66, c));
    a = mix(a, vec3(1.0, 0.80, 0.34), smoothstep(0.64, 0.84, c));
    return mix(a, vec3(1.0, 0.97, 0.88), smoothstep(0.84, 1.0, c));
}

// (his light is not made of squares: only his stones are)
float net(float seuil, float x) {
    float w = max(fwidth(x), 1.0e-4);
    return smoothstep(seuil - w, seuil + w, x);
}

vec4 flamme(vec2 p, float rangs, bool noire) {
    // p.x from -1 to 1, p.y from the foot (0) to the tip (1). rangs: how tall it is (about 6 to a block)
    float y = p.y, t = Temps, g = graine * 0.137, haut = clamp(rangs / 14.0, 0.7, 2.0);
    vec2 w = br(p.x * 0.09 + g, y * 0.10 * haut - t * 0.40).rb - 0.5;
    vec2 z = br(p.x * 0.22 + g * 1.7, y * 0.24 * haut - t * 0.85).br - 0.5;
    float x = p.x + (w.x * 1.15 + z.x * 0.55) * y * (1.15 - 0.35 * y);
    float r1 = br(x * 0.20 + g, y * 0.085 * haut - t * 0.52).g, r2 = br(x * 0.46 + g * 2.3, y * 0.19 * haut - t * 1.05).a, r3 = br(x * 0.31 + g + 0.4, y * 0.13 * haut - t * 0.70).r;
    float bas = 1.0 - min(y / 0.26, 1.0);
    float large = (0.06 + 0.86 * pow(max(0.0, 1.0 - y), 0.80)) * sqrt(max(0.0, 1.0 - bas * bas)) + 0.02;
    float c = 1.0 - abs(x) / max(0.02, large);
    float coupe = 0.40 * r1 + 0.18 * r2 + 0.55 * r3;
    float f = min(c * 1.25, 0.62 + 0.38 * c) + (coupe - 0.55) * (0.60 + 1.95 * y) - 0.40 * y;
    f *= smoothstep(1.0, 0.90, y) * smoothstep(1.0, 0.86, abs(p.x));
    float a = smoothstep(0.02, 0.13, f);
    if (noire) {
        vec3 k = mix(vec3(1.0, 0.10, 0.03), vec3(0.018, 0.002, 0.006), smoothstep(0.10, 0.42, f + 0.30 * (r2 - 0.4)));
        return vec4(k, 0.96) * a;
    }
    float vif = clamp(0.16 + 0.52 * f + 0.40 * r1 * r1 + 0.26 * r2 * (1.0 - y) + 0.20 * c * (1.0 - y), 0.0, 1.0) * mix(1.06, 0.74, y);
    return vec4(feu(vif) * a, a * mix(0.72, 0.95, vif));
}

vec4 trou(vec2 p, float leve, float force) {
    // p: in radii of the ball. leve: sine of the angle the disc is seen under (over 0: from below)
    vec2 g = p;
    float r = length(g), t = Temps;
    float s = max(0.09, abs(leve));
    vec2 q = vec2(g.x + 0.10 * g.y, g.y / s);                      // the disc is a little tilted
    float rho = length(q), an = atan(q.y, q.x);
    // long arms of fire that wind round it: they change slowly along the turn, faster across
    // (the inside turns faster: two layers take turns, each starts again before it is wound too tight)
    float raies = 0.0, fins = 0.0;
    for (int k = 0; k < 2; k++) {
        float u = fract(t / 16.0 + 0.5 * float(k)), poids = 1.0 - abs(2.0 * u - 1.0);
        float tour = an + 2.6 / max(rho, 1.0) + (u - 0.5) * 16.0 * 1.35 / max(rho, 1.0) + t * 0.10472;
        vec2 cs = vec2(cos(tour), sin(tour));
        raies += poids * (0.58 * n(cs * 1.15 + vec2(rho * 3.4 + 5.0 * float(k), rho * 0.9)) + 0.42 * n(cs * 2.1 + vec2(4.0 + rho * 0.8, rho * 6.2 + 9.0 * float(k))));
    }
    for (int k = 0; k < 2; k++) {
        float u = fract(t / 11.0 + 0.5 * float(k)), poids = 1.0 - abs(2.0 * u - 1.0);
        float tour = an / 6.2831853 + (2.6 + (u - 0.5) * 13.0) / 6.2831853 / max(rho, 1.0) + t * 0.022;
        // (the seam of the angle: the texture joins on itself every whole turn)
        fins += poids * textureLod(Sampler0, vec2(rho * 0.55 + 0.37 * float(k), tour * 2.0), 0.0).g;
    }
    raies = smoothstep(0.24, 0.76, raies) * (0.72 + 0.62 * fins);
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
    float boule = 1.0 - net(1.035, r);
    c = mix(c, vec4(0.0, 0.0, 0.0, 1.0), boule);
    float trait = net(0.955, r) * boule + exp(-pow((r - 1.055) / 0.03, 2.0));
    c.rgb = mix(c.rgb, vec3(1.0, 0.90, 0.66), clamp(trait, 0.0, 1.0));
    if (devant) {
        c = dq + c * (1.0 - dq.a);
    }
    return c;
}

vec4 marque(vec2 p, float u, float pressee, float rayon) {
    float r = length(p), an = atan(p.y, p.x), e = 1.0 / max(4.0, rayon * 5.0);
    if (r > 1.0) {
        return vec4(0.0);
    }
    float grain = br(p.x * rayon * 0.055 + 0.3, p.y * rayon * 0.055 - Temps * 0.05).g;
    float bord = smoothstep(1.0 - 1.9 * e, 1.0 - 1.2 * e, r) * (1.0 - net(1.0 - 0.25 * e, r)) + 0.30 * smoothstep(1.0 - 9.0 * e, 1.0, r);
    float rempli = 1.0 - net(u, r);
    float front = smoothstep(u - 4.6 * e, u, r) * rempli;
    float dents = net(0.62, abs(fract(an * 6.0 / 3.14159 + Temps * 0.35) * 2.0 - 1.0)) * net(1.0 - 4.6 * e, r) * (1.0 - net(1.0 - 3.2 * e, r));
    vec3 k = mix(vec3(0.96, 0.05, 0.02), vec3(1.0, 0.68, 0.18), pressee);
    float bat = 0.80 + 0.20 * sin(Temps * mix(7.0, 24.0, pressee));
    float a = clamp(0.20 + 0.20 * rempli + 0.34 * rempli * grain + 0.62 * front + 0.85 * bord * bat + 0.55 * dents, 0.0, 1.0);
    vec3 fond = mix(vec3(0.22, 0.0, 0.0), k, clamp(0.22 * rempli + 0.45 * grain * rempli + front + bord + dents, 0.0, 1.0));
    return vec4(fond * a, a * 0.86);
}

vec4 mur(vec2 p, float rangs) {
    // p.x in blocks along it, p.y from 0 to 1
    float t = Temps, haut = clamp(rangs / 14.0, 0.6, 2.0), g = graine * 0.137, y = p.y;
    vec2 w = br(p.x * 0.045 + g, y * 0.10 * haut - t * 0.42).rb - 0.5;
    float x = p.x + (w.x * 2.4) * y;
    float r1 = br(x * 0.075 + g, y * 0.075 * haut - t * 0.50).g, r2 = br(x * 0.19 + g, y * 0.17 * haut - t * 1.0).a, r3 = br(x * 0.115 + g + 0.4, y * 0.11 * haut - t * 0.66).r, l = br(p.x * 0.052 + g, t * 0.12).r;
    float coupe = 0.40 * r1 + 0.18 * r2 + 0.55 * r3;
    float f = (0.38 + 0.52 * l - y) * 1.25 + (coupe - 0.52) * (0.55 + 1.35 * y);
    f *= smoothstep(1.0, 0.85, y);
    float a = smoothstep(0.02, 0.14, f);
    float vif = clamp(0.12 + 0.52 * f + 0.34 * r1 * r1 + 0.20 * r2 * (1.0 - y), 0.0, 1.0) * mix(1.06, 0.74, y);
    return vec4(feu(vif) * a, a * mix(0.72, 0.93, vif));
}

vec4 fissures(vec2 p, float pousse, float chaud, float rayon) {
    vec2 q = p + (br(p.x * rayon * 0.12, p.y * rayon * 0.12).rb - 0.5) * 0.10;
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
    float lueur = exp(-r * 3.2) * 0.30 * chaud * smoothstep(1.0, 0.7, r);
    vec3 k = mix(vec3(0.05, 0.004, 0.004), feu(clamp(chaud * (0.60 + 0.55 * (1.0 - r)), 0.0, 1.0)), smoothstep(0.0, 0.35, chaud));
    return vec4(k * bord + vec3(0.9, 0.12, 0.02) * lueur * (1.0 - bord), bord * 0.92);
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
        // the wake of what falls: uv.y 0 at the tail, 1 at the head
        float t = Temps, y = uv.y, l = clamp(param / 24.0, 0.5, 2.0);
        vec2 w = br(uv.x * 0.10 + graine * 0.137, y * 0.16 * l + t * 0.9).rb - 0.5;
        float x = uv.x + w.x * 1.1 * (1.0 - y), large = 0.05 + 0.90 * y * y * (1.0 - 0.35 * smoothstep(0.88, 1.0, y));
        float r1 = br(x * 0.18 + graine * 0.137, y * 0.10 * l + t * 0.95).g, r2 = br(x * 0.44 + graine * 0.21, y * 0.24 * l + t * 1.9).a, r3 = br(x * 0.27, y * 0.16 * l + t * 1.3 + graine * 0.3).r;
        float c = 1.0 - abs(x) / large, f = min(c * 1.3, 0.6 + 0.4 * c) + (0.40 * r1 + 0.18 * r2 + 0.55 * r3 - 0.55) * (1.8 - 1.2 * y) - 0.42 * (1.0 - y);
        f *= smoothstep(1.0, 0.94, y) * smoothstep(0.0, 0.12, y);
        float a = smoothstep(0.02, 0.15, f), vif = clamp(0.12 + 0.56 * f + 0.32 * r1 * r1 + 0.30 * y * y, 0.0, 1.0);
        c = 0.0;
        fragColor = vec4(feu(vif) * a, a * mix(0.70, 0.93, vif)) * col.a;
        fragColor.rgb *= col.rgb;
        fragColor *= smoothstep(1.1, 4.8, loin);
        fragColor.rgb = teinter(fragColor.rgb);
        if (fragColor.a + fragColor.r < 0.004) {
            discard;
        }
        return;
    } else if (genre == 7) {
        float r = length(uv), f = smoothstep(1.0, 0.10, r + 0.95 * (br(uv.x * 0.17 + graine * 0.137, uv.y * 0.17 - Temps * 0.05).r - 0.5));
        c = vec4(col.rgb * f, f) * col.a;
    } else if (genre == 8) {
        // (param: how much its disc is gathered around it, for a door that opens right before the eyes)
        float r = length(uv);
        c = trou(param > 0.0 && r > 1.0 ? uv * (1.0 + (r - 1.0) * param) / r : uv, col.r * 2.0 - 1.0, col.g) * col.a;
    } else if (genre == 9) {
        // ground that burns: a crust, and the fire that shows between its plates
        vec2 q = uv + (br(uv.x * 0.031, uv.y * 0.031).rb - 0.5) * 3.0;
        float v = br(q.x * 0.092, q.y * 0.092 + Temps * 0.010).g, fin = br(q.x * 0.11, q.y * 0.11 - Temps * 0.02).a, chaud = br(q.x * 0.020 + 0.3, q.y * 0.020 - Temps * 0.045).r;
        float veine = clamp(smoothstep(0.42, 0.95, v) * (0.45 + 0.9 * chaud) + 0.35 * fin * chaud * chaud, 0.0, 1.0);
        c = vec4(mix(vec3(0.075, 0.010, 0.010), feu(clamp(0.18 + 0.66 * veine, 0.0, 1.0)), smoothstep(0.08, 0.55, veine)), 0.92) * col.a;
        if (param > 0.0) {
            // (a trail: param blocks wide, graine / 8 long; it is eaten away along its edges, never cut straight)
            float bord = min(min(uv.x, param - uv.x), min(uv.y, graine / 8.0 - uv.y));
            float ronge = br(uv.x * 0.13 + 0.2, uv.y * 0.13).r * 0.62 + br(uv.x * 0.37, uv.y * 0.37 + 0.5).a * 0.30;
            c *= smoothstep(0.0, 0.22, bord - ronge * min(0.85, 0.30 * param));
        }
    } else if (genre == 10) {
        // a spark: a point of light, not a square
        float r = length(uv.x * uv.x <= 1.0 && abs(uv.y) <= 1.0 ? uv : vec2(uv.x, 0.0)), f = smoothstep(1.0, 0.15, r);
        c = vec4(mix(col.rgb, vec3(1.0, 0.95, 0.82), 0.6 * f * f) * f, f * 0.8) * col.a;
    } else if (genre == 11) {
        c = flamme(uv, param, true) * col.a;
    } else if (genre == 12) {
        // basalt, broken: it glows in its cracks and along its edges, never in patches
        vec2 q = uv, g = vec2(graine * 0.137, graine * 0.211);
        float e = clamp(param / 14.0, 0.35, 1.0);
        vec4 b1 = texture(Sampler0, q * 0.22 * e + g), b2 = texture(Sampler0, q * 0.75 * e + g.yx);
        float v = smoothstep(0.66, 0.96, b1.g) * (0.55 + 0.6 * b2.r);
        float arete = smoothstep(0.33, 0.5, max(abs(q.x - 0.5), abs(q.y - 0.5)));
        v = clamp(v + 0.75 * arete * smoothstep(0.42, 0.70, b2.r), 0.0, 1.0);
        vec3 k = mix(vec3(0.050, 0.036, 0.042), vec3(0.190, 0.145, 0.145), 0.65 * b2.r + 0.35 * b1.b);
        k = mix(k, vec3(0.34, 0.050, 0.018), 0.40 * col.a);
        c = vec4(mix(k * col.rgb, feu(0.34 + 0.52 * v) * (0.88 + 0.12 * sin(Temps * 9.0 + graine)), v * col.a), 1.0);
    } else if (genre == 13) {
        float t = Temps, x = uv.x + 0.30 * (br(uv.y * 0.035 - t * 0.9, 0.2 + graine * 0.137).r - 0.5), y = uv.y;
        float r1 = br(x * 0.20 + graine * 0.137, y * 0.028 - t * 1.15).g, r2 = br(x * 0.52, y * 0.070 - t * 2.1).a, r3 = br(x * 0.30 + 0.4, y * 0.045 - t * 1.6).r;
        float f = 1.08 - abs(x) * 1.25 + (0.35 * r1 + 0.20 * r2 + 0.5 * r3 - 0.5) * (0.25 + 1.5 * abs(x));
        f *= smoothstep(1.0, 0.86, abs(uv.x));
        float a = smoothstep(0.02, 0.18, f);
        c = vec4(feu(clamp(0.10 + 0.86 * f + 0.18 * r1, 0.0, 1.0)) * a, a * 0.93) * col.a;
    } else if (genre == 14 || genre == 15) {
        vec2 q = uv;
        float r = length(q), an = atan(q.y, q.x), R = col.r, e = mix(0.13, 0.042, R);
        R += 0.030 * (n(vec2(cos(an), sin(an)) * 6.0 + graine + Temps) - 0.5);
        float x = (r - R) / e, f = exp(-x * x) * (0.72 + 0.5 * n(vec2(cos(an), sin(an)) * 11.0 + vec2(graine, r * 9.0 - Temps * 2.0)));
        f *= step(r, 1.0);
        float traine = genre == 15 ? smoothstep(R - 0.34, R, r) * step(r, R) * 0.42 * n(vec2(cos(an), sin(an)) * 20.0 + vec2(r * 6.0 - Temps, graine)) : 0.0;
        f = clamp(f + traine, 0.0, 1.0);
        c = vec4(feu(clamp(f * (0.55 + 0.55 * col.g), 0.0, 1.0)) * smoothstep(0.03, 0.4, f), smoothstep(0.03, 0.5, f) * 0.85) * col.a;
    } else if (genre == 16) {
        // a strip of ground where something is about to fall: uv.y in blocks, param half width
        vec2 q = uv;
        float bord = net(1.0 - 0.9 / (param * 5.0), abs(q.x)), fl = net(0.62, fract((q.y - Temps * mix(5.0, 14.0, col.g)) * 0.16 - abs(q.x) * 0.22));
        vec3 k = mix(vec3(0.93, 0.07, 0.03), vec3(1.0, 0.66, 0.16), col.g);
        float al = clamp(0.26 + 0.34 * step(abs(q.x), col.r) + 0.62 * bord + 0.36 * fl, 0.0, 1.0);
        c = vec4(mix(vec3(0.20, 0.0, 0.0), k, clamp(bord + 0.6 * fl + 0.3 * step(abs(q.x), col.r), 0.0, 1.0)) * al, al * 0.88) * col.a;
    } else if (genre == 17) {
        // a puff of breath, rolling on itself. col.r: its age, white at the mouth, dark red when it comes apart
        float t = Temps, r = length(uv), g = graine * 0.137, vieux = col.r;
        vec2 w = br(uv.x * 0.10 + g, uv.y * 0.10 - t * 0.35).rb - 0.5;
        vec2 q = uv + w * 0.75;
        float r1 = br(q.x * 0.19 + g, q.y * 0.19 - t * 0.55).g, r2 = br(q.x * 0.47 - g, q.y * 0.47 - t * 1.0).a, r3 = br(q.x * 0.24 + g * 1.7, q.y * 0.24 + t * 0.40).r;
        float f = 0.92 - 1.18 * length(q) + (0.36 * r1 + 0.16 * r2 + 0.62 * r3 - 0.56) * (0.75 + 1.10 * vieux);
        f *= smoothstep(1.0, 0.80, r);
        float a = smoothstep(0.02, 0.20, f), vif = clamp(0.40 + 0.46 * f + 0.34 * r1 * r1 + 0.14 * r2 - 0.44 * vieux, 0.0, 1.0);
        c = vec4(feu(vif) * a, a * mix(0.62, 0.90, vif)) * col.a;
    }
    // never a wall of fire on the eyes
    // (what lies on the ground must be seen under one's own feet; what stands up must not be a wall before one's eyes)
    bool couche = genre == 2 || genre == 5 || genre == 9 || genre == 15 || genre == 16;
    float pres = couche ? smoothstep(0.25, 1.1, loin) : smoothstep(1.1, 4.8, loin);
    // (what thins out before the eyes goes to embers: thinned yellow turns to a grey veil)
    c.rgb *= couche || genre == 7 || genre == 12 ? vec3(1.0) : mix(vec3(0.85, 0.16, 0.05), vec3(1.0), pres * pres);
    c *= pres;
    if (c.a + c.r + c.g < 0.004) {
        discard;
    }
    fragColor = vec4(teinter(c.rgb), c.a);
}
