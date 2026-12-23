#version 150

// where he is on the screen, and nothing more
uniform vec4 Canal;

out vec4 fragColor;

void main() {
    fragColor = Canal;
}
