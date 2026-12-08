#version 330 core

in vec2 v_WorldPos;
flat in vec4 v_Rect;
flat in vec4 v_Corners;
in vec4 v_Tint;
flat in float v_Opacity;
out vec4 color;

void main() {
    vec2 p = v_WorldPos - (v_Rect.xy + v_Rect.zw) * 0.5;
    vec2 halfSize = (v_Rect.zw - v_Rect.xy) * 0.5;
    float radius = p.x < 0.0
        ? (p.y < 0.0 ? v_Corners.x : v_Corners.z)
        : (p.y < 0.0 ? v_Corners.y : v_Corners.w);
    vec2 q = abs(p) - halfSize + radius;
    float d = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
    // Coverage is measured at the final framebuffer resolution, including fractional zoom.
    float aa = max(0.7 * fwidth(d), 0.0001);
    float coverage = 1.0 - smoothstep(-aa, aa, d);
    // Opacity can carry a ring width: whole tens count 64ths of a unit, the remainder is the opacity itself.
    float ring = floor(v_Opacity / 10.0);
    float opacity = v_Opacity - ring * 10.0;
    if (ring > 0.0) coverage *= smoothstep(-aa, aa, d + ring / 64.0);
    color = vec4(v_Tint.rgb, v_Tint.a * opacity * coverage);
}
