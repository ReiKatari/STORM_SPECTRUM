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

vec3 rgb2yiq(vec3 c) {
    return vec3(
        dot(c, vec3(0.299, 0.587, 0.114)),
        dot(c, vec3(0.596, -0.274, -0.322)),
        dot(c, vec3(0.211, -0.523, 0.312))
    );
}

vec3 yiq2rgb(vec3 yiq) {
    return vec3(
        dot(yiq, vec3(1.0, 0.956, 0.621)),
        dot(yiq, vec3(1.0, -0.272, -0.647)),
        dot(yiq, vec3(1.0, -1.106, 1.703))
    );
}

void main() {
    float dx = params.SourceSize.z;
    vec3 c0 = rgb2yiq(texture(Source, vTexCoord).rgb);
    vec3 cl1 = rgb2yiq(texture(Source, clamp(vTexCoord - vec2(dx, 0.0), 0.0, 1.0)).rgb);
    vec3 cr1 = rgb2yiq(texture(Source, clamp(vTexCoord + vec2(dx, 0.0), 0.0, 1.0)).rgb);
    vec3 cl2 = rgb2yiq(texture(Source, clamp(vTexCoord - vec2(2.0 * dx, 0.0), 0.0, 1.0)).rgb);
    vec3 cr2 = rgb2yiq(texture(Source, clamp(vTexCoord + vec2(2.0 * dx, 0.0), 0.0, 1.0)).rgb);

    float y = c0.x * 1.08 - (cl1.x + cr1.x) * 0.04;
    vec2 iq = c0.yz * 0.38 + (cl1.yz + cr1.yz) * 0.22 + (cl2.yz + cr2.yz) * 0.09;

    float phase = (vTexCoord.x * params.OriginalSize.x * 2.0 + vTexCoord.y * params.OriginalSize.y + float(params.FrameCount % 2u)) * 3.14159265;
    float chroma_edge = abs(cr1.y - cl1.y) + abs(cr1.z - cl1.z);
    y += sin(phase) * chroma_edge * 0.06;

    vec3 rgb = yiq2rgb(vec3(y, iq * 1.10));
    float scan = 0.93 + 0.07 * sin(vTexCoord.y * params.OriginalSize.y * 6.2831853);
    FragColor = vec4(clamp(rgb * scan, 0.0, 1.0), 1.0);
}
