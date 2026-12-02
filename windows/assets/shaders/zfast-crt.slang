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
    vec2 p = vTexCoord * params.SourceSize.xy;
    vec2 i = floor(p) + 0.5;
    vec2 f = p - i;
    p = (i + 4.0 * f * f * f) * params.SourceSize.zw;
    p.x = mix(p.x, vTexCoord.x, 0.35);
    p.y = vTexCoord.y;

    vec3 colour = texture(Source, clamp(p, 0.0, 1.0)).rgb;
    float luma = dot(colour, vec3(0.299, 0.587, 0.114));
    float scan_sin = sin(vTexCoord.y * params.SourceSize.y * 6.2831853);
    float scan_amt = mix(0.26, 0.12, luma);
    colour *= (1.0 - scan_amt) + scan_amt * scan_sin;

    float mask = 0.90 + 0.10 * sin(vTexCoord.x * params.OutputSize.x * 2.0943951);
    float vig = 1.0 - dot(vTexCoord - 0.5, vTexCoord - 0.5) * 0.25;
    FragColor = vec4(clamp(colour * mask * vig * 1.12, 0.0, 1.0), 1.0);
}
