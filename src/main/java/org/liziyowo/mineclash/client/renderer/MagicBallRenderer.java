package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.entity.projectile.MagicBall;

/**
 * 魔球自身不渲染实体模型——视觉仅由体积雾（雾状球壳 + 尾部）呈现，见 {@link VolumetricVfxRenderer}。
 * 这里保留一个空渲染器占位：实体仍正常参与世界更新/碰撞，但不绘制任何 GeckoLib 模型。
 */
public class MagicBallRenderer extends EntityRenderer<MagicBall> {
    public MagicBallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MagicBall entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        // 故意不绘制任何模型
    }

    @Override
    public ResourceLocation getTextureLocation(MagicBall entity) {
        return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;
    }
}
