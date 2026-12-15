#version 150
uniform sampler2D SceneDepth;
uniform mat4 InverseProjection;
uniform mat4 ViewToVolume;
uniform vec2 TargetSize;
uniform vec3 BoundsMin;
uniform vec3 BoundsMax;
uniform vec4 Params; // mode, time in ticks, normalized effect age, opacity
uniform vec4 Shape; // physical radius, ray steps, evolution, tail point count
uniform vec3 ColorEdge;
uniform vec3 ColorMid;
uniform vec3 ColorCore;
uniform vec4 Tail0;
uniform vec4 Tail1;
uniform vec4 Tail2;
uniform vec4 Tail3;
uniform vec4 Tail4;
uniform vec4 Tail5;
uniform vec4 Tail6;
in vec3 localPosition;
out vec4 fragColor;

float hash3(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float densityNoise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash3(i), hash3(i + vec3(1,0,0)), f.x),
                   mix(hash3(i + vec3(0,1,0)), hash3(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(hash3(i + vec3(0,0,1)), hash3(i + vec3(1,0,1)), f.x),
                   mix(hash3(i + vec3(0,1,1)), hash3(i + vec3(1,1,1)), f.x), f.y), f.z);
}

float turbulence(vec3 p, float t) {
    return 0.69 * densityNoise(p * 2.9 + vec3(t * .11, -t * .17, t * .06))
         + 0.31 * densityNoise(p * 6.4 + vec3(-t * .08, t * .07, t * .12));
}

vec3 bend(vec3 p, float t) {
    return p + .17 * vec3(sin(p.y * 2.1 + p.z * .7 + t * .31),
                          sin(p.z * 2.3 - p.x * .8 - t * .23),
                          sin(p.x * 1.7 + p.y * .9 + t * .19));
}

vec4 tailPoint(int i) {
    if (i == 0) return Tail0;
    if (i == 1) return Tail1;
    if (i == 2) return Tail2;
    if (i == 3) return Tail3;
    if (i == 4) return Tail4;
    if (i == 5) return Tail5;
    return Tail6;
}

// density, thermal/core illumination, tail illumination, mint-heal factor
vec4 medium(vec3 p) {
    float mode = Params.x, t = Params.y * .16, age = Params.z, r = Shape.x;
    float density = 0.0, glow = 0.0, tailLight = 0.0, mint = 0.0;
    if (mode < .5 || (mode > 1.5 && mode < 2.5)) {
        vec3 q = p / max(.07, r);
        vec3 warped = bend(q, t);
        float d = length(warped);
        float n = turbulence(warped, t);
        float edge = 1.0 - smoothstep(.59, 1.32, d + .21 * (.5 - n));
        float folds = .09 + 1.50 * smoothstep(.32, .63, n);
        float cloud = exp(-d * d * 1.55) * edge * folds;
        float core = exp(-dot(q, q) * 15.0);
        density = cloud * 1.75 + core * 6.0;
        glow = exp(-dot(q, q) * 2.4);
        float wake = 0.0;
        float wakeNoise = .12 + 1.15 * smoothstep(.27, .65, turbulence(p * 2.4, t));
        for (int i = 0; i < 6; i++) {
            if (float(i + 1) >= Shape.w) break;
            vec4 a = tailPoint(i), b = tailPoint(i + 1);
            vec3 ab = b.xyz - a.xyz;
            float u = clamp(dot(p - a.xyz, ab) / max(dot(ab, ab), .00001), 0.0, 1.0);
            vec3 center = mix(a.xyz, b.xyz, u);
            float along = (float(i) + u) / max(1.0, Shape.w - 1.0);
            center += vec3(sin(along * 4.1 - t * .29) * .055 * along, along * along * .16, cos(along * 3.3 + t * .21) * .07 * along);
            float width = mix(a.w, b.w, u);
            vec3 off = (p - center) / max(width, .025);
            off += vec3(sin(off.y * 1.2 + t * .23), sin(off.z * 1.8 - t * .13), sin(off.x * 1.1 + t * .19)) * .13;
            float radial = length(off);
            float envelope = exp(-radial * radial * 2.0) * (1.0 - smoothstep(.7, 1.6, radial));
            wake = max(wake, envelope * pow(1.0 - along, .7) * wakeNoise);
        }
        density += wake * 1.9;
        tailLight = wake * .24;
    } else if (mode < 1.5) {
        float opened = 1.0 - exp(-age * 5.0);
        float spread = .19 + r * opened * .77;
        vec3 q = (p - vec3(age * .09, age * .22, -age * .06)) / spread;
        q.y *= 1.42;
        vec3 w = bend(q, t + age * 1.7);
        w += vec3(.07 * sin(q.z * 3.1 + age * 4.0), .11 * sin(q.x * 2.7 - age * 3.0), .06 * cos(q.y * 3.0));
        float d = length(w), n = turbulence(w + vec3(age * .7, -age * .9, age * .3), t);
        float edge = 1.0 - smoothstep(.65, 1.40, d + .26 * (.5 - n));
        float cloud = exp(-d * d * 1.35) * edge * (.08 + 1.25 * smoothstep(.29, .66, n));
        float fade = pow(max(0.0, 1.0 - age), 1.35);
        float coreSize = .17 + .27 * opened;
        float core = exp(-dot(p, p) / (coreSize * coreSize));
        density = (cloud * 1.30 + core * 4.3) * fade;
        float heat = 1.0 - smoothstep(.25, .96, age);
        glow = clamp((exp(-dot(q, q) * 1.65) * .87 + core * .22) * heat, 0.0, 1.0);
    } else if (mode < 3.5) {
        vec3 q = p / max(.08, r * (.7 + Params.z * .7));
        float d = length(bend(q, t));
        density = exp(-d * d * 3.0) * (1.0 - smoothstep(.7, 1.4, d)) * 5.0 * pow(1.0 - age, 1.5);
        glow = exp(-dot(q, q) * 5.0);
        mint = glow;
    } else if (mode < 4.5) {
        vec3 q = (p - vec3(.04, .13 + age * .08, -.03)) / vec3(r, .25, r);
        q = bend(q, t);
        float d = length(q);
        float n = turbulence(q + vec3(0, -age * .8, 0), t);
        density = exp(-d * d * 1.5) * (1.0 - smoothstep(.6, 1.45, d)) * smoothstep(.15, .65, n) * 2.8;
        glow = exp(-dot(q, q) * 5.0) * .25;
    } else if (mode < 5.5) {
        vec3 q = p / max(r, .06);
        vec3 w = bend(q * (1.20 - age * .24), t);
        float d = length(w), n = turbulence(w - vec3(age * .45, age * .2, -age * .3), t);
        float core = exp(-dot(q, q) * 7.0);
        density = (exp(-d * d * 2.0) * (1.0 - smoothstep(.65, 1.4, d)) * (.12 + 1.2 * smoothstep(.28, .64, n)) + core * 5.0);
        glow = exp(-dot(q, q) * 2.6);
    } else {
        // mode 6 萦绕升腾雾（治疗者骷髅 / 女巫治疗光环）。
        // 参考实现的“像一团雾”配方：宽 exp 衰减 + 噪声调制 + 空间扭曲，并且所有衰减都在包围盒内淡尽——
        // 射线一到盒面就硬断，正是之前明显“边界感/像一块”的主因。
        // 横向贴近生物体宽，竖向拉长升腾，底浓顶淡。
        float lo = BoundsMin.y, hi = BoundsMax.y;
        float h = clamp((p.y - lo) / max(hi - lo, 1e-3), 0.0, 1.0); // 0=盒底 1=盒顶
        float rx = max(Shape.x, 1e-3);                              // 横向半宽（≈生物体半径）

        // 盒内淡入淡出：底/顶/侧面都不硬切。盒底已锚在生物脚底，故底部淡入取浅一些（0.10），
        // 让雾从脚面“长出来”，而不是在腿上糊成一条实心带。
        float fadeBox = smoothstep(0.0, 0.10, h)
                * (1.0 - smoothstep(0.70, 1.0, h))
                * (1.0 - smoothstep(0.66, 1.0, abs(p.x) / rx))
                * (1.0 - smoothstep(0.66, 1.0, abs(p.z) / rx));

        // 由下至上升腾变淡，叠加一道自下而上的行波（更动态）
        float rise = pow(1.0 - h, 1.25) * (0.72 + 0.28 * sin(h * 3.5 - t * 0.7));

        // 双层反向螺绕，整体转速随时间变化
        float ang = atan(p.z, p.x);
        float spin = t * (0.85 + 0.45 * sin(t * 0.14 + h * 2.0));
        float coil = 0.14 * sin(ang * 3.0 + h * 7.0 - spin) + 0.08 * sin(ang * 2.0 - h * 4.0 + spin * 0.7);
        vec2 rp = vec2(p.x, p.z);
        float ca = cos(coil), sa = sin(coil);
        rp = vec2(rp.x * ca - rp.y * sa, rp.x * sa + rp.y * ca);
        float r = length(rp);

        // 向上翻涌 + 侧向游走的噪声（用世界尺度，免得雾团被盒子的高瘦比例拉伸）
        float n = turbulence(vec3(rp.x, p.y * 0.85, rp.y) * 1.7
                + vec3(sin(t * 0.17) * 0.3, -t * 0.32, cos(t * 0.15) * 0.3), t);

        // 外层絮状：径向宽 exp 衰减（在盒面前已趋零）+ 噪声调制（保留基底，不会整块消失）
        float outer = exp(-pow(r / (rx * 0.74), 2.0) * 1.15) * (0.30 + 0.70 * smoothstep(0.22, 0.70, n));
        // 内层贴体亮核
        float inner = exp(-pow(r / (rx * 0.5), 2.0) * 2.0);

        density = (outer * 1.5 + inner * 0.9) * rise * fadeBox;
        glow = inner * 0.5 + outer * 0.14;
    }
    return vec4(density * Params.w, glow, tailLight, mint);
}

void main() {
    vec3 camera = (ViewToVolume * vec4(0, 0, 0, 1)).xyz;
    vec3 ray = normalize(localPosition - camera);
    vec3 inverseRay = 1.0 / (ray + vec3(.0000001));
    vec3 a = (BoundsMin - camera) * inverseRay, b = (BoundsMax - camera) * inverseRay;
    vec3 enter = min(a, b), leave = max(a, b);
    float nearT = max(0.0, max(enter.x, max(enter.y, enter.z)));
    float farT = min(leave.x, min(leave.y, leave.z));
    vec2 uv = gl_FragCoord.xy / TargetSize;
    float sceneDepth = texture(SceneDepth, uv).r;
    vec4 view = InverseProjection * vec4(uv * 2.0 - 1.0, sceneDepth * 2.0 - 1.0, 1.0);
    view /= view.w;
    vec3 scene = (ViewToVolume * view).xyz;
    float sceneT = dot(scene - camera, ray);
    farT = min(farT, sceneT);
    if (farT <= nearT) discard;
    int count = int(Shape.y);
    float stepLength = (farT - nearT) / float(count);
    float jitter = fract(dot(gl_FragCoord.xy, vec2(.754877666, .569840296)));
    vec3 accumulated = vec3(0);
    float transmittance = 1.0;
    for (int i = 0; i < 40; i++) {
        if (i >= count || transmittance < .015) break;
        float at = nearT + (float(i) + .18 + .64 * jitter) * stepLength;
        vec3 p = camera + ray * at;
        vec4 field = medium(p);
        float density = field.x * smoothstep(0.0, .055, sceneT - at);
        if (density < .001) continue;
        float alpha = 1.0 - exp(-density * stepLength * 4.3);
        float warm = clamp(field.y * 1.32 + field.z, 0.0, 1.0);
        // 配色由调用方通过 ColorEdge/ColorMid/ColorCore 传入（与实体解耦）。
        vec3 color = mix(ColorEdge, ColorMid, sqrt(warm));
        color = mix(color, ColorCore, pow(warm, 3.2));
        color = mix(color, vec3(.70, .94, .69), field.w * .8);
        color *= .91 + .09 * clamp(p.y / max(Shape.x, .1) + .5, 0.0, 1.0);
        accumulated += transmittance * alpha * color;
        transmittance *= 1.0 - alpha;
    }
    float opacity = 1.0 - transmittance;
    if (opacity < .003) discard;
    fragColor = vec4(accumulated / max(opacity, .0001), opacity);
}
