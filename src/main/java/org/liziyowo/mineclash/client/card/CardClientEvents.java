package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.network.CastCardPayload;

import java.util.Set;

/**
 * 客户端卡牌模式：热键注册、输入接管与 HUD 避让。
 * 卡牌栏显示时取代原版物品栏，经验条、生命值、饥饿值、聊天等其它 HUD 图层整体上移。
 *
 * <p>原版的数字键与滚轮会在对应的 KeyMapping 上累加点击计数；在 {@link InputEvent.Key}
 * 中消费掉这些点击，就能阻止 {@code Minecraft.handleKeybinds} 再切一次物品快捷栏。
 * 右键在进入原版物品/方块交互前取消，改为发送释放卡牌的请求。</p>
 */
@EventBusSubscriber(modid = MineClash.MODID, value = Dist.CLIENT)
public final class CardClientEvents {
    public static final KeyMapping CARD_MODE = new KeyMapping(
            "key.mineclash.card_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.mineclash");
    public static final KeyMapping CARD_COLLECTION = new KeyMapping(
            "key.mineclash.card_collection", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
            "key.categories.mineclash");

    private static final Set<ResourceLocation> HIDDEN_WHILE_CARD_UI = Set.of(
            VanillaGuiLayers.HOTBAR,
            VanillaGuiLayers.SELECTED_ITEM_NAME
    );

    private static final Set<ResourceLocation> SHIFTED_LAYERS = Set.of(
            VanillaGuiLayers.JUMP_METER,
            VanillaGuiLayers.EXPERIENCE_BAR,
            VanillaGuiLayers.PLAYER_HEALTH,
            VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.FOOD_LEVEL,
            VanillaGuiLayers.VEHICLE_HEALTH,
            VanillaGuiLayers.AIR_LEVEL,
            VanillaGuiLayers.EXPERIENCE_LEVEL,
            VanillaGuiLayers.OVERLAY_MESSAGE,
            VanillaGuiLayers.CHAT,
            VanillaGuiLayers.SUBTITLE_OVERLAY,
            VanillaGuiLayers.SAVING_INDICATOR
    );

    private static ResourceLocation pendingShift;

    private CardClientEvents() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(CARD_MODE);
        event.register(CARD_COLLECTION);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, MineClash.prefix("card_bar"), CardHud::render);
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (ClientCardState.isActive()) ClientCardState.setActive(false);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isPaused()) {
            ClientCardState.tickCooldowns();
        }
        if (ClientCardState.isActive()
                && (minecraft.screen != null || minecraft.player == null || minecraft.player.isSpectator())) {
            ClientCardState.setActive(false);
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) return;

        if (CARD_COLLECTION.matches(event.getKey(), event.getScanCode())) {
            if (event.getAction() == GLFW.GLFW_PRESS) {
                minecraft.setScreen(new CardCollectionScreen());
            }
            drain(CARD_COLLECTION);
            return;
        }
        if (CARD_MODE.matches(event.getKey(), event.getScanCode())) {
            if (event.getAction() == GLFW.GLFW_PRESS) {
                ClientCardState.toggle();
            }
            drain(CARD_MODE);
            return;
        }
        if (!ClientCardState.isActive() || event.getAction() == GLFW.GLFW_RELEASE) return;

        for (int slot = 0; slot < 9; slot++) {
            KeyMapping hotbarSlot = minecraft.options.keyHotbarSlots[slot];
            if (hotbarSlot.matches(event.getKey(), event.getScanCode())) {
                ClientCardState.selectSlot(slot);
                drain(hotbarSlot);
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (!ClientCardState.isActive() || event.getButton() != GLFW.GLFW_MOUSE_BUTTON_RIGHT
                || event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) return;

        event.setCanceled(true);
        ResourceLocation cardId = ClientCardState.selectedCard();
        if (cardId == null) return;

        PacketDistributor.sendToServer(new CastCardPayload(cardId));
        minecraft.player.swing(InteractionHand.MAIN_HAND);
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!ClientCardState.isActive()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) return;

        event.setCanceled(true);
        double delta = event.getScrollDeltaY();
        if (delta != 0.0D) {
            ClientCardState.cycle(delta > 0.0D ? -1 : 1);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        // 上一个被平移的图层如果被其它模组取消渲染，Post 不会触发，先把姿势栈恢复。
        if (pendingShift != null) {
            event.getGuiGraphics().pose().popPose();
            pendingShift = null;
        }

        boolean cardUi = ClientCardState.isActive() || CardHud.isVisible();
        if (cardUi && HIDDEN_WHILE_CARD_UI.contains(event.getName())) {
            event.setCanceled(true);
            return;
        }

        float shift = CardHud.currentHudShift();
        if (shift > 0.01F && SHIFTED_LAYERS.contains(event.getName())) {
            event.getGuiGraphics().pose().pushPose();
            event.getGuiGraphics().pose().translate(0.0F, -shift, 0.0F);
            pendingShift = event.getName();
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPost(RenderGuiLayerEvent.Post event) {
        if (pendingShift != null && pendingShift.equals(event.getName())) {
            event.getGuiGraphics().pose().popPose();
            pendingShift = null;
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        if (pendingShift != null) {
            event.getGuiGraphics().pose().popPose();
            pendingShift = null;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCardState.reset();
        CardHud.resetAnimation();
    }

    private static void drain(KeyMapping mapping) {
        while (mapping.consumeClick()) {
            // 清掉这次按键产生的点击计数，防止原版快捷栏再切一次。
        }
    }
}
