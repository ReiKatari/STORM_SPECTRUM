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
layout(location = 1) out vec2 pixel_no;

void main() {
    gl_Position = global.MVP * Position;
    vTexCoord = TexCoord;
    pixel_no = TexCoord * params.SourceSize.xy;
}

#pragma stage fragment
layout(location = 0) in vec2 vTexCoord;
layout(location = 1) in vec2 pixel_no;
layout(location = 0) out vec4 FragColor;
layout(set = 0, binding = 2) uniform sampler2D Source;

const float DOT_GAMMA = 2.4;
const float DOT_SHINE = 0.05;
const float DOT_BLEND = 0.65;

float dot_dist(vec2 coord, vec2 source) {
    vec2 delta = coord - source;
    return sqrt(dot(delta, delta));
}

float color_bloom(vec3 color) {
    const vec3 gray_coeff = vec3(0.30, 0.59, 0.11);
    float bright = dot(color, gray_coeff);
    return mix(1.0 + DOT_SHINE, 1.0 - DOT_SHINE, bright);
}

vec3 dot_lookup(vec2 pno, float dx, float dy, vec3 color) {
    vec2 offset = vec2(dx, dy);
    vec2 center = floor(pno) + vec2(0.5) + offset;
    float d = dot_dist(pno, center);
    float bloom = color_bloom(color);
    float w = clamp(1.0 - d * d * (DOT_GAMMA / bloom), 0.0, 1.0);
    return color * w;
}

vec3 texel_at(vec2 pno, float dx, float dy) {
    vec2 uv = (floor(pno) + vec2(0.5) + vec2(dx, dy)) * params.SourceSize.zw;
    return texture(Source, clamp(uv, 0.0, 1.0)).rgb;
}

void main() {
    vec3 mid_color = texel_at(pixel_no, 0.0, 0.0);

    vec3 color = vec3(0.0);
    color += dot_lookup(pixel_no, -1.0, -1.0, texel_at(pixel_no, -1.0, -1.0));
    color += dot_lookup(pixel_no,  0.0, -1.0, texel_at(pixel_no,  0.0, -1.0));
    color += dot_lookup(pixel_no,  1.0, -1.0, texel_at(pixel_no,  1.0, -1.0));
    color += dot_lookup(pixel_no, -1.0,  0.0, texel_at(pixel_no, -1.0,  0.0));
    color += dot_lookup(pixel_no,  0.0,  0.0, mid_color);
    color += dot_lookup(pixel_no,  1.0,  0.0, texel_at(pixel_no,  1.0,  0.0));
    color += dot_lookup(pixel_no, -1.0,  1.0, texel_at(pixel_no, -1.0,  1.0));
    color += dot_lookup(pixel_no,  0.0,  1.0, texel_at(pixel_no,  0.0,  1.0));
    color += dot_lookup(pixel_no,  1.0,  1.0, texel_at(pixel_no,  1.0,  1.0));

    vec3 out_color = mix(1.2 * mid_color, color, DOT_BLEND);
    FragColor = vec4(clamp(out_color, 0.0, 1.0), 1.0);
}
