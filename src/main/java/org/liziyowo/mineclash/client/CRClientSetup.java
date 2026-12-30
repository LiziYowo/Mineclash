package org.liziyowo.mineclash.client;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.client.renderer.DeploymentMist;
import org.liziyowo.mineclash.client.renderer.CardDeploymentPreviewRenderer;
import org.liziyowo.mineclash.client.card.CardFrameGeometry;
import org.liziyowo.mineclash.client.healthbar.BadgeBoostRenderer;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyleReloadListener;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.slf4j.Logger;

import java.io.IOException;

/**
 * 客户端 MOD 总线初始化：注册体积雾特效与等级牌金边剪影着色器。
 */
@EventBusSubscriber(modid = MineClash.MODID, value = Dist.CLIENT)
public final class CRClientSetup {

    private static final Logger LOGGER = LogUtils.getLogger();

    private CRClientSetup() {
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), MineClash.prefix("placement_mesh"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), DeploymentMist::meshShader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), MineClash.prefix("placement_mist"),
                    DefaultVertexFormat.POSITION), DeploymentMist::mistShader);
        } catch (IOException e) {
            LOGGER.error("Cannot load deployment shaders",e);
        }
        try {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(MineClash.MODID, "volumetric_vfx");
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), location, DefaultVertexFormat.POSITION),
                    VolumetricVfxRenderer::setShader);
        } catch (IOException exception) {
            LOGGER.error("Failed to register volumetric_vfx shader", exception);
        }
        try {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(MineClash.MODID, "badge_silhouette");
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), location, DefaultVertexFormat.POSITION_TEX_COLOR),
                    BadgeBoostRenderer::setShader);
        } catch (IOException exception) {
            LOGGER.error("Failed to register badge_silhouette shader", exception);
        }
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new HealthBarStyleReloadListener());
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) TeamMasks::reload);
        event.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                        resourceManager -> {
                            CardFrameGeometry.clearCache();
                            CardDeploymentPreviewRenderer.clear();
                            DeploymentMist.release();
                        });
    }
}
