#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    // 用原贴图的 alpha 轮廓输出纯色剪影，纹理颜色不参与；用于等级牌的额外升级金边。
    float alpha = texture(Sampler0, texCoord0).a * vertexColor.a;
    if (alpha < 0.1) {
        discard;
    }
    fragColor = vec4(vertexColor.rgb, alpha) * ColorModulator;
}
