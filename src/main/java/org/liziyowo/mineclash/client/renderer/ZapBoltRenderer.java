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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 电击车攻击时从头顶射向目标的电弧：源点与命中点之间的抖动折线，逐段画成
 * 「宽蓝晕 → 浅蓝 → 细白核」三层，中段甩出分叉，生命周期内线性淡出。
 *
 * <p>抖动幅度按 {@code sin(π·f)} 包络（两端收拢、中间最猛）；带子用「中点指向相机」
 * 的向量定向，始终正对镜头；随机种子由源 id + seq + 帧号决定，约每半 tick 重掷一次。
 * 起点在脚下上方 {@value START_HEIGHT} 格，终点取目标包围盒中心。命中点的电光由
 * {@link ZapImpactRenderer} 单独负责。</p>
 */
public final class ZapBoltRenderer {

    /** 折线分段数。 */
    private static final int SEGMENTS = 12;
    /** 起点相对脚底高度（电击车顶部线圈）。 */
    private static final double START_HEIGHT = 1.16D;
    /** 折线抖动振幅（格）。 */
    private static final double JITTER = 0.17D;
    /** 中层浅蓝带的宽度相对主干光晕层的比例。 */
    private static final double WIDTH_MID_RATIO = 0.36D;
    /** 内层白核的宽度相对主干光晕层的比例。 */
    private static final double WIDTH_CORE_RATIO = 0.12D;
    /** 分叉的宽度相对主干光晕层的比例。 */
    private static final double WIDTH_BRANCH_RATIO = 0.16D;
    /** 超过该距离（平方）的电弧不绘制。 */
    private static final double MAX_DIST_SQ = 64.0D * 64.0D;

    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static int SEQ = 0;

    private record Bolt(int sourceId, int targetId, int seq, int age, int life, double width) {
    }

    private ZapBoltRenderer() {
    }

    /**
     * 由网络包处理器调用：登记一条从 source 指向 target 的电弧。
     *
     * @param lifeTicks 该条电弧存活 tick 数（由调用方指定）
     * @param width     主干光晕层宽度（格），其余两层与分叉按固定比例由它派生
     */
    public static void spawn(int sourceId, int targetId, int lifeTicks, double width) {
        // 防止极端情况下刷出过多电弧导致列表无界增长
        if (BOLTS.size() > 32) {
            BOLTS.remove(0);
        }
        BOLTS.add(new Bolt(sourceId, targetId, ++SEQ, 0, lifeTicks, width));
    }

    /** 每个客户端 tick 推进电弧年龄，到期的移除。 */
    public static void tick() {
        for (int i = 0; i < BOLTS.size(); ) {
            Bolt bolt = BOLTS.get(i);
            int age = bolt.age() + 1;
            if (age >= bolt.life()) {
                BOLTS.remove(i);
            } else {
                BOLTS.set(i, new Bolt(bolt.sourceId(), bolt.targetId(), bolt.seq(), age, bolt.life(),
                        bolt.width()));
                i++;
            }
        }
    }

    /**
     * 在世界渲染的半透明之后阶段绘制所有活跃电弧。
     *
     * @param level        客户端主世界
     * @param camera       当前相机
     * @param poseStack    相机旋转矩阵（局部顶点经其变换后即为相机空间坐标）
     * @param bufferSource 即时缓冲，顶点随后由调用方统一 endBatch
     * @param partialTick  渲染插值
     */
    public static void render(ClientLevel level, Camera camera, PoseStack poseStack,
                              MultiBufferSource bufferSource, float partialTick) {
        if (BOLTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Vec3 camPos = camera.getPosition();
        VertexConsumer out = bufferSource.getBuffer(MineClashRenderTypes.ZAP_ARC);

        for (Bolt bolt : BOLTS) {
            Entity sourceEntity = level.getEntity(bolt.sourceId());
            Entity targetEntity = level.getEntity(bolt.targetId());
            if (!(sourceEntity instanceof LivingEntity source)
                    || !(targetEntity instanceof LivingEntity target)) {
                continue;
            }
            // 只跳过已移除的实体：源/目标死亡也让电弧原地淡完，避免半途硬切
            if (source.isRemoved() || target.isRemoved()) {
                continue;
            }

            float age = bolt.age() + partialTick;
            if (age < 0.0F || age >= bolt.life()) {
                continue;
            }

            // 起点：头顶线圈；终点：电流与目标身体的接触点（线段 from→体心 与包围盒的入射面），而非体心
            Vec3 from = source.getPosition(partialTick).add(0.0D, START_HEIGHT, 0.0D);
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            Vec3 end = target.getBoundingBox().clip(from, targetCenter).orElse(targetCenter);
            if (from.distanceToSqr(camPos) > MAX_DIST_SQ) {
                continue;
            }
            Vec3 axis = end.subtract(from);
            if (axis.lengthSqr() < 0.01D) {
                continue;
            }

            // side/up：与主方向正交的平面，用于给折线点施加抖动偏移（世界系，与相机无关）
            Vec3 side = axis.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (side.lengthSqr() < 1.0E-4D) {
                side = new Vec3(1.0D, 0.0D, 0.0D);
            }
            side = side.normalize();
            Vec3 up = side.cross(axis).normalize();

            // 形状种子：源 id + 出手序号 + 帧号（约每半 tick 重掷一次）
            long seed = ((long) bolt.sourceId() << 32)
                    ^ bolt.seq() * 9137L ^ (long) (int) (age * 2.0F);
            Random arcRandom = new Random(seed);
            float fade = 1.0F - age / bolt.life();
            // 主干光晕层宽度（由调用方指定），其余两层与分叉按比例派生
            double width = bolt.width();

            // 以源点为原点建立相机相对坐标系（相机在该局部系中的位置 = camPos - from）
            poseStack.pushPose();
            poseStack.translate(from.x - camPos.x, from.y - camPos.y, from.z - camPos.z);
            Matrix4f pose = poseStack.last().pose();
            Vec3 camLocal = camPos.subtract(from);

            // 主干电弧
            Vec3 prev = Vec3.ZERO;
            for (int i = 1; i <= SEGMENTS; i++) {
                double f = i / (double) SEGMENTS;
                double amount = Math.sin(Math.PI * f) * JITTER;
                Vec3 next = Vec3.ZERO.add(axis.scale(f))
                        .add(side.scale((arcRandom.nextDouble() * 2.0D - 1.0D) * amount))
                        .add(up.scale((arcRandom.nextDouble() * 2.0D - 1.0D) * amount));

                ribbon(out, pose, camLocal, prev, next, width, 0.20F, 0.63F, 1.00F, 0.38F * fade);
                ribbon(out, pose, camLocal, prev, next, width * WIDTH_MID_RATIO,
                        0.65F, 0.90F, 1.00F, 0.88F * fade);
                ribbon(out, pose, camLocal, prev, next, width * WIDTH_CORE_RATIO,
                        1.00F, 1.00F, 1.00F, fade);

                // 中段甩出两条分叉，方向相反
                if (i == 5 || i == 9) {
                    Vec3 branch = next.add(axis.scale(0.12D))
                            .add(side.scale((i == 5 ? 1.0D : -1.0D) * 0.3D));
                    ribbon(out, pose, camLocal, next, branch, width * WIDTH_BRANCH_RATIO,
                            0.60F, 0.85F, 1.00F, 0.65F * fade);
                }
                prev = next;
            }

            poseStack.popPose();
        }
    }

    /** 沿 a→b 画一条正对镜头的发光薄带（{@code camLocal} 为相机在局部系中的位置）。 */
    private static void ribbon(VertexConsumer out, Matrix4f pose, Vec3 camLocal,
                               Vec3 a, Vec3 b, double width,
                               float r, float g, float bl, float alpha) {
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

    private static void vertex(VertexConsumer out, Matrix4f pose,
                               float r, float g, float bl, float alpha, Vec3 p) {
        out.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, alpha).endVertex();
    }
}
