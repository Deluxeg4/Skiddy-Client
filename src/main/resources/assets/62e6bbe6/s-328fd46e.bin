#version 330 core

out vec4 color;

uniform sampler2D u_Texture;

in vec2 v_TexCoord;
in vec4 v_Color;

void main() {
    // Gamma-correct the coverage mask so light-on-dark text isn't thin/soft.
    float a = pow(texture(u_Texture, v_TexCoord).r, 1.0 / 1.2);
    color = vec4(1.0, 1.0, 1.0, a) * v_Color;
}
