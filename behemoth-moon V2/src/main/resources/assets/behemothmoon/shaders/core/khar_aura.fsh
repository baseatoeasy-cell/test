#version 150

// The fire leaves the edge of his body and nothing else: from each point of the screen one goes back down along the way the
// gas has come; where that way meets his silhouette, there is a flame. His body itself is never covered.
uniform sampler2D Sampler0;   // his silhouette, with its reductions
uniform sampler2D Sampler1;   // noise: r smooth, g ridges, b wide, a fine ridges

uniform float Temps;
uniform vec2 Ecran;
uniform vec2 Pied;            // his feet on the screen (0 to 1)
uniform vec2 Haut;            // one block up, one block to the right, on the screen
uniform vec2 Cote;
uniform vec4 Canal;
uniform float Force;
uniform float Echelle;
uniform float Noire;
uniform float Graine;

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

// black, blood, red, orange, gold, white
vec3 feu(float c) {
    vec3 a = mix(vec3(0.16, 0.0, 0.012), vec3(0.72, 0.020, 0.012), smoothstep(0.0, 0.26, c));
    a = mix(a, vec3(1.0, 0.13, 0.015), smoothstep(0.20, 0.44, c));
    a = mix(a, vec3(1.0, 0.46, 0.06), smoothstep(0.42, 0.66, c));
    a = mix(a, vec3(1.0, 0.80, 0.34), smoothstep(0.64, 0.84, c));
    return mix(a, vec3(1.0, 0.97, 0.88), smoothstep(0.84, 1.0, c));
}

float ombre(vec2 b, float lod) {
    vec2 q = Pied + Cote * b.x + Haut * b.y;
    return dot(textureLod(Sampler0, q, lod), Canal);
}

void main() {
    vec2 uv = gl_FragCoord.xy / Ecran;
    vec2 d = (uv - Pied) * Ecran, cp = Cote * Ecran, hp = Haut * Ecran;
    // where one is, in blocks from his feet (his up and his side are not square to each other when one looks up at him from near)
    float det = cp.x * hp.y - cp.y * hp.x;
    vec2 b = vec2(d.x * hp.y - d.y * hp.x, cp.x * d.y - cp.y * d.x) / (abs(det) < 1.0e-3 ? 1.0e-3 : det);
    float px = 0.5 * length(cp);                                          // texels of the silhouette in a block
    float e = Echelle, t = Temps;
    float dedans = clamp(dot(texture(Sampler0, uv), vec4(1.0, 1.0, 0.0, 0.0)), 0.0, 1.0);

    // how far the fire reaches: more over his shoulders than at his feet
    float h = clamp(b.y / (7.0 * e), 0.0, 1.2);
    float L = e * (1.15 + 2.55 * h) * (0.50 + 0.62 * Force);
    float env = clamp(b.x / (2.6 * e), -1.0, 1.0);

    float chaud = 0.0, froid = 0.0;
    const int N = 22;
    float graine = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    vec2 dir = normalize(vec2(-0.40 * env, -1.0));
    for (int i = 0; i < N; i++) {
        float s = (float(i) + 0.75 * graine + 0.05) / float(N);
        float l = s * s * 0.55 + s * 0.45;                                // (closer steps near the skin)
        vec2 q = b + dir * l * L;
        // the way winds, more and more as one is further from the skin
        vec2 w = texture(Sampler1, vec2(q.x * 0.085 / e + Graine, q.y * 0.055 / e - t * 0.33)).rb - 0.5;
        vec2 z = texture(Sampler1, vec2(q.x * 0.21 / e + 0.37, q.y * 0.13 / e - t * 0.62 + Graine)).br - 0.5;
        q.x += (w.x * 2.1 + z.x * 0.95) * e * l;
        q.y += (w.y * 0.9 + z.y * 0.4) * e * l;
        float m = ombre(q, log2(max(1.0, 0.10 * e * px * (0.35 + l))));
        chaud = max(chaud, smoothstep(0.30, 0.75, m) * (1.0 - l));
    }

    chaud *= smoothstep(7.5, 5.5, abs(b.x) / e);                           // (another one's fire is not his)

    // tongues: cut by ridges that climb, long and thin; the further from him, the more of it is cut away
    vec2 p = vec2(b.x / e, b.y / e);
    float pli = texture(Sampler1, vec2(p.x * 0.05 + 0.13, p.y * 0.035 - t * 0.21)).r - 0.5;
    vec2 k1 = vec2(p.x * 0.165 + 0.24 * pli - 0.035 * env * p.y, p.y * 0.036 - t * 0.44);
    vec2 k2 = vec2(p.x * 0.410 + 0.42 * pli - 0.070 * env * p.y, p.y * 0.080 - t * 0.92);
    float g1 = texture(Sampler1, k1).g, g2 = texture(Sampler1, k2).a, g3 = texture(Sampler1, k1 * 1.63 + 0.4).r, g4 = texture(Sampler1, vec2(p.x * 0.90 + 0.6 * pli, p.y * 0.15 - t * 1.5)).a;
    float coupe = 0.40 * g1 + 0.20 * g2 + 0.52 * g3;
    float loin = 1.0 - chaud;
    float seuil = mix(0.10, 0.92, pow(loin, 0.72));
    float f = (coupe - seuil) * 1.55 + 0.42 * smoothstep(0.70, 1.0, chaud);
    f *= step(0.001, chaud);
    float a = smoothstep(0.0, 0.085, f);
    // gold and white only along the ridges and right against him; blood at the tips
    float vif = 0.10 + 0.52 * clamp(f, 0.0, 1.0) + 0.40 * g1 * g1 * chaud + 0.22 * g2 * chaud + 0.16 * g4 * g4 * chaud + 0.10 * smoothstep(0.80, 1.0, chaud);
    float c = clamp(vif * mix(0.62, 1.0, smoothstep(0.05, 0.75, chaud)), 0.0, 1.0);
    vec3 col = feu(c);
    // thin black veins in it, as in burning tar
    float n = smoothstep(0.60, 0.86, texture(Sampler1, vec2(p.x * 0.23 + 0.7 + 0.5 * pli, p.y * 0.030 - t * 0.31)).r) * smoothstep(0.98, 0.62, chaud) * smoothstep(0.0, 0.35, Noire + 0.12);
    n *= smoothstep(0.75, 0.25, g2);
    col = mix(col, vec3(0.045, 0.0, 0.006), 0.92 * n);
    vec4 r = vec4(col, 1.0) * a * mix(0.80, 0.98, max(c, n));
    // sparks that leave with it
    vec2 g = vec2(p.x * 2.3 + 1.1 * pli, p.y * 1.15 - t * 3.1), gi = floor(g), gf = fract(g) - 0.5;
    float al = fract(sin(dot(gi + Graine, vec2(41.3, 289.1))) * 23758.5);
    vec2 ec = (gf - 0.6 * (vec2(fract(al * 57.0), fract(al * 131.0)) - 0.5)) * vec2(1.0, 0.50);
    float etin = step(0.86, al) * smoothstep(0.085, 0.015, length(ec)) * smoothstep(0.02, 0.35, ombre(b - vec2(0.0, 2.2 * e), log2(max(1.0, 2.2 * e * px))));
    r = mix(r, vec4(feu(0.62 + 0.38 * fract(al * 17.0)), 0.6), etin * min(1.0, Force));

    // the light of it in the air around him
    float halo = ombre(b - vec2(0.0, 0.7 * e), log2(max(1.0, 1.35 * e * px)));
    halo = 0.62 * halo + 0.38 * ombre(b - vec2(0.0, 1.2 * e), log2(max(1.0, 2.9 * e * px)));
    vec3 air = vec3(0.95, 0.10, 0.025) * halo * (0.55 + 0.12 * sin(t * 5.3)) * Force;
    r.rgb += air * (1.0 - r.a);
    r.a = max(r.a, halo * 0.30 * Force);

    // on his skin: only the edge catches the light
    // (a thin rim, whatever the distance: from near it must not become a veil)
    float ras = min(0.20 * e * px, 13.0);
    float bord = 1.0 - dot(textureLod(Sampler0, uv + normalize(hp) * ras / Ecran, log2(max(1.0, ras))), Canal);
    float fin = pow(clamp(bord * 1.65, 0.0, 1.0), 2.2) * (0.55 + 0.75 * g3);
    vec4 peau = vec4(vec3(1.0, 0.33, 0.09) * fin, 0.0) * min(1.0, 0.85 * Force);
    float v = min(1.0, Force * 1.6);
    // (and only on his own skin: another one's body is left as it is)
    fragColor = mix(r * v, peau * clamp(dot(texture(Sampler0, uv), Canal), 0.0, 1.0), dedans);
    if (fragColor.a + fragColor.r < 0.004) {
        discard;
    }
    fragColor.rgb = teinter(fragColor.rgb);
}
