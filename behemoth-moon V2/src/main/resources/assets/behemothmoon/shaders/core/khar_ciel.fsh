#version 150

// The sky over Khar'Zuul's fight: it answers him. Force: how much of the world's own sky it hides; Rage: 0 the King, 1 the end.
in vec3 dir;

uniform float Temps;
uniform float Force;
uniform float Rage;
uniform vec3 Trou;
uniform float Oeil;
uniform float Eclair;
uniform vec3 Foudre;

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

float fbm(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int k = 0; k < 5; k++) {
        s += a * n(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 4.7;
        a *= 0.5;
    }
    return s;
}

void main() {
    float place = derriere();
    if (place <= 0.004) {
        discard;
    }
    vec3 d = normalize(dir);
    float y = max(d.y, 0.0);
    // the horizon burns, the top of the sky is a wound
    vec3 bas = mix(vec3(0.34, 0.048, 0.026), vec3(0.52, 0.072, 0.022), Rage);
    vec3 haut = mix(vec3(0.10, 0.012, 0.022), vec3(0.055, 0.004, 0.010), Rage);
    vec3 c = mix(bas, haut, 1.0 - pow(1.0 - clamp(d.y * 1.05 + 0.03, 0.0, 1.0), 2.6));
    // clouds: a ceiling, turning round what hangs over him
    vec2 p = d.xz / (y + 0.20);
    vec2 o = Trou.xz / (max(Trou.y, 0.05) + 0.20);
    vec2 q = p - o * Oeil;
    float r = length(q), t = Temps;
    // (it turns as one piece, and winds and unwinds a little: wound without end, it would become noise)
    float a = Oeil * (3.3 + 0.40 * sin(t * 0.13)) / (0.35 + r) - t * 0.026;
    q = mat2(cos(a), sin(a), -sin(a), cos(a)) * q;
    vec2 v = q * 1.25 + vec2(t * 0.020, t * 0.011) * (1.0 - 0.6 * Oeil);
    vec2 w = vec2(fbm(v + 1.7), fbm(v * 1.1 + 9.2));
    float m = fbm(v + 1.9 * w + 0.03 * t), g = fbm(v * 2.3 + 2.4 * w);
    float nuage = smoothstep(0.36, 0.74, m);
    vec3 noir = mix(vec3(0.085, 0.014, 0.018), vec3(0.035, 0.004, 0.006), Rage);
    vec3 lueur = mix(vec3(0.50, 0.066, 0.030), vec3(0.84, 0.155, 0.035), Rage);
    float bord = smoothstep(0.34, 0.50, m) * (1.0 - smoothstep(0.50, 0.72, m));
    vec3 k = mix(noir, lueur, bord * (0.42 + 0.50 * Rage) + 0.30 * Rage * smoothstep(0.62, 0.80, g) * (1.0 - nuage * 0.5));
    float voile = smoothstep(0.02, 0.20, d.y);
    c = mix(c, k, clamp(nuage * 0.92 + bord * 0.55, 0.0, 1.0) * voile);
    // the eye of the storm
    float oe = acos(clamp(dot(d, normalize(Trou + vec3(0.0, 1e-4, 0.0))), -1.0, 1.0));
    c += Oeil * lueur * (0.70 * exp(-oe * oe * 9.0) + 0.24 * exp(-oe * oe * 1.6)) * (0.72 + 0.5 * g);
    // the lightning lights the clouds from within, more where it strikes
    float pres = exp(-pow(acos(clamp(dot(d, Foudre), -1.0, 1.0)), 2.0) * 1.8);
    c += Eclair * vec3(1.0, 0.55, 0.42) * (0.08 + 0.80 * pres) * mix(0.45, 0.30 + 1.1 * smoothstep(0.35, 0.75, g), voile);
    fragColor = vec4(teinter(c), Force * place * max(Pack, smoothstep(-0.30, -0.02, d.y + 0.06)));
}
