#version 300 es
/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */

// Complex fragment shader for TwoColorPolygonBatch with outline and box shadow effect.

precision mediump float;

in vec2 v_texCoords;            // From VS
uniform sampler2D u_texture;    // From TCPB
uniform vec4 u_outlineColor;    // Required
uniform float u_outlineWidth;   // Required
uniform float u_outlineAlpha;   // Required
uniform vec4 u_shadowColor;     // Required
uniform ivec2 u_textureSize;    // Required
uniform float u_alpha;          // Required

out vec4 fragColor;

const float c_alphaLow = 0.1;
const float c_alphaHigh = 0.9;
const float c_seamCoef = 0.6;
const float c_outlineOverstate = 10.0;
const float c_shadowOffset = 2.0;

const float gaussianNeighborKernel[25] = float[25](
0.0035434, 0.0158805, 0.0261825, 0.0158805, 0.0035434,
0.0158805, 0.0711714, 0.1173418, 0.0711714, 0.0158805,
0.0261825, 0.1173418, 0.0      , 0.1173418, 0.0261825,
0.0158805, 0.0711714, 0.1173418, 0.0711714, 0.0158805,
0.0035434, 0.0158805, 0.0261825, 0.0158805, 0.0035434
);

// Only the alpha channel of the neighbors is used by the effects, so only the alpha is accumulated.
// The samples are summed directly instead of being stored in an array first.
float getGaussianNeighborsAlphaSum(vec2 unitLength) {
    float sum = 0.0;
    int ki = 0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            if (!(y == 0 && x == 0)) {
                sum += texture(u_texture, v_texCoords + vec2(x, y) * unitLength).a * gaussianNeighborKernel[ki];
            }
            ki++;
        }
    }
    return sum;
}

bool isOutlineEnabled() {
    return u_outlineColor.a > 0.0 && u_outlineWidth > 0.0 && u_outlineAlpha > 0.0;
}

bool isShadowEnabled() {
    return u_shadowColor.a > 0.0;
}

vec4 getOutlined(vec4 texColor, float neighborAlphaSum) {
    float neighbor = neighborAlphaSum * c_outlineOverstate;
    if (neighbor > c_alphaLow) {
        texColor.rgb = u_outlineColor.rgb;
        texColor.a = min(1.0, neighbor) * u_outlineColor.a * u_outlineAlpha;
    }
    return texColor;
}

vec4 getBoxShadow(float neighborAlphaSum) {
    return vec4(u_shadowColor.rgb, u_shadowColor.a * sqrt(neighborAlphaSum));
}

void main() {
    vec4 texColor = texture(u_texture, v_texCoords);

    if (texColor.a < c_alphaHigh) {
        bool shadowEnabled = isShadowEnabled();
        vec2 relShadowOffset = vec2(c_shadowOffset) / vec2(u_textureSize);
        float shadowSum = 0.0;
        bool shadowSumReady = false;
        if (texColor.a < c_alphaLow && isOutlineEnabled()) {
            // Outline effect
            vec2 relOutlineWidth = vec2(u_outlineWidth) / vec2(u_textureSize);
            float outlineSum = getGaussianNeighborsAlphaSum(relOutlineWidth);
            texColor = getOutlined(texColor, outlineSum);
            if (u_outlineWidth == c_shadowOffset) {
                // The shadow samples the very same neighbors, so reuse the sum instead of sampling again
                shadowSum = outlineSum;
                shadowSumReady = true;
            }
        }
        // Box shadow effect
        vec4 shadow = vec4(0.0);
        if (shadowEnabled) {
            if (!shadowSumReady)
                shadowSum = getGaussianNeighborsAlphaSum(relShadowOffset);
            shadow = getBoxShadow(shadowSum);
        }
        texColor = mix(shadow, texColor, texColor.a);
    } else {
        // No effect
    }

    // Ultimate composing
    fragColor = texColor;
    fragColor.a *= u_alpha;
}
