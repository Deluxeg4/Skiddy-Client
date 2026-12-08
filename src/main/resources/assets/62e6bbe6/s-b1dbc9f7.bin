#version 330 core

precision lowp float;

in vec2 uv;
out vec4 color;

uniform sampler2D u_Texture;

layout (std140) uniform BlurData {
    vec2 u_HalfTexelSize;
    float u_Offset;
    vec2 u_DstScale;
    vec2 u_SrcScale;
    vec2 u_SrcTexel;
};

void main() {
    // The world framebuffer may carry zero alpha; backdrop RGB is still opaque.
    color = vec4(texture(u_Texture, uv * u_SrcScale).rgb, 1.0);
}
