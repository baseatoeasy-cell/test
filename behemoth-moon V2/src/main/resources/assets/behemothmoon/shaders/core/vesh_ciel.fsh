#version 150

// The night of Vesh: a sky of its own, and the moon that Khar'Zuul has dragged here.
in vec3 dir;

uniform float Temps;
// how much of the world's own sky it hides
uniform float Force;
// towards its middle; its radius (radians)
uniform vec3 Lune;
uniform float Rayon;
// where the last beat of its heart has got to (0 to 1.7 radii), and how much life is left in it (1 to 0)
uniform float Pouls;
uniform float Vie;
// 0: whole; to 1: it breaks
uniform float Eclat;

// under a shader pack: painted over its finished picture, behind what it drew (Sampler0: the depth), and over the furthest of it
uniform sampler2D Sampler0;
uniform float Pack;
uniform mat4 InvProj;
uniform vec2 Ecran;
uniform vec2 Loin;

out vec4 fragColor;

float derriere() {
    if (Pack < 0.5) {
        return 1.0;
    }
    float z = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).r;
    if (z >= 1.0) {
        return 1.0;
    }
    vec4 v = InvProj * vec4(gl_FragCoord.xy / Ecran * 2.0 - 1.0, z * 2.0 - 1.0, 1.0);
    return smoothstep(Loin.x, Loin.y, length(v.xyz / v.w));
}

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

float fbm(vec2 p, int o) {
    float s = 0.0, a = 0.5;
    for (int k = 0; k < o; k++) {
        s += a * n(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 4.7;
        a *= 0.5;
    }
    return s;
}

vec3 h3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

float n3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec4 a = vec4(h3(i).x, h3(i + vec3(1, 0, 0)).x, h3(i + vec3(0, 1, 0)).x, h3(i + vec3(1, 1, 0)).x);
    vec4 b = vec4(h3(i + vec3(0, 0, 1)).x, h3(i + vec3(1, 0, 1)).x, h3(i + vec3(0, 1, 1)).x, h3(i + vec3(1, 1, 1)).x);
    a = mix(a, b, f.z);
    a.xy = mix(a.xy, a.zw, f.y);
    return mix(a.x, a.y, f.x);
}

// the two nearest stones: their edges are the cracks
vec3 pierres(vec3 p) {
    vec3 i = floor(p);
    float a = 9.0, b = 9.0, id = 0.0;
    for (int x = -1; x < 2; x++) {
        for (int y = -1; y < 2; y++) {
            for (int z = -1; z < 2; z++) {
                vec3 c = i + vec3(x, y, z), r = h3(c), q = c + r - p;
                float d = dot(q, q);
                if (d < a) {
                    b = a;
                    a = d;
                    id = r.x;
                } else if (d < b) {
                    b = d;
                }
            }
        }
    }
    return vec3(sqrt(a), sqrt(b), id);
}

// violet, blood, rose, white: the heat of Vesh
vec3 feu(float k) {
    k = clamp(k, 0.0, 1.6);
    vec3 a = vec3(0.060, 0.001, 0.095), b = vec3(0.50, 0.006, 0.13), c = vec3(2.2, 0.10, 0.10), d = vec3(3.6, 1.20, 0.55);
    return k < 0.33 ? a * k / 0.33 : k < 0.66 ? mix(a, b, (k - 0.33) / 0.33) : k < 1.0 ? mix(b, c, (k - 0.66) / 0.34) : mix(c, d, (k - 1.0) / 0.6);
}

void main() {
    float place = derriere();
    if (place <= 0.004) {
        discard;
    }
    vec3 d = normalize(dir);
    vec3 ld = normalize(cross(vec3(0, 1, 0), Lune)), lh = cross(Lune, ld);
    float c = dot(d, Lune), ang = acos(clamp(c, -1.0, 1.0)), t = Temps;
    vec2 X = c < 0.0 ? vec2(9.0) : vec2(dot(d, ld), dot(d, lh)) / Rayon;
    float q = length(X), up = clamp(d.y, 0.0, 1.0), ici = smoothstep(-0.16, 0.10, Lune.y), vif = (0.55 + 0.45 * Vie) * ici;
    // the sky: violet above, blood on the horizon, its own light all round it
    vec3 s = mix(vec3(0.30, 0.012, 0.030), vec3(0.010, 0.001, 0.046), pow(up, 0.50));
    s = mix(s, vec3(0.060, 0.002, 0.072), smoothstep(0.0, 0.30, up) * 0.45) * (0.45 + 0.55 * vif);
    s += vif * vec3(0.62, 0.012, 0.105) * 0.78 * exp(-ang * 2.7) + vif * vec3(1.5, 0.09, 0.14) * 0.60 * mix(exp(-max(0.0, ang - Rayon) * 8.0), exp(-ang * 4.2) * (1.0 - 0.7 * Eclat), smoothstep(0.02, 0.35, Eclat));
    if (d.y > 0.02) {
        vec2 p = d.xz * 0.9 / (d.y + 0.10);
        vec2 v = vec2(p.x * 1.6 + t * 0.012, p.y * 2.4);
        float m0 = fbm(v * 1.3 + vec2(fbm(v * 1.9, 3), 0.0) + 0.006 * t, 5), m = smoothstep(0.44, 0.72, m0) * smoothstep(0.02, 0.16, d.y);
        float bord = smoothstep(0.42, 0.53, m0) * (1.0 - smoothstep(0.53, 0.68, m0));
        vec3 nu = mix(vec3(0.030, 0.002, 0.026), vec3(0.045, 0.003, 0.060), up) + vif * vec3(1.7, 0.13, 0.26) * bord * (0.07 + 1.15 * exp(-ang * 2.9));
        s = mix(s, nu, m * 0.80 * max(step(1.0, q), smoothstep(0.35, 0.85, Eclat)));
        // stars
        vec3 g = d * 150.0, i = floor(g), r = h3(i);
        if (r.x > 0.9965 && (q > 1.05 || Eclat > 0.7)) {
            g -= i + 0.5;
            s += vec3(1.0, 0.72, 0.95) * 0.9 * exp(-dot(g, g) * 20.0) * smoothstep(0.3, 1.0, ang) * (0.7 + 0.3 * sin(t * 2.0 + r.y * 40.0)) * (1.0 - m);
        }
    }
    // the ring of what is left of it
    float ca = cos(-0.36), sa = sin(-0.36), large = 1.0 + 0.9 * Eclat;
    // (laid out by angles, not by the plane before the moon: that one stops short at a quarter turn, and the ring was cut there)
    vec2 A = vec2(dot(d, ld), dot(d, lh));
    A *= ang / (max(length(A), 1e-4) * Rayon);
    vec2 R = vec2(A.x * ca - A.y * sa, (A.x * sa + A.y * ca) / 0.235) / large;
    float rr = length(R), aa = 0.0;
    vec3 an = vec3(0.0);
    if (rr > 1.28 && rr < 2.35) {
        float a = atan(R.y, R.x) + t * 0.018 / rr, bande = 0.35 + 0.98 * n(vec2(rr * 17.0, 3.0));
        float grains = fbm(vec2(a * 46.0, rr * 30.0), 3), roc = smoothstep(0.42, 0.52, grains);
        aa = smoothstep(1.28, 1.42, rr) * (1.0 - smoothstep(2.0, 2.35, rr)) * clamp(bande * 0.38 + roc * 0.75, 0.0, 1.0) * 0.88 * (1.0 - smoothstep(0.30, 1.0, Eclat)) * (1.0 - smoothstep(1.7, 2.5, ang));
        an = vec3(0.035, 0.004, 0.030) + vif * vec3(1.9, 0.17, 0.30) * (0.06 + 0.80 * roc * n(vec2(a * 90.0, rr * 60.0))) * (1.7 - 0.45 * rr);
    }
    if (q < 1.0 + 1.6 * Eclat) {
        // when it breaks each stone goes its own way
        float ec = 1.0 + 1.3 * Eclat * Eclat, qq = q / ec;
        vec2 Y = X / ec;
        if (qq < 1.0) {
            float z = sqrt(1.0 - qq * qq), a = 0.06 + t * 0.006;
            vec3 m = vec3(Y.x * cos(a) + z * sin(a), Y.y, -Y.x * sin(a) + z * cos(a));
            vec3 m2 = m + (vec3(n3(m * 4.0), n3(m * 4.0 + 9.0), n3(m * 4.0 + 19.0)) - 0.5) * 0.24 + (vec3(n3(m * 9.0), n3(m * 9.0 + 9.0), n3(m * 9.0 + 19.0)) - 0.5) * 0.10;
            vec3 f = pierres(m2 * 2.7), g = pierres(m2 * 7.5);
            float coeur = length(Y - vec2(0.10, -0.06)), onde = 0.0;
            for (int i = 0; i < 3; i++) {
                float r = Pouls - float(i) * 0.33;
                onde += exp(-(coeur - r) * (coeur - r) * 34.0) * (1.0 - 0.28 * float(i));
            }
            onde *= Vie;
            float bri = f.y - f.x, larg = 0.040 + 0.085 * exp(-coeur * 2.3) + 0.020 * onde + 0.16 * Eclat;
            float k1 = 1.0 - smoothstep(0.0, larg, bri), k2 = 1.0 - smoothstep(0.0, 0.045 + 0.03 * onde, g.y - g.x);
            float ch = (0.95 * exp(-coeur * 1.15) + 0.36) * (0.30 + 0.70 * Vie) + 0.55 * onde + 0.75 * min(1.0, Eclat * 8.0) * (1.0 - Eclat);
            float he = k1 * ch * 1.30 + k2 * ch * 0.40 + 0.24 * exp(-bri * 11.0) * ch;
            float cr = n3(m2 * 9.0) * 0.6 + n3(m2 * 19.0) * 0.3 + n3(m2 * 41.0) * 0.15, cr2 = n3(m2 * 9.0 + 0.35) * 0.6 + n3(m2 * 19.0 + 0.35) * 0.3 + n3(m2 * 41.0 + 0.35) * 0.15;
            vec3 lune = vec3(0.026, 0.004, 0.034) * max(0.10, 0.25 + 1.0 * cr + 5.0 * (cr - cr2)) + vec3(0.60, 0.018, 0.20) * pow(1.0 - z, 2.6) * 0.75;
            lune += feu(he);
            float trou = smoothstep(0.205, 0.165, coeur), bo = exp(-pow((coeur - 0.215) / 0.030, 2.0)), sp = 0.5 + 0.5 * sin(atan(Y.y + 0.06, Y.x - 0.10) * 3.0 + coeur * 30.0 - t * 1.7);
            lune = lune * (1.0 - trou * 0.995 * (1.0 - Eclat)) + feu(bo * (0.55 + 0.50 * Vie + 0.35 * sp + 0.3 * onde)) + vec3(0.55, 0.012, 0.16) * (0.010 + 0.15 * pow(1.0 - z, 1.7));
            float part = Eclat <= 0.0 ? 1.0 : smoothstep(0.62 * Eclat, 0.62 * Eclat + 0.05, bri + 0.25 * f.z * (1.0 - Eclat)) * (1.0 - smoothstep(0.75, 1.0, Eclat));
            s = mix(s + feu(1.15 * pow(1.0 - Eclat, 1.5) * min(1.0, Eclat * 6.0) * exp(-coeur * 1.7)), lune, part);
        }
    }
    if (q >= 1.0 && q < 1.8 && Eclat < 0.5) {
        // the flames on its edge
        float a = atan(X.y, X.x), r = q - 1.0, fl = fbm(vec2(cos(a), sin(a)) * (5.5 - 1.2 * r) + vec2(r * 2.0 - t * 0.16, t * 0.10 - r), 5);
        float k = smoothstep(0.30 + r * 1.15, 0.66 + r, fl) * exp(-r * 4.2);
        s += (feu(k * 1.55) + vec3(2.2, 0.24, 0.24) * exp(-r * 24.0) * 0.75 + vec3(1.2, 0.03, 0.22) * exp(-r * 7.0) * 0.40) * (0.35 + 0.65 * Vie) * (1.0 - 2.0 * Eclat);
    }
    if (aa > 0.0) {
        // (behind the moon; nothing hides it any more where she has come apart)
        s = mix(s, an, aa * (R.y < 0.0 || q > 1.0 ? 1.0 : smoothstep(0.25, 0.60, Eclat)));
    }
    // the light it breaks with
    if (Eclat > 0.0) {
        float coup = smoothstep(0.0, 0.035, Eclat) * pow(1.0 - Eclat, 9.0), w = (ang - Rayon * 0.6 - 2.6 * Eclat) / (0.05 + 0.14 * Eclat);
        s += vec3(3.4, 0.62, 0.72) * coup * (exp(-ang * 3.4) * 2.4 + 0.16);
        s += vec3(2.2, 0.16, 0.34) * exp(-w * w) * pow(1.0 - Eclat, 2.2) * 0.75;
        s *= mix(1.0, 0.42, smoothstep(0.25, 1.0, Eclat));
    }
    s = clamp(s * (2.51 * s + 0.03) / (s * (2.43 * s + 0.59) + 0.14), 0.0, 1.0);
    s = pow(s, vec3(1.0 / 2.2)) + (h(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(s, Force * place * max(Pack, smoothstep(-0.30, -0.02, d.y + 0.06)));
}
