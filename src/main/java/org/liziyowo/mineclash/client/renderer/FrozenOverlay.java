package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 「冰冻」状态共用的视觉常量与渲染入口（参考 royale-spells）。
 *
 * <p>不画实心冰块，而是：本体保持冻结姿态照常绘制后，叠一层淡蓝半透明冰霜罩色
 * （{@link #FROST_COLOR}），再沿实体碰撞盒画一圈薄壁冰墙 + 顶板（原版冰材质，双面可见）。</p>
 *
 * <p>冰壳尺寸直接由碰撞盒（{@code getBbWidth} + 固定余量）得出，不重放模型量边界，故不随
 * 本帧动画摆动。调用点执行时顶点已是相机相对世界坐标，无需再碰矩阵。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class FrozenOverlay {

    /** 直接复用原版冰块材质，冰壳外观与原版冰一致。 */
    public static final ResourceLocation ICE_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/block/ice.png");

    /** 冰块顶点色（ARGB）。白色即可，半透明由原版 ice.png 的 alpha 通道呈现。 */
    public static final int ICE_COLOR = 0xFFFFFFFF;

    /** 叠在本体上的冰霜罩色（ARGB）：淡蓝、约 1/3 不透明，alpha 越高越“发白结霜”。 */
    public static final int FROST_COLOR = FastColor.ARGB32.color(84, 200, 230, 255);

    /** 冰壳水平方向超出实体碰撞盒的单侧余量（royale 约每侧 0.08）。 */
    public static final float ICE_SHELL_PAD = 0.08F;

    /** 顶板高出实体包围盒顶部的余量（royale 约 0.12）。 */
    public static final float ICE_TOP_CLEAR = 0.12F;

    /** 冰墙厚度（世界格，royale 约 0.07）。 */
    public static final float ICE_WALL_THICKNESS = 0.07F;

    /** 顶板厚度（世界格，royale 约 0.06）。 */
    public static final float ICE_TOP_THICKNESS = 0.06F;

    private FrozenOverlay() {
    }

    /**
     * 按实体碰撞盒画一圈薄壁冰壳：以包围盒水平中心为轴、脚底为底，水平每侧留
     * {@link #ICE_SHELL_PAD}，顶板高出 {@link #ICE_TOP_CLEAR}；底面不封口（贴地）。
     * 调用点的顶点已是相机相对世界坐标，内部减去相机位置后直接使用。
     */
    public static void renderIceShell(VertexConsumer consumer, LivingEntity entity, int packedLight) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        AABB box = entity.getBoundingBox();
        float half = entity.getBbWidth() * 0.5F + ICE_SHELL_PAD;
        float cx = (float) ((box.minX + box.maxX) * 0.5 - cam.x);
        float cz = (float) ((box.minZ + box.maxZ) * 0.5 - cam.z);
        float feet = (float) (box.minY - cam.y);
        float top = (float) (box.maxY - cam.y) + ICE_TOP_CLEAR;
        float x0 = cx - half;
        float x1 = cx + half;
        float z0 = cz - half;
        float z1 = cz + half;
        drawShell(consumer, x0, feet, z0, x1, top, z1, packedLight);
    }

    private static void drawShell(VertexConsumer consumer,
                                  float x0, float y0, float z0,
                                  float x1, float y1, float z1,
                                  int packedLight) {
        if (x1 <= x0 || y1 <= y0 || z1 <= z0) {
            return;
        }
        // 四面薄墙：东西两面从最外侧接南北墙的内沿，避免四角重叠双倍混合
        drawBox(consumer, x0, y0, z0, x1, y1, z0 + ICE_WALL_THICKNESS, packedLight); // 北(z-)
        drawBox(consumer, x0, y0, z1 - ICE_WALL_THICKNESS, x1, y1, z1, packedLight); // 南(z+)
        drawBox(consumer, x0, y0, z0 + ICE_WALL_THICKNESS, x0 + ICE_WALL_THICKNESS, y1, z1 - ICE_WALL_THICKNESS,
                packedLight); // 西(x-)
        drawBox(consumer, x1 - ICE_WALL_THICKNESS, y0, z0 + ICE_WALL_THICKNESS, x1, y1, z1 - ICE_WALL_THICKNESS,
                packedLight); // 东(x+)
        // 顶板
        drawBox(consumer, x0, y1, z0, x1, y1 + ICE_TOP_THICKNESS, z1, packedLight);
    }

    private static void drawBox(VertexConsumer consumer,
                                float x0, float y0, float z0,
                                float x1, float y1, float z1,
                                int packedLight) {
        // 六个面，法线朝外。关闭了面剔除，顶点顺序不再影响可见性，只用于挂 UV 与法线。
        quad(consumer, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1.0F, 0.0F, 0.0F, packedLight);
        quad(consumer, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1.0F, 0.0F, 0.0F, packedLight);
        quad(consumer, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0.0F, 1.0F, 0.0F, packedLight);
        quad(consumer, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0.0F, -1.0F, 0.0F, packedLight);
        quad(consumer, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, 0.0F, 0.0F, 1.0F, packedLight);
        quad(consumer, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, 0.0F, 0.0F, -1.0F, packedLight);
    }

    private static void quad(VertexConsumer consumer,
                             float ax, float ay, float az,
                             float bx, float by, float bz,
                             float cx, float cy, float cz,
                             float dx, float dy, float dz,
                             float nx, float ny, float nz,
                             int packedLight) {
        float[][] corners = {
                {ax, ay, az},
                {bx, by, bz},
                {cx, cy, cz},
                {dx, dy, dz}
        };
        float[][] uv = {
                {0.0F, 0.0F},
                {1.0F, 0.0F},
                {1.0F, 1.0F},
                {0.0F, 1.0F}
        };
        for (int i = 0; i < 4; i++) {
            consumer.vertex(corners[i][0], corners[i][1], corners[i][2])
                    .color(ICE_COLOR)
                    .uv(uv[i][0], uv[i][1])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(packedLight)
                    .normal(nx, ny, nz)
                    .endVertex();
        }
    }
}
