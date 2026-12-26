#version 150

// The moon of Vesh in the water: its path of light, its broken disc, on the waves.
in vec3 rel;

uniform float Temps;
uniform float Force;
uniform vec3 Lune;
uniform float Rayon;
uniform float Vie;
uniform float Battement;
uniform float Eclat;
// where the eye is, in blocks (kept small)
uniform vec3 Oeil;
uniform float Loin;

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

float onde(vec2 p, float t) {
    return n(p * 0.55 + vec2(t * 0.35, -t * 0.22)) + 0.5 * n(p * 1.35 + vec2(-t * 0.55, t * 0.48)) + 0.26 * n(p * 3.1 + vec2(t * 0.9, t * 0.7)) + 0.12 * n(p * 6.7 - vec2(t * 1.3, t));
}

void main() {
    float d = length(rel);
    vec3 v = rel / max(d, 0.001);
    vec2 p = rel.xz + Oeil.xz;
    float e = 0.10, a = onde(p, Temps), dx = onde(p + vec2(e, 0), Temps) - a, dz = onde(p + vec2(0, e), Temps) - a;
    float force = 0.115 * (1.0 - smoothstep(10.0, 90.0, d) * 0.45);
    vec3 nn = normalize(vec3(-dx / e * force, 1.0, -dz / e * force));
    vec3 r = reflect(v, nn);
    r.y = abs(r.y);
    float ang = acos(clamp(dot(r, Lune), -1.0, 1.0));
    float fres = 0.10 + 0.90 * pow(1.0 - max(0.0, dot(-v, nn)), 3.0);
    float disque = 1.0 - smoothstep(Rayon * 0.80, Rayon * 1.12, ang);
    float vif = (0.45 + 0.55 * Vie) * (0.86 + 0.14 * Battement) * (1.0 - 0.75 * Eclat);
    vec3 c = vec3(0.62, 0.020, 0.13) * exp(-ang * 2.1) + vec3(1.0, 0.13, 0.27) * disque * 0.85 + vec3(1.0, 0.50, 0.50) * pow(max(0.0, 1.0 - ang / (Rayon * 1.5)), 5.0) * 1.1;
    c = c * vif + vec3(0.10, 0.004, 0.035);
    float bord = 1.0 - smoothstep(Loin * 0.72, Loin, d);
    fragColor = vec4(c * fres * 1.25, Force * bord);
}
