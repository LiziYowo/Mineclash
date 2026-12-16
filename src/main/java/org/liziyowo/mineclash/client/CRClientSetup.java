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
import org.liziyowo.mineclash.client.healthbar.HealthBarStyleReloadListener;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.slf4j.Logger;

import java.io.IOException;

/**
 * 客户端 MOD 总线初始化：注册体积雾特效着色器 {@code mineclash:volumetric_vfx}。
 */
@EventBusSubscriber(modid = MineClash.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CRClientSetup {

    private static final Logger LOGGER = LogUtils.getLogger();

    private CRClientSetup() {
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) {
        try {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(MineClash.MODID, "volumetric_vfx");
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), location, DefaultVertexFormat.POSITION),
                    VolumetricVfxRenderer::setShader);
        } catch (IOException exception) {
            LOGGER.error("Failed to register volumetric_vfx shader", exception);
        }
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new HealthBarStyleReloadListener());
    }
}
