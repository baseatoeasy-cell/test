#version 150

// Khar'Zuul's aura (2.37.0-kharzuul12): one sheet in front of him, cut out by his own silhouette.
in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
