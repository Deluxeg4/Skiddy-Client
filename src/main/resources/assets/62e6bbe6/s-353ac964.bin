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

// Edge clamping of the used sub-rectangle, matching CLAMP_TO_EDGE on a texture of exactly that size.
vec2 edge(vec2 p) {
    return clamp(p, 0.5 * u_SrcTexel, u_SrcScale - 0.5 * u_SrcTexel);
}

void main() {
    vec2 p = uv * u_SrcScale;
    color = (
        texture(u_Texture, edge(p + vec2(- u_HalfTexelSize.x * 2, 0) * u_Offset)) +
        texture(u_Texture, edge(p + vec2(- u_HalfTexelSize.x, u_HalfTexelSize.y) * u_Offset)) * 2 +
        texture(u_Texture, edge(p + vec2(0, u_HalfTexelSize.y * 2) * u_Offset)) +
        texture(u_Texture, edge(p + u_HalfTexelSize * u_Offset)) * 2 +
        texture(u_Texture, edge(p + vec2(u_HalfTexelSize.x * 2, 0) * u_Offset)) +
        texture(u_Texture, edge(p + vec2(u_HalfTexelSize.x, -u_HalfTexelSize.y) * u_Offset)) * 2 +
        texture(u_Texture, edge(p + vec2(0, -u_HalfTexelSize.y * 2) * u_Offset)) +
        texture(u_Texture, edge(p - u_HalfTexelSize * u_Offset)) * 2
    ) / 12;
    color.a = 1;
}
