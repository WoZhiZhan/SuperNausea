#version 150

uniform sampler2D Sampler0;
uniform float time;
uniform float intensity;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    vec2 waveDistort = vec2(
    sin(time * 0.5 + uv.y * 10.0) * 0.01,
    sin(time * 0.3 + uv.x * 8.0) * 0.008
    ) * intensity;
    vec2 finalUV = uv + waveDistort;
    finalUV = clamp(finalUV, 0.0, 1.0);
    vec4 distortedColor = texture(Sampler0, finalUV);
    if (distortedColor.a <= 0.0) {
        distortedColor = texture(Sampler0, uv); // fallback
    }
    fragColor = distortedColor;
}