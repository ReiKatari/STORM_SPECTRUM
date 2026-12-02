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

#define PI 3.14159265359

float lanczos_weight(float x) {
    x = abs(x);
    if (x < 1e-5) return 1.0;
    if (x >= 2.0) return 0.0;
    return (sin(PI * x) / (PI * x)) * (sin(PI * x * 0.5) / (PI * x * 0.5));
}

vec3 sample_row(vec2 uv_base, float f_x, float dy) {
    vec3 sum = vec3(0.0);
    float wsum = 0.0;
    for (int i = -1; i <= 2; ++i) {
        float w = lanczos_weight(float(i) - f_x);
        vec2 suv = clamp(uv_base + vec2(float(i) * params.SourceSize.z, dy * params.SourceSize.w), 0.0, 1.0);
        sum += pow(texture(Source, suv).rgb, vec3(2.2)) * w;
        wsum += w;
    }
    return max(sum / max(wsum, 1e-5), vec3(0.0));
}

void main() {
    vec2 coord = vTexCoord * params.SourceSize.xy - 0.5;
    vec2 fp = floor(coord);
    vec2 f = coord - fp;
    vec2 uv_base = (fp + 0.5) * params.SourceSize.zw;

    vec3 col0 = sample_row(uv_base, f.x, 0.0);
    vec3 col1 = sample_row(uv_base, f.x, 1.0);

    float beam0 = clamp(1.0 - pow(f.y * 1.45, 2.0), 0.0, 1.0);
    float beam1 = clamp(1.0 - pow((1.0 - f.y) * 1.45, 2.0), 0.0, 1.0);
    vec3 scan = col0 * beam0 + col1 * beam1;

    float mask_pos = floor(mod(vTexCoord.x * params.OutputSize.x, 3.0));
    vec3 mask = vec3(0.76);
    if (mask_pos < 0.5) mask.r = 1.12;
    else if (mask_pos < 1.5) mask.g = 1.12;
    else mask.b = 1.12;

    vec3 halo = (col0 + col1) * 0.08;
    vec3 final_lin = (scan * mask + halo) * 1.18;
    FragColor = vec4(pow(clamp(final_lin, 0.0, 1.0), vec3(1.0 / 2.2)), 1.0);
}
