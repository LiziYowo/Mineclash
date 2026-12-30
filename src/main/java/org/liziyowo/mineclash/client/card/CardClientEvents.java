package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.client.renderer.CardDeploymentPreviewRenderer;
import org.liziyowo.mineclash.client.renderer.DeploymentMist;
import org.liziyowo.mineclash.network.CastCardPayload;
import org.lwjgl.glfw.GLFW;

import java.util.Set;
import java.util.function.Supplier;

/** First press opens the hand. Tap to change rows, hold for the collection. The hotbar belongs to vanilla. */
@EventBusSubscriber(modid = MineClash.MODID, value = Dist.CLIENT)
public final class CardClientEvents {
    // New IDs avoid accidentally restoring the old conflicting default V / K bindings from options.txt.
    public static final KeyMapping CARD_MODE = new KeyMapping("key.mineclash.hand", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories.mineclash");
    public static final KeyMapping CARD_COLLECTION = new KeyMapping("key.mineclash.album", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.mineclash");
    private static final int HOLD_TICKS = 9;
    private static int hold = -1;
    private static boolean switchOnRelease;
    private static boolean resume, resumeItems;
    private static boolean useDown;
    private static boolean resumeSound;
    private static final Set<ResourceLocation> SHIFTED_LAYERS = Set.of(
            VanillaGuiLayers.HOTBAR, VanillaGuiLayers.SELECTED_ITEM_NAME, VanillaGuiLayers.JUMP_METER,
            VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.VEHICLE_HEALTH, VanillaGuiLayers.OVERLAY_MESSAGE,
            VanillaGuiLayers.CHAT, VanillaGuiLayers.SUBTITLE_OVERLAY, VanillaGuiLayers.SAVING_INDICATOR);
    private static ResourceLocation pendingShift;

    /** Only move companion HUDs attached to the bottom. A top-corner mana bar stays where the user put it. */
    private static final class SpellBars {
        private static final Supplier<?> MANA = anchor("MANA_BAR_ANCHOR");
        private static final Supplier<?> SPELL = anchor("SPELL_BAR_ANCHOR");
        private static Supplier<?> anchor(String field) {
            try {
                var config = Class.forName("io.redspace.ironsspellbooks.config.ClientConfigs");
                if (config.getField(field).get(null) instanceof Supplier<?> supplier) return supplier;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Optional integration. Older versions use the bottom anchors as their defaults.
            }
            return () -> "Hotbar";
        }
        static boolean atBottom(ResourceLocation name) {
            var supplier = switch (name.getPath()) {
                case "mana_overlay" -> MANA;
                case "spell_bar" -> SPELL;
                default -> null;
            };
            if (supplier == null) return false;
            Object v = supplier.get();
            String pos = v instanceof Enum<?> e ? e.name() : String.valueOf(v);
            return switch (pos) {
                case "Hotbar", "Hunger", "XP", "BottomLeft", "BottomRight" -> true;
                default -> false;
            };
        }
    }

    private CardClientEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(CARD_MODE);
        event.register(CARD_COLLECTION);
    }

    @SubscribeEvent
    public static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, MineClash.prefix("card_bar"), CardHud::render);
    }

    private static boolean playing(Minecraft mc) {
        return mc.player != null && mc.player.isAlive() && !mc.player.isSpectator() && mc.screen == null;
    }

    private static void deactivate() {
        hold = -1;
        useDown = false;
        ClientCardState.setActive(false);
        CardDeploymentPreviewRenderer.clear();
    }

    private static void openCollection(Minecraft mc) {
        boolean wasActive = ClientCardState.isActive();
        resumeItems = ClientCardState.itemsFocused();
        deactivate();
        mc.setScreen(new CardCollectionScreen());
        resume = wasActive && mc.screen instanceof CardCollectionScreen;
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (ClientCardState.isActive() && event.getNewScreen() instanceof PauseScreen pause && pause.showsPauseMenu()) {
            // Single-player pauseGame pauses audio after setScreen, even when opening is cancelled.
            var server = Minecraft.getInstance().getSingleplayerServer();
            resumeSound = server != null && !server.isPublished();
            deactivate();
            event.setCanceled(true);
            return;
        }
        if (event.getNewScreen() != null) {
            resume = false;
            deactivate();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (resumeSound) {
            if (mc.screen == null && !mc.isPaused()) mc.getSoundManager().resume();
            resumeSound = false;
        }
        if (!mc.isPaused()) ClientCardState.tickCooldowns();
        if (!playing(mc)) {
            if (ClientCardState.isActive()) deactivate();
            if (!(mc.screen instanceof CardCollectionScreen)) resume = false;
            return;
        }
        if (resume) {
            ClientCardState.setActive(true);
            ClientCardState.focusItems(resumeItems);
            resume = resumeItems = false;
        }
        if (hold >= 0 && ++hold >= HOLD_TICKS) openCollection(mc);
    }

    static float holdProgress() { return Math.max(0, hold) / (float) HOLD_TICKS; }

    private static void shortcut(Minecraft mc, boolean album, int action) {
        drain(album ? CARD_COLLECTION : CARD_MODE);
        if (album) {
            if (action == GLFW.GLFW_PRESS) openCollection(mc);
        } else if (action == GLFW.GLFW_PRESS && hold < 0) {
            hold = 0;
            switchOnRelease = ClientCardState.isActive();
            if (!switchOnRelease) ClientCardState.setActive(true);
        } else if (action == GLFW.GLFW_RELEASE && hold >= 0) {
            hold = -1;
            if (switchOnRelease) {
                ClientCardState.toggle();
                if (ClientCardState.itemsFocused()) CardDeploymentPreviewRenderer.clear();
            }
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        int key = event.getKey(), scan = event.getScanCode(), action = event.getAction();
        if (mc.screen instanceof CardCollectionScreen book && book.acceptsShortcut()) {
            // A held key generates GUI repeats. Only a fresh physical press may close the book.
            if (action == GLFW.GLFW_PRESS && (CARD_MODE.matches(key, scan)
                    || !CARD_COLLECTION.isUnbound() && CARD_COLLECTION.matches(key, scan))) book.onClose();
            return;
        }
        if (!playing(mc) || resume) return;
        if (CARD_MODE.matches(key, scan)) {
            shortcut(mc, false, action);
            return;
        }
        if (!CARD_COLLECTION.isUnbound() && CARD_COLLECTION.matches(key, scan)) {
            shortcut(mc, true, action);
            return;
        }
        if (action == GLFW.GLFW_RELEASE && mc.options.keyUse.matches(key, scan)) useDown=false;
        if (!ClientCardState.cardsFocused()) return;
        if (mc.options.keyUse.matches(key, scan)) {
            drain(mc.options.keyUse);
            mc.options.keyUse.setDown(false);
            if (action == GLFW.GLFW_RELEASE) useDown = false;
            else if (action == GLFW.GLFW_PRESS) cast(mc);
            return;
        }
        if (action == GLFW.GLFW_RELEASE) return;
        for (int i = 0; i < mc.options.keyHotbarSlots.length; i++) {
            KeyMapping slot = mc.options.keyHotbarSlots[i];
            if (slot.matches(key, scan)) {
                drain(slot);
                ClientCardState.selectSlot(i);
                break;
            }
        }
    }

    private static void cast(Minecraft mc) {
        if (useDown) return;
        useDown = true;
        ResourceLocation card = ClientCardState.selectedCard();
        if (card == null || !ClientCardState.request(card)) return;
        PacketDistributor.sendToServer(new CastCardPayload(card));
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!playing(mc)) return;
        int button = event.getButton(), action = event.getAction();
        if (action==GLFW.GLFW_RELEASE && mc.options.keyUse.matchesMouse(button)) useDown=false;
        if (CARD_MODE.matchesMouse(button) || CARD_COLLECTION.matchesMouse(button)) {
            event.setCanceled(true);
            shortcut(mc, !CARD_MODE.matchesMouse(button), action);
        } else if (ClientCardState.cardsFocused() && mc.options.keyUse.matchesMouse(button)) {
            if (action == GLFW.GLFW_RELEASE) {
                useDown = false;
                return; // Always release a key that was already pressed before opening the hand.
            }
            event.setCanceled(true);
            cast(mc);
        } else if (ClientCardState.cardsFocused() && action == GLFW.GLFW_PRESS) {
            for (int i = 0; i < mc.options.keyHotbarSlots.length; i++) {
                if (mc.options.keyHotbarSlots[i].matchesMouse(button)) {
                    event.setCanceled(true);
                    ClientCardState.selectSlot(i);
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!ClientCardState.cardsFocused() || !playing(Minecraft.getInstance())) return;
        double delta = event.getScrollDeltaY();
        if (delta != 0.0) {
            event.setCanceled(true);
            ClientCardState.cycle(delta > 0.0 ? -1 : 1);
        }
    }

    @SubscribeEvent
    public static void beforeHud(RenderGuiEvent.Pre event) {
        CardHud.prepare(event.getGuiGraphics(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        // If a different listener cancelled a shifted layer there is no Post for it.
        if (pendingShift != null) {
            event.getGuiGraphics().pose().popPose();
            pendingShift = null;
        }
        if (!CardHud.isVisible()) return;
        ResourceLocation name = event.getName();
        if ((CardHud.showVitals() && (VanillaGuiLayers.PLAYER_HEALTH.equals(name) || VanillaGuiLayers.FOOD_LEVEL.equals(name)))
                || (CardHud.compactMeters() && (VanillaGuiLayers.ARMOR_LEVEL.equals(name) || VanillaGuiLayers.AIR_LEVEL.equals(name)))) {
            event.setCanceled(true);
            return;
        }
        if (SHIFTED_LAYERS.contains(name)
                || name.getNamespace().equals("irons_spellbooks") && SpellBars.atBottom(name)) {
            event.getGuiGraphics().pose().pushPose();
            float lift=CardHud.currentHudShift();
            if (name.getPath().equals("mana_overlay")) lift+=Math.min(4f,lift*.09f);
            event.getGuiGraphics().pose().translate(0,-lift,0);
            pendingShift = name;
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
        deactivate();
        resume = resumeItems = resumeSound = false;
        ClientCardState.reset();
        CardHud.resetAnimation();
        CardPaint.clear();
        DeploymentMist.release();
    }

    private static void drain(KeyMapping mapping) {
        while (mapping.consumeClick()) { /* prevent a second vanilla action */ }
    }
}
