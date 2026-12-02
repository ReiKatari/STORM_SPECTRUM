#version 450

layout(std140, set = 0, binding = 0) uniform UBO {
    mat4 MVP;
} global;

layout(push_constant) uniform Push {
    vec4 SourceSize;
    vec4 OriginalSize;
    vec4 OutputSize;
    uint FrameCount;
} params;

#pragma stage vertex
layout(location = 0) in vec4 Position;
layout(location = 1) in vec2 TexCoord;
layout(location = 0) out vec2 vTexCoord;

void main() {
    gl_Position = global.MVP * Position;
    vTexCoord = TexCoord;
}

#pragma stage fragment
layout(location = 0) in vec2 vTexCoord;
layout(location = 0) out vec4 FragColor;
layout(set = 0, binding = 2) uniform sampler2D Source;

void main() {
    vec2 uv_tex = vTexCoord * params.SourceSize.xy;
    vec2 base_uv = (floor(uv_tex) + 0.5) * params.SourceSize.zw;
    vec3 src = pow(texture(Source, clamp(base_uv, 0.0, 1.0)).rgb, vec3(2.2));
    src = mix(vec3(0.015), src, 0.985);

    vec2 sub = fract(uv_tex);
    float row_mask = smoothstep(0.0, 0.14, sub.y) * (1.0 - smoothstep(0.86, 1.0, sub.y));

    float r_col = smoothstep(0.02, 0.12, sub.x) * (1.0 - smoothstep(0.24, 0.34, sub.x));
    float g_col = smoothstep(0.35, 0.45, sub.x) * (1.0 - smoothstep(0.57, 0.67, sub.x));
    float b_col = smoothstep(0.68, 0.78, sub.x) * (1.0 - smoothstep(0.90, 0.98, sub.x));

    vec3 subpixel_mask = mix(vec3(0.45), vec3(r_col, g_col, b_col) * 1.55 + vec3(0.22), 0.75);
    vec3 out_lin = src * subpixel_mask * mix(0.42, 1.12, row_mask);
    FragColor = vec4(pow(clamp(out_lin, 0.0, 1.0), vec3(1.0 / 2.2)), 1.0);
}
