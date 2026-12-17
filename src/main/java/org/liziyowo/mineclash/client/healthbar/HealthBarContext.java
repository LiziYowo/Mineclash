package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

/**
 * 图层渲染时共享的上下文；poseStack 已经完成锚点、相机朝向与缩放变换。
 */
public record HealthBarContext(
        LivingEntity entity,
        HealthBarLayout layout,
        HealthBarStyle style,
        ShieldBarStyle shieldStyle,
        HealthBarBadgeStyle badgeStyle,
        PoseStack poseStack,
        MultiBufferSource buffer,
        float partialTick
) {
    public Matrix4f matrix() {
        return poseStack.last().pose();
    }

    public HealthBarContext withBuffer(MultiBufferSource replacement) {
        return new HealthBarContext(entity, layout, style, shieldStyle, badgeStyle, poseStack, replacement, partialTick);
    }
}
