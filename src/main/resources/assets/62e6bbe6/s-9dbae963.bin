#version 330 core

precision mediump float;

in vec2 v_WorldPos;
out vec4 color;

uniform sampler2D u_BlurTex;

layout (std140) uniform GlassData {
    vec4 u_Rect;          // x1, y1, x2, y2 (framebuffer px)
    vec4 u_Corners;       // TL, TR, BL, BR
    vec4 u_Tint;          // rgba 0-1
    vec4 u_RimTop;        // rgba 0-1
    vec4 u_RimBottom;     // rgba 0-1
    vec4 u_Misc;          // rimThickness, screenW, screenH, useBlur
    vec4 u_Opacity;
    vec4 u_Blur;          // used scale xy and one texel xy of the backdrop texture
};

float sdRoundedBox(vec2 p, vec2 halfSize, vec4 r) {
    r.xy = (p.x > 0.0) ? r.xy : r.wz;
    r.x  = (p.y > 0.0) ? r.x  : r.y;
    vec2 q = abs(p) - halfSize + r.x;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r.x;
}

void main() {
    vec2 center   = (u_Rect.xy + u_Rect.zw) * 0.5;
    vec2 halfSize = (u_Rect.zw - u_Rect.xy) * 0.5;
    vec2 p = v_WorldPos - center;

    // Corners uniform is (TL, TR, BL, BR); sdRoundedBox wants (BR, TR, TL, BL) in top-down UI coordinates.
    vec4 corners = vec4(u_Corners.w, u_Corners.y, u_Corners.x, u_Corners.z);

    float d = sdRoundedBox(p, halfSize, corners);

    // Pixel-derivative AA: crisp, resolution-independent corners at any scale.
    // Optional narrow feather for borderless HUD cards; other panels retain their original AA.
    float aa = max(max(fwidth(d) * 0.5, u_Opacity.y), 0.0001);
    float insideAA = 1.0 - smoothstep(-aa, aa, d);
    if (insideAA <= 0.001) discard;

    float rimT = max(u_Misc.x, 0.0);
    float rim = rimT > 0.0 ? clamp(smoothstep(-aa, aa, d + rimT) - smoothstep(-aa, aa, d), 0.0, 1.0) : 0.0;

    float ty = clamp((v_WorldPos.y - u_Rect.y) / max(u_Rect.w - u_Rect.y, 1.0), 0.0, 1.0);
    vec4 rimColor = mix(u_RimTop, u_RimBottom, ty);

    vec3 rgb;
    float alpha;

    if (u_Misc.w > 0.5) {
        vec2 screenUV = vec2(v_WorldPos.x / u_Misc.y, 1.0 - v_WorldPos.y / u_Misc.z) * u_Blur.xy;
        // The backdrop may live in the used corner of a larger reused texture; clamp like CLAMP_TO_EDGE.
        vec4 backdrop = texture(u_BlurTex, clamp(screenUV, 0.5 * u_Blur.zw, u_Blur.xy - 0.5 * u_Blur.zw));
        rgb = mix(backdrop.rgb, u_Tint.rgb, u_Tint.a);
        rgb = mix(rgb, rimColor.rgb, rim * rimColor.a);
        alpha = insideAA;
    } else {
        float edgeAlpha = rim * rimColor.a;
        float materialAlpha = edgeAlpha + u_Tint.a * (1.0 - edgeAlpha);
        rgb = (rimColor.rgb * edgeAlpha + u_Tint.rgb * u_Tint.a * (1.0 - edgeAlpha)) / max(materialAlpha, 0.0001);
        alpha = insideAA * materialAlpha;
    }

    color = vec4(rgb, alpha * clamp(u_Opacity.x, 0.0, 1.0));
}
