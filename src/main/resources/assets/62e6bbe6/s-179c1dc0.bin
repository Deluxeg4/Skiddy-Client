#version 330 core

out vec4 color;

uniform sampler2D u_Texture;

in vec2 v_TexCoord;
in vec4 v_Color;

// Single-channel SDF rendering with screen-space-aware AA.
//   0.5 = the path edge
//   > 0.5 = inside the shape
//   < 0.5 = outside
// fwidth gives the per-screen-pixel rate of change of d, so the smoothstep
// width is exactly one pixel regardless of how big or small the icon is
// rendered. Half-pixel padding on each side keeps very thin strokes from
// dropping below sub-pixel coverage.
void main() {
    float d  = texture(u_Texture, v_TexCoord).r;
    // Kept at 0.7 rather than 26.2's 0.5: this branch's SdfBaker fits the viewBox instead of
    // the geometry bounds, so strokes land thinner here and the sharper cutoff erases them.
    float aa = 0.7 * fwidth(d);
    aa = max(aa, 0.0008);
    float a  = smoothstep(0.5 - aa, 0.5 + aa, d);
    if (a <= 0.001) discard;
    color = vec4(v_Color.rgb, v_Color.a * a);
}
