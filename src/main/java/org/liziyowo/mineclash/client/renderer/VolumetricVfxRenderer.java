package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 通用体积雾特效渲染器，照搬 royale-spells「女巫特效交接」的 {@code WitchVolume} + {@code WitchMagicRenderer}。
 *
 * <p><b>推送式 API，与实体类彻底分离</b>：任何代码在 {@code tick()} 里调用
 * {@link #pushFlight}/{@link #pushOrb}/{@link #spawnExplosion} 即可产生体积雾，渲染器只维护一张发射器注册表，
 * 不认识任何实体类型。三种雾：</p>
 * <ul>
 *   <li>飞行彗尾：{@link #pushFlight}（每 tick 推一次，尾迹由本类按真实历史等弧长重采样成 7 节点）；</li>
 *   <li>径向雾球（蓄力/法球/魂烬壳/治疗骷髅雾）：{@link #pushOrb}；</li>
 *   <li>爆炸爆裂：{@link #spawnExplosion}（一次性推送）。</li>
 * </ul>
 *
 * <p>每帧只复制一次主目标深度到独立 {@link TextureTarget}（避免边写主 FBO 边采样其深度），
 * 随后直接以普通 {@code SRC_ALPHA/ONE_MINUS_SRC_ALPHA} 混合画进主目标（非预乘输出），
 * 代理 draw 不写深度、{@code glCullFace(GL_FRONT)} 只留退出面，{@code finally} 完整恢复 GL 状态。
 * 位置在相邻两次推送间按 partialTick 插值，保持与实体渲染一致的顺滑。</p>
 */
public final class VolumetricVfxRenderer {

    private static final int IMPACT_TICKS = 16;
    private static final double MAX_DIST_SQ = 72.0D * 72.0D;
    /** 超过这么多 tick 未再推送的发射器视为失效，予以清除。 */
    private static final long STALE_TICKS = 2L;

    private static ShaderInstance shader;
    private static TextureTarget depth;
    private static boolean invalidateDepth = true;
    private static Object previousLevel;

    /** 径向雾球发射器（按实体 id）。 */
    private static final Map<Integer, OrbState> ORBS = new HashMap<>();
    /** 飞行彗尾发射器（按实体 id）。 */
    private static final Map<Integer, FlightState> FLIGHTS = new HashMap<>();
    /** 萦绕身体的升腾雾发射器（按实体 id）。 */
    private static final Map<Integer, AuraState> AURAS = new HashMap<>();
    private static final List<ImpactRec> IMPACTS = new ArrayList<>();

    private VolumetricVfxRenderer() {
    }

    // ===================== 推送 API（实体在 tick 里调用，与实体类解耦） =====================

    /** 推送/更新一个径向雾球（蓄力、法球、魂烬壳、治疗骷髅雾等）。每 tick 调用一次。 */
    public static void pushOrb(int entityId, OrbVolume orb) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        OrbState s = ORBS.computeIfAbsent(entityId, k -> new OrbState());
        if (s.pos != null) {
            s.prevPos = s.pos;
        } else {
            s.prevPos = orb.pos();
        }
        s.pos = orb.pos();
        s.radius = orb.radius();
        s.strength = orb.strength();
        s.phase = orb.phase();
        s.scale = orb.scale();
        s.palette = orb.palette();
        s.lastTick = mc.level.getGameTime();
    }

    /** 推送/更新一个飞行彗尾。每 tick 调用一次；尾迹历史由本类在渲染时按插值头部逐帧累积。 */
    public static void pushFlight(int entityId, FlightVolume flight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        FlightState s = FLIGHTS.computeIfAbsent(entityId, k -> new FlightState());
        if (s.pos != null) {
            s.prevPos = s.pos;
        } else {
            s.prevPos = flight.pos();
        }
        s.pos = flight.pos();
        s.dir = flight.dir();
        s.radius = flight.radius();
        s.scale = flight.scale();
        s.palette = flight.palette();
        s.lastTick = mc.level.getGameTime();
    }

    /** 推送/更新一个萦绕身体的升腾雾（mode 6，竖直盒，由下至上变淡、内外分色）。每 tick 调用一次。 */
    public static void pushAura(int entityId, Vec3 center, float halfX, float halfY, float halfZ,
                                float strength, VfxPalette palette) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        AuraState s = AURAS.computeIfAbsent(entityId, k -> new AuraState());
        if (s.pos != null) {
            s.prevPos = s.pos;
        } else {
            s.prevPos = center;
        }
        s.pos = center;
        s.halfX = halfX;
        s.halfY = halfY;
        s.halfZ = halfZ;
        s.strength = strength;
        s.palette = palette;
        s.lastTick = mc.level.getGameTime();
    }

    /**
     * 「爆炸」特效接入点（mode 1，一次性）：在指定位置生成一团按半径扩张后消散的爆裂雾。
     *
     * @param palette 配色（调用方自由传入）
     * @param scale   整体缩放（作用于半径与扩张边界）
     */
    public static void spawnExplosion(Vec3 pos, float radius, VfxPalette palette, float scale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (IMPACTS.size() > 16) {
            IMPACTS.remove(0);
        }
        IMPACTS.add(new ImpactRec(pos, Math.max(0.6F, radius), (float) mc.level.getGameTime(), palette, scale));
    }

    /** 退出登录 / 需要释放时调用：销毁深度目标并清空缓存。 */
    public static void trim() {
        if (depth != null) {
            depth.destroyBuffers();
            depth = null;
        }
        invalidateDepth = true;
        ORBS.clear();
        FLIGHTS.clear();
        AURAS.clear();
        IMPACTS.clear();
        previousLevel = null;
    }

    /** 由 RegisterShadersEvent 回调设置加载后的着色器实例（重载后需重建深度目标）。 */
    public static void setShader(ShaderInstance instance) {
        shader = instance;
        invalidateDepth = true;
    }

    // ===================== 收集 + 排序 + 渲染 =====================

    /** 在 AFTER_LEVEL 阶段调用：由注册表构成本帧体积，按距离选最近 40 个、倒序（远先合成）后绘制。 */
    public static void renderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (shader == null || mc.level == null) {
            return;
        }
        if (previousLevel != mc.level) {
            ORBS.clear();
            FLIGHTS.clear();
            IMPACTS.clear();
            previousLevel = mc.level;
        }

        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Matrix4f modelView = event.getModelViewMatrix();
        Frustum frustum = event.getFrustum();
        long now = mc.level.getGameTime();
        float time = (float) now + partial;

        List<Volume> volumes = new ArrayList<>();

        // ① 径向雾球（mode 5）
        for (Iterator<Map.Entry<Integer, OrbState>> it = ORBS.entrySet().iterator(); it.hasNext(); ) {
            OrbState s = it.next().getValue();
            if (now - s.lastTick > STALE_TICKS) {
                it.remove();
                continue;
            }
            Vec3 pos = s.prevPos.lerp(s.pos, partial);
            double distSq = pos.distanceToSqr(camera);
            if (distSq > MAX_DIST_SQ) {
                continue;
            }
            float radius = s.radius * s.scale;
            float edge = radius * 1.65F;
            if (!visible(frustum, pos, -edge, edge)) {
                continue;
            }
            volumes.add(new Volume(pose(modelView, pos, camera),
                    new Vec3(-edge, -edge, -edge), new Vec3(edge, edge, edge), new Vec3[0],
                    Volume.MODE_CHARGE, time, s.phase, s.strength, radius, s.scale, s.palette, distSq));
        }

        // 萦绕升腾雾（mode 6）
        for (Iterator<Map.Entry<Integer, AuraState>> it = AURAS.entrySet().iterator(); it.hasNext(); ) {
            AuraState s = it.next().getValue();
            if (now - s.lastTick > STALE_TICKS) {
                it.remove();
                continue;
            }
            Vec3 pos = s.prevPos.lerp(s.pos, partial);
            double distSq = pos.distanceToSqr(camera);
            if (distSq > MAX_DIST_SQ) {
                continue;
            }
            if (!visible(frustum, pos, -s.halfX, s.halfX, -s.halfY, s.halfY, -s.halfZ, s.halfZ)) {
                continue;
            }
            volumes.add(new Volume(pose(modelView, pos, camera),
                    new Vec3(-s.halfX, -s.halfY, -s.halfZ), new Vec3(s.halfX, s.halfY, s.halfZ), new Vec3[0],
                    Volume.MODE_AURA, time, 0.0F, s.strength, s.halfX, 1.0F, s.palette, distSq));
        }

        // ② 飞行彗尾（mode 0）
        for (Iterator<Map.Entry<Integer, FlightState>> it = FLIGHTS.entrySet().iterator(); it.hasNext(); ) {
            FlightState s = it.next().getValue();
            if (now - s.lastTick > STALE_TICKS) {
                it.remove();
                continue;
            }
            Vec3 head = s.prevPos.lerp(s.pos, partial);
            double distSq = head.distanceToSqr(camera);
            if (distSq > MAX_DIST_SQ) {
                continue;
            }
            Vec3 dir = s.dir.lengthSqr() > 1.0E-6D ? s.dir : new Vec3(0.0D, 0.0D, 1.0D);
            Vec3[] nodes = sampleTrail(s.trail, head, time, dir, 2.0 * s.scale);
            float radius = s.radius * s.scale;
            double edge = 0.58 * s.scale;
            Vec3 min = new Vec3(-edge, -edge, -edge);
            Vec3 max = new Vec3(edge, edge, edge);
            for (Vec3 pt : nodes) {
                min = new Vec3(Math.min(min.x, pt.x - edge), Math.min(min.y, pt.y - edge), Math.min(min.z, pt.z - edge));
                max = new Vec3(Math.max(max.x, pt.x + edge), Math.max(max.y, pt.y + edge), Math.max(max.z, pt.z + edge));
            }
            if (!visible(frustum, head, min.x, max.x, min.y, max.y, min.z, max.z)) {
                continue;
            }
            volumes.add(new Volume(pose(modelView, head, camera), min, max, nodes,
                    Volume.MODE_FLIGHT, time, 0.0F, 1.0F, radius, s.scale, s.palette, distSq));
        }

        // ③ 爆炸爆裂（mode 1）
        for (Iterator<ImpactRec> it = IMPACTS.iterator(); it.hasNext(); ) {
            ImpactRec im = it.next();
            float age = Mth.clamp(time - im.startTime(), 0.0F, (float) IMPACT_TICKS);
            if (age >= IMPACT_TICKS) {
                it.remove();
                continue;
            }
            Vec3 pos = im.pos();
            double distSq = pos.distanceToSqr(camera);
            if (distSq > MAX_DIST_SQ) {
                continue;
            }
            float p = age / (float) IMPACT_TICKS;
            float r = Math.min(1.7F * im.scale(), im.radius() * im.scale());
            float bound = r * 1.55F + 0.24F * im.scale();
            if (!visible(frustum, pos, -bound, bound)) {
                continue;
            }
            volumes.add(new Volume(pose(modelView, pos, camera),
                    new Vec3(-bound, -bound, -bound), new Vec3(bound, bound, bound), new Vec3[0],
                    Volume.MODE_EXPLOSION, time, p, 1.0F, r, im.scale(), im.palette(), distSq));
        }

        if (volumes.isEmpty()) {
            return;
        }

        // 选最近 40（distance 为平方，升序即由近到远）；倒序后远先合成。
        volumes.sort(Comparator.comparingDouble(Volume::distance));
        if (volumes.size() > 40) {
            volumes.subList(40, volumes.size()).clear();
        }
        Collections.reverse(volumes);

        render(event, volumes);
    }

    /** 体积局部→view：纯相机旋转矩阵平移 (worldPos - camera)。局部 min/max/trail 均相对 worldPos。 */
    private static Matrix4f pose(Matrix4f modelView, Vec3 worldPos, Vec3 camera) {
        return new Matrix4f(modelView).translate(
                (float) (worldPos.x - camera.x), (float) (worldPos.y - camera.y), (float) (worldPos.z - camera.z));
    }

    private static boolean visible(Frustum frustum, Vec3 center, double lo, double hi) {
        return visible(frustum, center, lo, hi, lo, hi, lo, hi);
    }

    private static boolean visible(Frustum frustum, Vec3 center,
                                   double loX, double hiX, double loY, double hiY, double loZ, double hiZ) {
        if (frustum == null) {
            return true;
        }
        return frustum.isVisible(new AABB(
                center.x + loX, center.y + loY, center.z + loZ,
                center.x + hiX, center.y + hiY, center.z + hiZ).inflate(0.5));
    }

    /**
     * 采集真实渲染位置，按弧长重采样成 7 个等距节点（局部空间，相对 shown）。离屏超过 2 tick、
     * 跳跃超过 4 格则清旧尾迹，避免跨地图拉长条。
     */
    private static Vec3[] sampleTrail(Trail history, Vec3 shown, float time, Vec3 direction, double maximum) {
        TrailPoint first = history.positions.peekFirst();
        if (first == null || shown.distanceToSqr(first.position()) > 0.000025) {
            if (first != null && (time - first.time() > 2 || shown.distanceToSqr(first.position()) > 16)) {
                history.positions.clear();
            }
            history.positions.addFirst(new TrailPoint(shown, time));
        }
        while (history.positions.size() > 96) {
            history.positions.removeLast();
        }
        while (history.positions.size() > 2 && time - history.positions.peekLast().time() > 12) {
            history.positions.removeLast();
        }

        List<Vec3> path = new ArrayList<>();
        path.add(Vec3.ZERO);
        double length = 0.0D;
        for (TrailPoint point : history.positions) {
            Vec3 local = point.position().subtract(shown);
            Vec3 last = path.get(path.size() - 1);
            double segment = local.distanceTo(last);
            if (segment < 0.0001D) {
                continue;
            }
            if (length + segment >= maximum) {
                path.add(last.lerp(local, (maximum - length) / segment));
                length = maximum;
                break;
            }
            path.add(local);
            length += segment;
        }
        if (path.size() < 2) {
            return new Vec3[]{Vec3.ZERO, direction.scale(-0.035D)};
        }

        Vec3[] sampled = new Vec3[7];
        sampled[0] = Vec3.ZERO;
        int seg = 1;
        double passed = 0.0D;
        for (int i = 1; i < 7; i++) {
            double desired = length * i / 6.0D;
            while (seg < path.size() - 1 && passed + path.get(seg).distanceTo(path.get(seg - 1)) < desired) {
                passed += path.get(seg).distanceTo(path.get(seg - 1));
                seg++;
            }
            Vec3 a = path.get(seg - 1);
            Vec3 b = path.get(Math.min(seg, path.size() - 1));
            double segLen = b.distanceTo(a);
            double f = segLen < 1.0E-6D ? 0.0D : (desired - passed) / segLen;
            sampled[i] = a.lerp(b, Mth.clamp(f, 0.0D, 1.0D));
        }
        return sampled;
    }

    // ===================== GL 渲染（照搬 WitchVolume.render） =====================

    private static void render(RenderLevelStageEvent event, List<Volume> volumes) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (main.width < 1 || main.height < 1 || main.getDepthTextureId() < 0) {
            return;
        }

        // 复制深度前先提交延迟几何，保证深度包含此前所有内容。
        mc.renderBuffers().bufferSource().endBatch();

        State state = new State();
        int rendered = 0;
        double sampleBudget = 0.0D;
        try {
            RenderSystem.activeTexture(GL13.GL_TEXTURE0);
            if (depth == null || invalidateDepth || depth.width != main.width || depth.height != main.height) {
                if (depth != null) {
                    depth.destroyBuffers();
                }
                depth = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                invalidateDepth = false;
            }
            depth.copyDepthFrom(main);
            main.bindWrite(false);
            RenderSystem.viewport(0, 0, main.width, main.height);

            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableCull();
            GL11.glCullFace(GL11.GL_FRONT);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL20.glBlendEquationSeparate(GL14.GL_FUNC_ADD, GL14.GL_FUNC_ADD);

            RenderSystem.setShader(() -> shader);
            shader.setSampler("SceneDepth", depth.getDepthTextureId());
            shader.safeGetUniform("Projection").set(event.getProjectionMatrix());
            shader.safeGetUniform("InverseProjection").set(new Matrix4f(event.getProjectionMatrix()).invert());
            shader.safeGetUniform("TargetSize").set((float) main.width, (float) main.height);

            boolean reduced = mc.options.particles().get() != ParticleStatus.ALL;
            for (Volume v : volumes) {
                if (rendered >= 40) {
                    break;
                }
                double distance = Math.sqrt(v.distance());
                int steps = distance < 12 ? 36 : (distance < 26 ? 26 : 18);
                if (reduced) {
                    steps = Math.max(14, steps - 8);
                }
                Vec3 size = v.max().subtract(v.min());
                double pixels = Math.min((double) main.width * main.height,
                        (double) main.height * main.height * size.lengthSqr() / (Math.max(2, distance * distance) * 2.2));
                if (sampleBudget > 13_000_000) {
                    steps = 14;
                }
                if (sampleBudget > 26_000_000 && distance > 18) {
                    continue;
                }
                sampleBudget += pixels * steps;

                shader.safeGetUniform("VolumeToView").set(v.pose());
                shader.safeGetUniform("ViewToVolume").set(new Matrix4f(v.pose()).invert());
                shader.safeGetUniform("BoundsMin").set((float) v.min().x, (float) v.min().y, (float) v.min().z);
                shader.safeGetUniform("BoundsMax").set((float) v.max().x, (float) v.max().y, (float) v.max().z);
                shader.safeGetUniform("Params").set(v.mode(), v.time(), v.phase(), v.strength());
                shader.safeGetUniform("Shape").set(v.radius(), (float) steps, 0.0F, (float) v.trail().length);
                VfxPalette pal = v.palette();
                shader.safeGetUniform("ColorEdge").set(pal.edge()[0], pal.edge()[1], pal.edge()[2]);
                shader.safeGetUniform("ColorMid").set(pal.mid()[0], pal.mid()[1], pal.mid()[2]);
                shader.safeGetUniform("ColorCore").set(pal.core()[0], pal.core()[1], pal.core()[2]);
                int len = v.trail().length;
                for (int n = 0; n < 7; n++) {
                    Vec3 p = n < len ? v.trail()[n] : Vec3.ZERO;
                    // 头部宽度对齐（已缩放的）核心半径，头粗尾细
                    float w = n < len ? v.radius() * (1.0F - 0.72F * n / 6.0F) : 0.0F;
                    shader.safeGetUniform("Tail" + n).set((float) p.x, (float) p.y, (float) p.z, w);
                }
                cube(v.min(), v.max());
                rendered++;
            }
        } finally {
            state.restore();
        }
    }

    /** 向外绕序的闭合六面；前向剔除后只剩退出面被光栅化。 */
    private static void cube(Vec3 lo, Vec3 hi) {
        double x = lo.x, y = lo.y, z = lo.z, X = hi.x, Y = hi.y, Z = hi.z;
        BufferBuilder builder = RenderSystem.renderThreadTesselator().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad(builder, x, y, z, x, Y, z, X, Y, z, X, y, z); // -Z
        quad(builder, x, y, Z, X, y, Z, X, Y, Z, x, Y, Z); // +Z
        quad(builder, x, y, z, x, y, Z, x, Y, Z, x, Y, z); // -X
        quad(builder, X, y, z, X, Y, z, X, Y, Z, X, y, Z); // +X
        quad(builder, x, y, z, X, y, z, X, y, Z, x, y, Z); // -Y
        quad(builder, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z); // +Y
        BufferUploader.drawWithShader(builder.buildOrThrow());
    }

    private static void quad(BufferBuilder builder, double... xyz) {
        for (int i = 0; i < 12; i += 3) {
            builder.addVertex((float) xyz[i], (float) xyz[i + 1], (float) xyz[i + 2]);
        }
    }

    /** 每趟快照一次真实 GL 状态，finally 精确恢复（含 FBO/viewport/混合/cull/纹理单元/着色器）。 */
    private static final class State {
        final boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        final int cullMode = GL11.glGetInteger(GL11.GL_CULL_FACE_MODE);
        final int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        final int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final int equationRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        final int equationAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final int[] viewport = new int[4];
        final ShaderInstance priorShader = RenderSystem.getShader();
        final int texture0;

        State() {
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            RenderSystem.activeTexture(GL13.GL_TEXTURE0);
            texture0 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            RenderSystem.activeTexture(active);
        }

        void restore() {
            RenderSystem.depthMask(depthWrite);
            if (depthTest) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
            GL11.glCullFace(cullMode);
            if (cull) {
                RenderSystem.enableCull();
            } else {
                RenderSystem.disableCull();
            }
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            GL20.glBlendEquationSeparate(equationRgb, equationAlpha);
            if (blend) {
                RenderSystem.enableBlend();
            } else {
                RenderSystem.disableBlend();
            }
            RenderSystem.activeTexture(GL13.GL_TEXTURE0);
            RenderSystem.bindTexture(texture0);
            RenderSystem.activeTexture(active);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            RenderSystem.setShader(() -> priorShader);
        }
    }

    // ===================== 发射器状态 =====================

    private static final class OrbState {
        Vec3 prevPos;
        Vec3 pos;
        float radius;
        float strength;
        float phase;
        float scale;
        VfxPalette palette;
        long lastTick;
    }

    private static final class FlightState {
        Vec3 prevPos;
        Vec3 pos;
        Vec3 dir;
        float radius;
        float scale;
        VfxPalette palette;
        long lastTick;
        final Trail trail = new Trail();
    }

    private static final class AuraState {
        Vec3 prevPos;
        Vec3 pos;
        float halfX;
        float halfY;
        float halfZ;
        float strength;
        VfxPalette palette;
        long lastTick;
    }

    private static final class Trail {
        final Deque<TrailPoint> positions = new ArrayDeque<>();
    }

    private record TrailPoint(Vec3 position, float time) {
    }

    private record ImpactRec(Vec3 pos, float radius, float startTime, VfxPalette palette, float scale) {
    }

    // ===================== 推送参数 / 配色（原 vfx 包，内聚到本类，减少文件数） =====================

    /** 飞行体积参数：世界位置、朝向（一般为速度方向）、核心半径、整体缩放、配色。 */
    public record FlightVolume(Vec3 pos, Vec3 dir, float radius, float scale, VfxPalette palette) {
    }

    /** 径向雾球参数：世界位置、半径、密度强度、归一化进度 phase、整体缩放、配色。 */
    public record OrbVolume(Vec3 pos, float radius, float strength, float phase, float scale, VfxPalette palette) {
    }

    /** 体积雾配色（边缘 / 中间 / 内核三色）。调用方自由传入，使特效与具体实体/“觉醒与否”解耦。 */
    public record VfxPalette(float[] edge, float[] mid, float[] core) {

        /** 李紫（觉醒女巫现状）。 */
        public static final VfxPalette PLUM = new VfxPalette(
                new float[]{0.18F, 0.025F, 0.30F},
                new float[]{0.67F, 0.15F, 0.80F},
                new float[]{0.97F, 0.57F, 0.94F});

        /** 天蓝（普通女巫）。 */
        public static final VfxPalette SKY = new VfxPalette(
                new float[]{0.02F, 0.10F, 0.30F},
                new float[]{0.15F, 0.60F, 0.95F},
                new float[]{0.55F, 0.85F, 1.00F});

        /** 便捷：觉醒=李紫，普通=天蓝。 */
        public static VfxPalette evolved(boolean evolved) {
            return evolved ? PLUM : SKY;
        }
    }
}
