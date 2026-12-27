#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0; // NoiseSampler
uniform sampler2D Sampler1; // DepthSampler

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 TextureMat;
uniform float GameTime;
uniform vec2 ScreenSize;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

#define Center TextureMat[0]
#define Flow TextureMat[1]
#define Motion TextureMat[2]
#define Shape TextureMat[3]

in vec3 vPosition;
in float vertexDistance;

out vec4 fragColor;

const int STEPS = 24;
const float ABSORPTION = 3.0;
const float NOISE_SCALE = 0.9;
const float DETAIL_SCALE = 2.6;
const vec3 DARK_COLOR = vec3(0.07);
const vec3 LIGHT_COLOR = vec3(0.72);
const vec3 RIM_COLOR = vec3(0.88);
const float WARP_STRENGTH = 0.55;
const float TURBULENCE_BASE_SPEED = 0.09;
const float TURBULENCE_SPEED_SCALE = 0.6;
const float TURBULENCE_SPEED_CAP = 0.4;
const float DEPTH_SOFTNESS = 0.5;
const float MAX_LOCAL = 1.3225;
const float NOISE_SIZE = 256.0;
const vec2 NOISE_SLICE_STEP = vec2(37.0, 17.0);

vec2 valueNoise2(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec2 uv = i.xy + NOISE_SLICE_STEP * i.z + f.xy + 0.5;
    vec4 texel = texture(Sampler0, uv / NOISE_SIZE);
    return mix(texel.ga, texel.rb, f.z);
}

float valueNoise(vec3 p) {
    return valueNoise2(p).x;
}

float fbm(vec3 p) {
    float value = 0.0;
    float amplitude = 0.589;
    for (int i = 0; i < 3; i++) {
        value += amplitude * valueNoise(p);
        p = p * 2.02 + vec3(11.1, 5.3, 7.7);
        amplitude *= 0.5;
    }
    return value;
}

float sceneDistance(vec2 screenUV, vec3 rayDir) {
    float depth = texture(Sampler1, screenUV).r;
    if (depth >= 1.0) {
        return 1.0e9;
    }
    float ndcZ = depth * 2.0 - 1.0;
    float forwardDist = ProjMat[3].z / (ndcZ + ProjMat[2].z);
    vec3 camForward = -vec3(ModelViewMat[0].z, ModelViewMat[1].z, ModelViewMat[2].z);
    return forwardDist / max(dot(rayDir, camForward), 1.0e-4);
}

void main() {
    vec3 semi = vec3(Center.w, Flow.w, Center.w);
    float radiusXZ = Motion.w;
    float radiusY = Shape.z;
    float fade = Shape.x;
    if (semi.x <= 0.001 || fade <= 0.0) {
        discard;
    }

    vec3 viewDir = normalize(vPosition);

    vec3 rayOrigin = -Center.xyz / semi;
    vec3 rayStep = viewDir / semi;
    float a = dot(rayStep, rayStep);
    float b = dot(rayOrigin, rayStep);
    float c = dot(rayOrigin, rayOrigin) - 1.0;
    float disc = b * b - a * c;
    if (disc <= 0.0) {
        discard;
    }
    float rootDisc = sqrt(disc);
    float tStart = max((-b - rootDisc) / a, 0.0);
    float tEnd = (-b + rootDisc) / a;

    float sceneDist = sceneDistance(gl_FragCoord.xy / ScreenSize, viewDir);
    tEnd = min(tEnd, sceneDist);
    if (tEnd <= tStart) {
        discard;
    }

    float stepSize = (tEnd - tStart) / float(STEPS);
    tStart += texture(Sampler0, gl_FragCoord.xy / NOISE_SIZE).g * stepSize;

    vec2 velDir = Motion.xy;
    float speed = Motion.z;
    float trailFactor = 1.0 + Shape.y;

    float seconds = GameTime * 1200.0;
    vec3 idleOffset = vec3(
        sin(seconds * 1.10),
        sin(seconds * 0.77 + 1.3),
        cos(seconds * 0.93)
    ) * (0.08 * radiusXZ);
    float drift = seconds * TURBULENCE_BASE_SPEED * (1.0 + min(speed, TURBULENCE_SPEED_CAP) * TURBULENCE_SPEED_SCALE);
    vec3 driftOffset = vec3(drift * 0.4, -drift * 0.25, drift * 0.3) + idleOffset;

    float transmittance = 1.0;
    vec3 accumColor = vec3(0.0);
    for (int i = 0; i < STEPS; i++) {
        float t = tStart + (float(i) + 0.5) * stepSize;
        vec3 samplePos = viewDir * t;

        vec3 rel = samplePos - Center.xyz;
        vec3 local = vec3(rel.x / radiusXZ, rel.y / radiusY, rel.z / radiusXZ);

        float trailProj = dot(vec2(local.x, local.z), velDir);
        float localTrail = 1.0 + (trailFactor - 1.0) * clamp(-trailProj, 0.0, 1.0);
        float distToCenter = length(local) / localTrail;
        if (distToCenter >= MAX_LOCAL) {
            continue;
        }

        vec3 flowPos = rel + Flow.xyz;

        vec3 warp = vec3(
            valueNoise2(flowPos * 0.09 + vec3(4.0, 90.0, 2.0)),
            valueNoise(flowPos * 0.09 + vec3(30.0, 1.0, 50.0))
        ) - 0.5;
        vec3 warpedPos = flowPos + warp * (WARP_STRENGTH * radiusXZ);

        float shapeNoise = 0.65 * valueNoise(warpedPos * 0.22 + vec3(19.0, 7.0, 31.0))
                         + 0.35 * valueNoise(warpedPos * 0.11 + vec3(-8.0, 44.0, 3.0));
        float localRadius = mix(0.75, 1.15, shapeNoise);
        float edge = 1.0 - smoothstep(localRadius * 0.25, localRadius * 1.15, distToCenter);
        if (edge <= 0.0) {
            continue;
        }

        float base = fbm(warpedPos * NOISE_SCALE + driftOffset);
        float detail = valueNoise(warpedPos * DETAIL_SCALE - driftOffset * 1.3);
        float n = clamp(base - 0.25 * detail, 0.0, 1.0);
        float density = smoothstep(0.1, 0.75, n) * edge * fade;

        density *= clamp((sceneDist - t) / DEPTH_SOFTNESS, 0.0, 1.0);
        if (density <= 0.0) {
            continue;
        }

        float aboveNoise = valueNoise((warpedPos + vec3(0.0, 0.35, 0.0)) * NOISE_SCALE + driftOffset);
        float topLight = clamp((n - aboveNoise) * 3.0 + 0.15, 0.0, 1.0);

        float sampleAlpha = 1.0 - exp(-density * ABSORPTION * stepSize);

        vec3 bodyColor = mix(DARK_COLOR, LIGHT_COLOR, density);
        bodyColor = mix(bodyColor, LIGHT_COLOR, topLight * 0.5);
        float rim = clamp(4.0 * edge * (1.0 - edge), 0.0, 1.0);
        vec3 sampleColor = mix(bodyColor, RIM_COLOR, rim * 0.55);

        accumColor += transmittance * sampleAlpha * sampleColor;
        transmittance *= (1.0 - sampleAlpha);

        if (transmittance < 0.02) {
            break;
        }
    }

    float alpha = 1.0 - transmittance;
    if (alpha < 0.02) {
        discard;
    }

    vec4 fogged = linear_fog(vec4(accumColor, alpha), vertexDistance, FogStart, FogEnd, FogColor);
    fragColor = vec4(fogged.rgb * alpha, alpha);
}
