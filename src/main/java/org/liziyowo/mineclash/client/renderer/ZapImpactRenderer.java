package org.liziyowo.mineclash.client.renderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 电击车「命中特效」渲染器（{@link MineClashRenderTypes#ZAP_IMPACT}，叠加混合）：
 * 命中瞬间炸开五层电光 —— 爆闪圆盘、冲击波圆环、放射电弧、放电尖刺、电爬。
 *
 * <p>命中点与尺寸在 {@link #spawn} 时快照，故目标随后死亡/移除特效仍会原地播完。</p>
 */
public final class ZapImpactRenderer {

    /** 超过该距离（平方）的特效不绘制。 */
    private static final double MAX_DIST_SQ = 64.0D * 64.0D;
    /** 发光圆盘的分段数。 */
    private static final int DISC_SEGMENTS = 24;
    /** 冲击波圆环的分段数。 */
    private static final int RING_SEGMENTS = 32;
    /** 放射电弧条数。 */
    private static final int RAYS = 14;
    /** 放电尖刺条数。 */
    private static final int SPIKES = 5;
    /** 电爬弧条数。 */
    private static final int CRAWL = 6;
    /** 整体不透明度系数：所有层的 alpha 都乘以此值，越低整体越淡。 */
    private static final float OPACITY = 0.6F;

    private static final List<Impact> IMPACTS = new ArrayList<>();
    private static int SEQ = 0;

    private record Impact(Vec3 pos, double size, int seq, int age, int life) {
    }

    private ZapImpactRenderer() {
    }

    /**
     * 由网络包处理器调用：以电流与目标身体的接触点为命中点，登记一次命中特效。
     *
     * @param sourceId  来源实体 id（电击车），用于把命中点从体心修正到接触面；为空则回退到体心
     * @param targetId  目标实体 id，用来取命中点与体积（大体型炸得更大）
     * @param sizeScale 整体尺寸缩放：所有几何半径/长度都按此比例缩放，控制特效多大
     * @param lifeTicks 该次特效存活 tick 数
     */
    public static void spawn(int sourceId, int targetId, double sizeScale, int lifeTicks) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        Entity entity = level.getEntity(targetId);
        if (entity == null) {
            return;
        }
        var box = entity.getBoundingBox();
        Vec3 center = box.getCenter();
        // 命中点取电流与目标身体的接触点（来源→体心 与包围盒的入射面），而非体心
        Vec3 pos = center;
        Entity source = level.getEntity(sourceId);
        if (source != null) {
            Vec3 from = source.position().add(0.0D, 1.16D, 0.0D); // 与电弧起点（头顶线圈）同高，使命中点与弧端对齐
            pos = box.clip(from, center).orElse(center);
        }
        double size = Math.max(0.25D,
                (box.getXsize() + box.getYsize() + box.getZsize()) / 3.0D * 0.9D) * sizeScale;
        if (IMPACTS.size() > 16) {
            IMPACTS.remove(0);
        }
        IMPACTS.add(new Impact(pos, size, ++SEQ, 0, lifeTicks));
    }

    /** 每个客户端 tick 推进年龄，到期的移除。 */
    public static void tick() {
        for (int i = 0; i < IMPACTS.size(); ) {
            Impact impact = IMPACTS.get(i);
            int age = impact.age() + 1;
            if (age >= impact.life()) {
                IMPACTS.remove(i);
            } else {
                IMPACTS.set(i, new Impact(impact.pos(), impact.size(), impact.seq(), age, impact.life()));
                i++;
            }
        }
    }

    /**
     * 在世界渲染的半透明之后阶段绘制所有活跃命中特效。
     *
     * @param level        客户端主世界
     * @param camera       当前相机
     * @param poseStack    相机旋转矩阵
     * @param bufferSource 即时缓冲，顶点随后由调用方统一 endBatch
     * @param partialTick  渲染插值
     */
    public static void render(ClientLevel level, Camera camera, PoseStack poseStack,
                              MultiBufferSource bufferSource, float partialTick) {
        if (IMPACTS.isEmpty()) {
            return;
        }
        Vec3 camPos = camera.getPosition();
        VertexConsumer out = bufferSource.getBuffer(MineClashRenderTypes.ZAP_IMPACT);

        for (Impact impact : IMPACTS) {
            float age = impact.age() + partialTick;
            if (age < 0.0F || age >= impact.life()) {
                continue;
            }
            Vec3 pos = impact.pos();
            if (pos.distanceToSqr(camPos) > MAX_DIST_SQ) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
            Matrix4f pose = poseStack.last().pose();
            // 局部系里相机的位置（仅平移，无旋转）
            Vec3 camLocal = camPos.subtract(pos);
            // 帧号驱动的重掷：约每 1/3 tick 换一套随机数，形成电光闪烁
            Random random = new Random(impact.seq() * 7919L + (long) (int) (age * 3.0F));
            draw(out, pose, camLocal, impact.size(), age, impact.life(), random);
            poseStack.popPose();
        }
    }

    /** 绘制一次命中特效的五层结构。{@code age} 为 0..{@code life} 的浮点年龄。 */
    private static void draw(VertexConsumer out, Matrix4f pose, Vec3 camLocal,
                             double size, float age, int life, Random random) {
        float t = age / (float) life;
        // 亮度包络：起手最亮，线性平滑衰减到 0
        float flash = 1.0F - t;
        // 尺寸包络：先膨胀，末段回缩，使光团「缩小 + 变暗」消散
        float growth = (float) (Math.sqrt(Math.min(1.0F, t * 1.8F)) * (1.0D - 0.5D * Math.pow(t, 3.0D)));

        // 相机平面正交基（圆盘/圆环/尖刺都在该平面内展开，保证正面可见）
        Vec3 toCam = camLocal.lengthSqr() > 1.0E-6D ? camLocal.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 right = toCam.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() > 1.0E-6D ? right.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
        Vec3 up = right.cross(toCam).normalize();

        // 1) 爆闪：三层发光圆盘，外侧蓝晕、内侧白核，叠加混合 → 中央爆亮
        double radius = size * (0.35D + 1.15D * growth);
        disc(out, pose, right, up, radius * 1.70D, 0.30F, 0.62F, 1.00F, 0.55F * flash * OPACITY);
        disc(out, pose, right, up, radius * 0.95D, 0.62F, 0.86F, 1.00F, 0.70F * flash * OPACITY);
        disc(out, pose, right, up, radius * 0.45D, 1.00F, 1.00F, 1.00F, 0.95F * flash * OPACITY);

        // 2) 冲击波圆环：两道快速外扩的细环
        for (int i = 0; i < 2; i++) {
            float rt = Mth.clamp(t * (i == 0 ? 1.35F : 0.95F), 0.0F, 1.0F);
            double ringRadius = size * (0.25D + 2.60D * rt);
            float alpha = (1.0F - rt) * (i == 0 ? 0.85F : 0.50F) * flash * OPACITY;
            ring(out, pose, right, up, ringRadius, ringRadius + size * 0.14D,
                    0.55F, 0.85F, 1.00F, alpha);
        }

        // 3) 放射电弧：向三维四周迸出的两段式折线
        for (int i = 0; i < RAYS; i++) {
            Vec3 dir = randomDir(random);
            double len = size * (0.5D + 0.9D * random.nextDouble()) * (0.6D + 0.8D * flash);
            Vec3 mid = dir.scale(len);
            Vec3 tail = mid.add(randomDir(random).scale(len * 0.4D));
            ribbon(out, pose, camLocal, Vec3.ZERO, mid, size * 0.05D, 0.55F, 0.85F, 1.00F,
                    0.70F * flash * OPACITY);
            ribbon(out, pose, camLocal, mid, tail, size * 0.03D, 0.90F, 0.97F, 1.00F,
                    0.55F * flash * OPACITY);
        }

        // 4) 放电尖刺：上下方向的细长弧，强调电往上窜
        for (int i = 0; i < SPIKES; i++) {
            double ang = random.nextDouble() * Math.PI * 2.0D;
            Vec3 dir = right.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
            Vec3 base = dir.scale(size * 0.2D).add(0.0D, size * 0.2D * flash, 0.0D);
            Vec3 tip = base.add(0.0D, size * (0.6D + 0.5D * random.nextDouble()) * flash, 0.0D);
            ribbon(out, pose, camLocal, base, tip, size * 0.035D, 0.60F, 0.88F, 1.00F,
                    0.50F * flash * OPACITY);
        }

        // 5) 电爬：命中点四周随机短弧，淡出比爆闪稍慢，留下余韵
        float crawlAlpha = (1.0F - t) * 0.50F * OPACITY;
        for (int i = 0; i < CRAWL; i++) {
            Vec3 base = randomDir(random).scale(size * (0.4D + 0.7D * random.nextDouble()));
            Vec3 tail = base.add(randomDir(random).scale(size * (0.25D + 0.4D * random.nextDouble())));
            ribbon(out, pose, camLocal, base, tail, size * 0.03D, 0.70F, 0.90F, 1.00F, crawlAlpha);
        }
    }

    /** 相机平面内的发光圆盘（QUADS 用末两点重合的退化四边形拼出三角扇）。 */
    private static void disc(VertexConsumer out, Matrix4f pose, Vec3 right, Vec3 up,
                             double radius, float r, float g, float bl, float alpha) {
        if (alpha <= 0.0F || radius <= 1.0E-4D) {
            return;
        }
        Vec3 prev = right.scale(radius);
        for (int i = 1; i <= DISC_SEGMENTS; i++) {
            double ang = i * (Math.PI * 2.0D / DISC_SEGMENTS);
            Vec3 cur = right.scale(Math.cos(ang) * radius).add(up.scale(Math.sin(ang) * radius));
            vertex(out, pose, r, g, bl, alpha, Vec3.ZERO);
            vertex(out, pose, r, g, bl, alpha, prev);
            vertex(out, pose, r, g, bl, alpha, cur);
            vertex(out, pose, r, g, bl, alpha, cur);
            prev = cur;
        }
    }

    /** 相机平面内的圆环带（内径 inner、外径 outer）。 */
    private static void ring(VertexConsumer out, Matrix4f pose, Vec3 right, Vec3 up,
                             double inner, double outer, float r, float g, float bl, float alpha) {
        if (alpha <= 0.0F || outer <= inner) {
            return;
        }
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = i * (Math.PI * 2.0D / RING_SEGMENTS);
            double a1 = (i + 1) * (Math.PI * 2.0D / RING_SEGMENTS);
            vertex(out, pose, r, g, bl, alpha, radial(right, up, a0, inner));
            vertex(out, pose, r, g, bl, alpha, radial(right, up, a0, outer));
            vertex(out, pose, r, g, bl, alpha, radial(right, up, a1, outer));
            vertex(out, pose, r, g, bl, alpha, radial(right, up, a1, inner));
        }
    }

    private static Vec3 radial(Vec3 right, Vec3 up, double ang, double radius) {
        return right.scale(Math.cos(ang) * radius).add(up.scale(Math.sin(ang) * radius));
    }

    /**
     * 沿 a→b 画一条发光薄带：用「线段中点指向相机」的向量作偏移方向，始终正对镜头。
     */
    private static void ribbon(VertexConsumer out, Matrix4f pose, Vec3 camLocal,
                               Vec3 a, Vec3 b, double width,
                               float r, float g, float bl, float alpha) {
        if (alpha <= 0.0F) {
            return;
        }
        Vec3 mid = a.add(b).scale(0.5D);
        Vec3 side = b.subtract(a).cross(camLocal.subtract(mid));
        if (side.lengthSqr() < 1.0E-8D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }
        side = side.normalize().scale(width);
        vertex(out, pose, r, g, bl, alpha, a.add(side));
        vertex(out, pose, r, g, bl, alpha, b.add(side));
        vertex(out, pose, r, g, bl, alpha, b.subtract(side));
        vertex(out, pose, r, g, bl, alpha, a.subtract(side));
    }

    /** 均匀随机单位向量（世界轴对齐；局部系仅平移不旋转，可直接使用）。 */
    private static Vec3 randomDir(Random random) {
        double theta = random.nextDouble() * Math.PI * 2.0D;
        double z = random.nextDouble() * 2.0D - 1.0D;
        double s = Math.sqrt(Math.max(0.0D, 1.0D - z * z));
        return new Vec3(s * Math.cos(theta), z, s * Math.sin(theta));
    }

    private static void vertex(VertexConsumer out, Matrix4f pose,
                               float r, float g, float bl, float alpha, Vec3 p) {
        out.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, alpha).endVertex();
    }
}
