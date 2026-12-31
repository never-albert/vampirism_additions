#version 150

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 TextureMat;
uniform int FogShape;

out vec3 vPosition;
out float vertexDistance;

void main() {
    vec3 center = TextureMat[0].xyz;
    vec3 semi = vec3(TextureMat[0].w, TextureMat[1].w, TextureMat[0].w);

    float dist = length(center);
    vec3 forward = dist > 1.0e-4 ? center / dist : vec3(0.0, 0.0, 1.0);
    vec3 semiForward = semi * forward;
    float outside = dist * dist - dot(semiForward, semiForward);

    vec3 worldPos;
    if (outside <= 1.0e-3) {
        vec3 camRight = vec3(ModelViewMat[0].x, ModelViewMat[1].x, ModelViewMat[2].x);
        vec3 camUp = vec3(ModelViewMat[0].y, ModelViewMat[1].y, ModelViewMat[2].y);
        vec3 camForward = -vec3(ModelViewMat[0].z, ModelViewMat[1].z, ModelViewMat[2].z);
        worldPos = camForward + camRight * (Position.x / ProjMat[0].x) + camUp * (Position.y / ProjMat[1].y);
        gl_Position = vec4(Position.xy, 0.0, 1.0);
    } else {
        vec3 right = cross(vec3(0.0, 1.0, 0.0), forward);
        right = length(right) < 1.0e-4 ? vec3(1.0, 0.0, 0.0) : normalize(right);
        vec3 up = cross(forward, right);

        vec3 semiRight = semi * right;
        vec3 semiUp = semi * up;
        float crossRight = dot(semiRight, semiForward);
        float crossUp = dot(semiUp, semiForward);
        float slack = 1.005;
        float halfRight = slack * dist * (abs(crossRight) + sqrt(crossRight * crossRight + outside * dot(semiRight, semiRight))) / outside;
        float halfUp = slack * dist * (abs(crossUp) + sqrt(crossUp * crossUp + outside * dot(semiUp, semiUp))) / outside;

        worldPos = center + right * (Position.x * halfRight) + up * (Position.y * halfUp);
        gl_Position = ProjMat * ModelViewMat * vec4(worldPos, 1.0);
    }

    vPosition = worldPos;
    if (FogShape == 0) {
        vertexDistance = length(worldPos);
    } else {
        vertexDistance = max(length(worldPos.xz), abs(worldPos.y));
    }
}
