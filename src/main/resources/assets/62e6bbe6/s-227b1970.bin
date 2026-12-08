#version 330 core

precision mediump float;

layout (location = 0) in vec2 pos;
layout (location = 1) in vec4 rect;
layout (location = 2) in vec4 corners;
layout (location = 3) in vec4 tint;
layout (location = 4) in float opacity;

layout (std140) uniform MeshData {
    mat4 u_Proj;
    mat4 u_ModelView;
};

out vec2 v_WorldPos;
flat out vec4 v_Rect;
flat out vec4 v_Corners;
out vec4 v_Tint;
flat out float v_Opacity;

void main() {
    gl_Position = u_Proj * u_ModelView * vec4(pos, 0.0, 1.0);
    v_WorldPos = pos;
    v_Rect = rect;
    v_Corners = corners;
    v_Tint = tint;
    v_Opacity = opacity;
}
