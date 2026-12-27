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
    float feu = smoothstep(0.16, 0.62, c.r - c.b) * smoothstep(0.30, 0.70, c.r);
    n = mix(n, c * vec3(1.12, 0.86, 0.80), feu * 0.85);
    // (softly to white: no flat patch where the picture was already bright)
    n = n * (1.0 + n * 0.22) / (1.0 + n * 0.62);
    fragColor = vec4(mix(o.rgb, sqrt(max(n, vec3(0.0))), Force), o.a);
}
