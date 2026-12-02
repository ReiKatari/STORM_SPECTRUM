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
    vec2 texel_size = params.SourceSize.zw;
    vec2 range = (params.SourceSize.xy / max(params.OutputSize.xy, vec2(1.0))) * 0.5 * texel_size;

    float left   = vTexCoord.x - range.x;
    float top    = vTexCoord.y + range.y;
    float right  = vTexCoord.x + range.x;
    float bottom = vTexCoord.y - range.y;

    vec3 topLeftColor     = texture(Source, clamp(vec2(left, top), 0.0, 1.0)).rgb;
    vec3 bottomRightColor = texture(Source, clamp(vec2(right, bottom), 0.0, 1.0)).rgb;
    vec3 bottomLeftColor  = texture(Source, clamp(vec2(left, bottom), 0.0, 1.0)).rgb;
    vec3 topRightColor    = texture(Source, clamp(vec2(right, top), 0.0, 1.0)).rgb;

    vec2 border = clamp(round(vTexCoord * params.SourceSize.xy) * texel_size, vec2(left, bottom), vec2(right, top));
    float totalArea = max(4.0 * range.x * range.y, 1e-9);

    vec3 averageColor = ((border.x - left) * (top - border.y) / totalArea) * topLeftColor;
    averageColor += ((right - border.x) * (border.y - bottom) / totalArea) * bottomRightColor;
    averageColor += ((border.x - left) * (border.y - bottom) / totalArea) * bottomLeftColor;
    averageColor += ((right - border.x) * (top - border.y) / totalArea) * topRightColor;

    FragColor = vec4(clamp(averageColor, 0.0, 1.0), 1.0);
}
