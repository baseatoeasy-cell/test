#version 150

// Khar'Zuul's light (2.37.0-kharzuul11): one format, one pass; what a quad shows is told by its own vertices.
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 uv;
out vec4 col;
flat out int genre;
flat out float graine;
flat out float param;
out float loin;

void main() {
    vec4 p = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * p;
    uv = UV0;
    col = Color;
    genre = UV2.x & 31;
    graine = float(UV2.x >> 5);
    param = float(UV2.y) / 64.0;
    loin = length(p.xyz);
}
