#version 330 core

in vec2 v_WorldPos;
out vec4 color;

layout (std140) uniform GlassData {
    vec4 u_Rect;
    vec4 u_Corners;
    vec4 u_Tint;
    vec4 u_RimTop;
    vec4 u_RimBottom;
    vec4 u_Misc;
    vec4 u_Opacity;
    vec4 u_Blur;
};

void main() {
    vec2 p = v_WorldPos - (u_Rect.xy + u_Rect.zw) * 0.5;
    vec2 halfSize = (u_Rect.zw - u_Rect.xy) * 0.5;
    float radius = p.x < 0.0
        ? (p.y < 0.0 ? u_Corners.x : u_Corners.z)
        : (p.y < 0.0 ? u_Corners.y : u_Corners.w);
    vec2 q = abs(p) - halfSize + radius;
    float d = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
    // Coverage is measured at the final framebuffer resolution, including fractional zoom.
    float aa = max(0.7 * fwidth(d), 0.0001);
    float coverage = 1.0 - smoothstep(-aa, aa, d);
    color = vec4(u_Tint.rgb, u_Tint.a * u_Opacity.x * coverage);
}
