#version 330 core

in vec3 vFragPos;
in vec3 vNormal;
in vec2 vTexCoord;
in vec4 vFragPosLightSpace;

out vec4 FragColor;

uniform vec3 uLightPos;
uniform vec3 uViewPos;
uniform vec3 uLightColor;
uniform vec3 uObjectColor;

uniform bool uUseBlinnPhong;
uniform bool uUseFlatShading;
uniform bool uUseTexture;
uniform bool uUseShadow;
uniform float uShininess;

uniform sampler2D uTexture;
uniform sampler2D uShadowMap;

float calculateShadow(vec4 fragPosLightSpace, vec3 norm, vec3 lightDir) {
    vec3 projCoords = fragPosLightSpace.xyz / fragPosLightSpace.w;
    projCoords = projCoords * 0.5 + 0.5;

    if (projCoords.z > 1.0 ||
        projCoords.x < 0.0 || projCoords.x > 1.0 ||
        projCoords.y < 0.0 || projCoords.y > 1.0) {
        return 0.0;
    }

    float currentDepth = projCoords.z;
    float bias = max(0.006 * (1.0 - dot(norm, lightDir)), 0.0012);

    float shadow = 0.0;
    vec2 texelSize = 1.0 / vec2(textureSize(uShadowMap, 0));
    for (int x = -1; x <= 1; ++x) {
        for (int y = -1; y <= 1; ++y) {
            float pcfDepth = texture(uShadowMap, projCoords.xy + vec2(x, y) * texelSize).r;
            shadow += (currentDepth - bias) > pcfDepth ? 1.0 : 0.0;
        }
    }
    return shadow / 9.0;
}

void main() {
    vec3 baseColor = uUseTexture ? texture(uTexture, vTexCoord).rgb : uObjectColor;

    vec3 smoothN = normalize(vNormal);
    vec3 norm = smoothN;
    if (uUseFlatShading) {
        vec3 dx = dFdx(vFragPos);
        vec3 dy = dFdy(vFragPos);
        vec3 rawFlat = cross(dx, dy);
        if (dot(rawFlat, rawFlat) > 1e-10) {
            vec3 flatN = normalize(rawFlat);
            if (dot(flatN, smoothN) < 0.0) {
                flatN = -flatN;
            }
            norm = flatN;
        }
    }

    vec3 lightDir = normalize(uLightPos - vFragPos);
    vec3 viewDir = normalize(uViewPos - vFragPos);

    // Ambient
    vec3 ambient = 0.16 * baseColor * uLightColor;

    // Diffuse
    float diff = max(dot(norm, lightDir), 0.0);
    vec3 diffuse = diff * baseColor * uLightColor;

    // Specular: Phong vs Blinn-Phong
    float spec = 0.0;
    if (diff > 0.0) {
        if (uUseBlinnPhong) {
            vec3 halfwayDir = normalize(lightDir + viewDir);
            spec = pow(max(dot(norm, halfwayDir), 0.0), uShininess);
        } else {
            vec3 reflectDir = reflect(-lightDir, norm);
            spec = pow(max(dot(viewDir, reflectDir), 0.0), uShininess);
        }
    }
    vec3 specular = 0.65 * spec * uLightColor;

    float shadow = uUseShadow ? calculateShadow(vFragPosLightSpace, norm, lightDir) : 0.0;
    vec3 result = ambient + (1.0 - shadow) * (diffuse + specular);

    FragColor = vec4(clamp(result, 0.0, 1.0), 1.0);
}
