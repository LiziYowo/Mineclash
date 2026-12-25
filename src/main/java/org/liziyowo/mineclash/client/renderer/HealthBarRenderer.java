package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarFade;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayerRegistry;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyleSelector;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.unit.ClashUnit;

import java.util.ArrayList;
import java.util.List;

/**
 * 生物头顶 HUD 渲染入口。
 *
 * <p>血条和护盾条在 {@code AFTER_LEVEL} 阶段绘制，晚于水、云和天气；等级牌与生命数字也在
 * 该阶段通过自定义 MC 字形着色器绘制，不再依赖实体渲染阶段和原版文字 shader。
 * 由于资源使用独立贴图，不能再依赖同一 RenderType 的顶点顺序：这里先收集可见实体上下文，
 * 再按图层顺序逐层渲染，并在每层结束后强制 flush，从而保证叠放顺序确定。</p>
 *
 * <p>等级牌和数字使用原版 MC 字体；底图/装饰层/文字层同样按注册顺序分批绘制。</p>
 */
public class HealthBarRenderer {
    /**
     * 1.20.1 的 EntityRenderDispatcher.cameraOrientation() 与 GameRenderer 的世界视图约定不一致，
     * 血条/等级牌的 billboard 朝向由调用方传入世界视图旋转的逆。
     */
    public static void renderAll(
            ClientLevel level,
            Frustum frustum,
            Vec3 cameraPos,
            float partialTick,
            MultiBufferSource.BufferSource buffer,
            Quaternionf cameraOrientation
    ) {
        if (!CRConfig.ENABLE_HEALTH_DISPLAY.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player localPlayer = minecraft.player;
        if (localPlayer == null) {
            return;
        }

        List<HealthBarContext> renderContexts = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity livingEntity)) {
                continue;
            }
            if (livingEntity instanceof Player player && player.isLocalPlayer()) {
                continue;
            }
            ClashUnit unit = ClashUnit.of(livingEntity);
            if (unit != null && !unit.shouldRenderHud()) {
                continue;
            }
            if (livingEntity.getMaxHealth() <= 0.0F) {
                continue;
            }
            boolean visible = isVisible(livingEntity, frustum, localPlayer);
            // 已离开视野或死亡的实体，只要淡出尚未结束，也继续生成上下文。
            if (!visible && !HealthBarFade.isPresenceActive(livingEntity)) {
                continue;
            }
            HealthBarFade.updatePresence(livingEntity, visible);

            HealthBarStyle style = HealthBarStyleSelector.barStyle(livingEntity);
            ShieldBarStyle shieldStyle = HealthBarStyleSelector.shieldStyle(livingEntity);
            HealthBarBadgeStyle badgeStyle = HealthBarStyleSelector.badgeStyle(livingEntity);
            HealthBarLayout layout = HealthBarLayout.create(livingEntity, style, shieldStyle, badgeStyle);

            double x = Mth.lerp(partialTick, entity.xOld, entity.getX()) - cameraPos.x;
            double y = Mth.lerp(partialTick, entity.yOld, entity.getY()) - cameraPos.y;
            double z = Mth.lerp(partialTick, entity.zOld, entity.getZ()) - cameraPos.z;
            PoseStack poseStack = new PoseStack();
            layout.applyWorldTransform(poseStack, x, y, z, cameraOrientation);
            HealthBarContext context = new HealthBarContext(
                    livingEntity, layout, style, shieldStyle, badgeStyle, poseStack, buffer, partialTick);
            renderContexts.add(context);
        }

        List<HealthBarContext> barContexts = new ArrayList<>();
        List<HealthBarContext> badgeContexts = new ArrayList<>();
        for (HealthBarContext context : renderContexts) {
            float presence = HealthBarFade.presenceAlpha(context.entity());
            if (presence <= 0.0F) {
                continue;
            }
            if (context.layout().showBars()) {
                float barAlpha = context.layout().barAlpha() * presence;
                if (barAlpha > 0.0F) {
                    barContexts.add(scaledContext(context, barAlpha));
                }
            }
            if (!(context.entity() instanceof ArmorStand)) {
                badgeContexts.add(scaledContext(context, presence));
            }
        }

        boolean drawBars = CRConfig.ENABLE_HEALTH_BAR.get();
        for (HealthBarLayer layer : HealthBarLayerRegistry.barLayers()) {
            if (drawBars) {
                for (HealthBarContext context : barContexts) {
                    layer.render(context);
                }
            }
            buffer.endBatch();
        }

        for (HealthBarLayer layer : HealthBarLayerRegistry.badgeLayers()) {
            for (HealthBarContext context : badgeContexts) {
                layer.render(context);
            }
            buffer.endBatch();
        }
    }

    private static boolean isVisible(LivingEntity entity, Frustum frustum, Player localPlayer) {
        if (frustum != null && !frustum.isVisible(entity.getBoundingBox().inflate(1.0D))) {
            return false;
        }
        if (!entity.isAlive()) {
            return false;
        }
        double renderDistance = CRConfig.HUD_RENDER_DISTANCE.get();
        if (localPlayer.distanceToSqr(entity) > renderDistance * renderDistance) {
            return false;
        }
        return !entity.isInvisibleTo(localPlayer);
    }

    private static HealthBarContext scaledContext(HealthBarContext context, float alpha) {
        if (alpha >= 0.999F) {
            return context;
        }
        return context.withBuffer(new AlphaBuffer(context.buffer(), alpha));
    }

    /** 给 HUD 图层的顶点颜色统一乘上透明度，用于整块血条/等级牌的淡入淡出。 */
    private static final class AlphaBuffer implements MultiBufferSource {
        private final MultiBufferSource delegate;
        private final float alpha;

        AlphaBuffer(MultiBufferSource delegate, float alpha) {
            this.delegate = delegate;
            this.alpha = Math.max(0.0F, Math.min(1.0F, alpha));
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            VertexConsumer consumer = delegate.getBuffer(type);
            if (alpha >= 0.999F) {
                return consumer;
            }
            return new AlphaVertexConsumer(consumer, alpha);
        }
    }

    private static final class AlphaVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final float alpha;

        AlphaVertexConsumer(VertexConsumer delegate, float alpha) {
            this.delegate = delegate;
            this.alpha = alpha;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            int scaledAlpha = Math.max(0, Math.min(255, Math.round(alpha * this.alpha)));
            delegate.color(red, green, blue, scaledAlpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            delegate.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            delegate.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }
    }

}
