package org.liziyowo.mineclash.client.renderer;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 超级骑士「砸地」的白色冲击波：落地瞬间在地面炸开一圈纯白气浪环，随时间向外扩散、
 * 逐渐变淡直至消失。由波前（竖直倾斜环墙）、贴地环带、内圈亮环三层构成。
 *
 * <p>位置与最大半径在 {@link #spawn} 时快照，特效在原地播完，不随实体移动。</p>
 */
public final class ShockwaveRenderer {

    /** 超过该距离（平方）的冲击波不绘制。 */
    private static final double MAX_DIST_SQ = 64.0D * 64.0D;
    /** 圆周分段数。 */
    private static final int SEGMENTS = 48;

    private static final List<Wave> WAVES = new ArrayList<>();

    private record Wave(Vec3 pos, double maxRadius, int age, int life) {
    }

    private ShockwaveRenderer() {
    }

    /**
     * 由网络包处理器调用：在指定位置登记一圈白色冲击波。
     *
     * @param x         命中点 x
     * @param y         命中点 y（一般取砸地者的脚底高度）
     * @param z         命中点 z
     * @param maxRadius 扩散到的最大半径（格）
     * @param lifeTicks 存活 tick 数
     */
    public static void spawn(double x, double y, double z, double maxRadius, int lifeTicks) {
        // 防止极端情况下刷出过多冲击波导致列表无界增长
        if (WAVES.size() > 16) {
            WAVES.remove(0);
        }
        WAVES.add(new Wave(new Vec3(x, y, z), maxRadius, 0, lifeTicks));
    }

    /** 每个客户端 tick 推进年龄，到期的移除。 */
    public static void tick() {
        for (int i = 0; i < WAVES.size(); ) {
            Wave wave = WAVES.get(i);
            int age = wave.age() + 1;
            if (age >= wave.life()) {
                WAVES.remove(i);
            } else {
                WAVES.set(i, new Wave(wave.pos(), wave.maxRadius(), age, wave.life()));
                i++;
            }
        }
    }

    /**
     * 在世界渲染的半透明之后阶段绘制所有活跃冲击波。
     *
     * @param camera       当前相机
     * @param poseStack    相机旋转矩阵
     * @param bufferSource 即时缓冲，顶点随后由调用方统一 endBatch
     * @param partialTick  渲染插值
     */
    public static void render(Camera camera, PoseStack poseStack,
                              MultiBufferSource bufferSource, float partialTick) {
        if (WAVES.isEmpty()) {
            return;
        }
        Vec3 camPos = camera.getPosition();
        VertexConsumer out = bufferSource.getBuffer(MineClashRenderTypes.SHOCKWAVE);

        for (Wave wave : WAVES) {
            float age = wave.age() + partialTick;
            if (age < 0.0F || age >= wave.life()) {
                continue;
            }
            Vec3 pos = wave.pos();
            if (pos.distanceToSqr(camPos) > MAX_DIST_SQ) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
            draw(out, poseStack.last().pose(), wave, age);
            poseStack.popPose();
        }
    }

    /** 绘制一圈冲击波。{@code age} 为 0..{@code life} 的浮点年龄。 */
    private static void draw(VertexConsumer out, Matrix4f pose, Wave wave, float age) {
        int life = wave.life();
        double maxRadius = wave.maxRadius();
        float t = age / life;

        // 扩散包络：起步快、随后减速冲出（ease-out）
        double grow = 1.0D - Math.pow(1.0D - t, 2.6D);
        double radius = maxRadius * grow;

        // 亮度包络：起手最亮，平滑收尾到 0
        float fade = 1.0F - t;
        // 立体包络：整体压低贴地，随扩散更快压平
        double height = maxRadius * 0.22D * (1.0D - 0.75D * t);
        // 环带厚度：随扩散略变薄
        double thickness = maxRadius * 0.14D * (1.0D - 0.45D * t);
        double inner = Math.max(0.0D, radius - thickness);

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = i * (Math.PI * 2.0D / SEGMENTS);
            double a1 = (i + 1) * (Math.PI * 2.0D / SEGMENTS);

            // 1) 波前：内沿贴地、外沿抬高的倾斜环墙
            Vec3 b0 = radial(a0, radius);
            Vec3 b1 = radial(a1, radius);
            Vec3 c0 = radial(a0, radius + thickness).add(0.0D, height, 0.0D);
            Vec3 c1 = radial(a1, radius + thickness).add(0.0D, height, 0.0D);
            quad(out, pose, 1.0F, 1.0F, 1.0F, 0.55F * fade, b0, b1, c1, c0);

            // 2) 贴地环带：脚下的一圈实底
            Vec3 i0 = radial(a0, inner);
            Vec3 i1 = radial(a1, inner);
            Vec3 o0 = radial(a0, radius);
            Vec3 o1 = radial(a1, radius);
            quad(out, pose, 1.0F, 1.0F, 1.0F, 0.40F * fade, i0, i1, o1, o0);

            // 3) 内圈亮环：稍靠内、更亮的细环，强化锐利感
            Vec3 j0 = radial(a0, inner);
            Vec3 j1 = radial(a1, inner);
            Vec3 k0 = radial(a0, inner + thickness * 0.45D).add(0.0D, height * 0.35D, 0.0D);
            Vec3 k1 = radial(a1, inner + thickness * 0.45D).add(0.0D, height * 0.35D, 0.0D);
            quad(out, pose, 1.0F, 1.0F, 1.0F, 0.70F * fade, j0, j1, k1, k0);
        }
    }

    /** 水平面上的一个点（y = 0），由极角与半径给出。 */
    private static Vec3 radial(double ang, double radius) {
        return new Vec3(Math.cos(ang) * radius, 0.0D, Math.sin(ang) * radius);
    }

    private static void quad(VertexConsumer out, Matrix4f pose, float r, float g, float b, float a,
                             Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3) {
        vertex(out, pose, r, g, b, a, p0);
        vertex(out, pose, r, g, b, a, p1);
        vertex(out, pose, r, g, b, a, p2);
        vertex(out, pose, r, g, b, a, p3);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose,
                               float r, float g, float b, float a, Vec3 p) {
        out.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
    }
}
