#version 150

// The finished picture of a shader pack, relit by another moon (or by what is left of the light when Khar'Zuul fights).
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

uniform float Force;
uniform vec3 Sombre;
uniform vec3 Clair;
uniform float Gain;
uniform float Soi;

out vec4 fragColor;

// what burns by itself: nearly all of its red, and much less blue
float brule(vec3 c) {
    return smoothstep(0.70, 0.95, c.r) * smoothstep(0.28, 0.62, c.r - c.b);
}

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec4 o = texelFetch(Sampler0, p, 0);
    if (texelFetch(Sampler1, p, 0).r >= 1.0) {
        fragColor = o; // (the sky: another paints it)
        return;
    }
    vec3 c = o.rgb * o.rgb;
    float l = dot(c, vec3(0.30, 0.56, 0.14));
    vec3 t = mix(Sombre, Clair, smoothstep(0.0, 0.30, l));
    vec3 n = mix(l * t, c * t, Soi) * Gain;
    // what burns keeps the colour of its own fire
    float feu = brule(c), blanc = smoothstep(0.55, 0.85, min(c.g, c.b));
    if (blanc > 0.0) {
        // (white: snow in this light, or the heart of a flame? the flame is all round it)
        vec2 t = vec2(textureSize(Sampler0, 0));
        float autour = 0.0;
        for (int i = 0; i < 18; i++) {
            float a = float(i) * 2.39996, d = (0.02 + 0.030 * float(i)) * t.y;
            vec3 q = texelFetch(Sampler0, clamp(p + ivec2(d * cos(a), d * sin(a)), ivec2(0), ivec2(t) - 1), 0).rgb;
            autour += brule(q * q);
        }
        feu = max(feu, max(blanc * smoothstep(0.3, 2.2, autour), 0.5 * smoothstep(0.86, 0.98, min(c.g, c.b))));
    }
    n = mix(n, c * vec3(1.10, 0.90, 0.86), feu * 0.88);
    // (softly to white: no flat patch where the picture was already bright)
    n = n * (1.0 + n * 0.22) / (1.0 + n * 0.62);
    fragColor = vec4(mix(o.rgb, sqrt(max(n, vec3(0.0))), Force), o.a);
}
