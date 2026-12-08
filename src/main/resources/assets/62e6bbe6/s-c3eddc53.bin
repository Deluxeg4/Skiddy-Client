#version 330 core

precision lowp float;

layout (location = 0) in vec2 pos;
out vec2 uv;

layout (std140) uniform BlurData {
    vec2 u_HalfTexelSize;
    float u_Offset;
    vec2 u_DstScale;
    vec2 u_SrcScale;
    vec2 u_SrcTexel;
};

void main() {
    // Cover only the used sub-rectangle of a (possibly larger) reused target.
    uv = pos * .5 + .5;
    gl_Position = vec4(-1.0 + 2.0 * uv * u_DstScale, 0, 1);
}
