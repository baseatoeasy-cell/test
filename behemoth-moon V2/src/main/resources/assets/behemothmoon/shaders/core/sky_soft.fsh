#version 150

// Behemoon's sky (v2.11.0): the game's position_tex_color, but faint texels are kept. The game's version drops every
// texel under 10 % opacity, which cut a hard edge into soft glows (a ring around the suns, an outline around the
// galaxy). Here only what is truly invisible is dropped.
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    if (color.a < 0.002) {
        discard;
    }
    fragColor = color * ColorModulator;
}
