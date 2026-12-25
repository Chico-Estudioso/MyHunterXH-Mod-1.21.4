#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;

// El mundo en gris y hasta dónde llega la burbuja, en altos de pantalla.
uniform float Still;
uniform float Reach;
// La imagen que ondula.
uniform float Wave;
// Una onda que dobla el aire, y por dónde va.
uniform float Lens;
uniform float LensReach;
uniform float Clock;

out vec4 fragColor;

void main() {
    vec2 uv = gl_FragCoord.xy / OutSize;
    vec2 ratio = vec2(OutSize.x / OutSize.y, 1.0);
    vec2 from = (uv - 0.5) * ratio;
    float far = length(from);

    vec2 at = uv;
    at += Wave * 0.006 * vec2(sin(uv.y * 28.0 + Clock * 0.25), cos(uv.x * 22.0 + Clock * 0.21));
    float crest = (far - LensReach) * 9.0;
    at += Lens * exp(-crest * crest) * 0.05 * from / max(far, 0.001) / ratio;
    vec3 color = texture(DiffuseSampler, clamp(at, 0.001, 0.999)).rgb;

    float inside = Still * (1.0 - smoothstep(Reach - 0.02, Reach + 0.02, far));
    vec3 grey = vec3(dot(color, vec3(0.299, 0.587, 0.114))) * vec3(0.92, 0.97, 1.08);
    color = mix(color, grey, inside);
    float rim = (far - Reach) * 14.0;
    color += Still * exp(-rim * rim) * vec3(0.35, 0.45, 0.6);

    fragColor = vec4(color, 1.0);
}
