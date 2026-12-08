#version 330 core

in vec2 v_WorldPos;
flat in vec4 v_Rect;
flat in vec4 v_Corners;
in vec4 v_Tint;
flat in float v_Opacity;
out vec4 color;

uniform sampler2D u_BlurTex;

layout (std140) uniform GlassBatchData {
    vec4 u_Screen;        // screen w, h (pass units)
    vec4 u_Blur;          // used scale xy and one texel xy of the backdrop texture
};

void main() {
    vec2 p = v_WorldPos - (v_Rect.xy + v_Rect.zw) * 0.5;
    vec2 halfSize = (v_Rect.zw - v_Rect.xy) * 0.5;
    float radius = p.x < 0.0
        ? (p.y < 0.0 ? v_Corners.x : v_Corners.z)
        : (p.y < 0.0 ? v_Corners.y : v_Corners.w);
    vec2 q = abs(p) - halfSize + radius;
    float d = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;

    // Opacity carries the edge feather and the blur flag: whole tens count 64ths of feather, plus 256 when blurred.
    float code = floor(v_Opacity / 10.0);
    float opacity = v_Opacity - code * 10.0;
    float blurred = step(256.0, code);
    float feather = (code - blurred * 256.0) / 64.0;

    float aa = max(max(fwidth(d) * 0.5, feather), 0.0001);
    float inside = 1.0 - smoothstep(-aa, aa, d);
    if (inside <= 0.001) discard;

    vec3 rgb = v_Tint.rgb;
    float alpha = v_Tint.a;
    if (blurred > 0.5) {
        vec2 uv = vec2(v_WorldPos.x / u_Screen.x, 1.0 - v_WorldPos.y / u_Screen.y) * u_Blur.xy;
        // The backdrop may live in the used corner of a larger reused texture; clamp like CLAMP_TO_EDGE.
        vec4 backdrop = texture(u_BlurTex, clamp(uv, 0.5 * u_Blur.zw, u_Blur.xy - 0.5 * u_Blur.zw));
        rgb = mix(backdrop.rgb, v_Tint.rgb, v_Tint.a);
        alpha = 1.0;
    }
    color = vec4(rgb, alpha * inside * clamp(opacity, 0.0, 1.0));
}
