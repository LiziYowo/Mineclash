package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.card.CardCollection;
import org.liziyowo.mineclash.card.CardDefinition;
import org.liziyowo.mineclash.card.CardDefinitions;
import org.liziyowo.mineclash.card.CardDeckRules;
import org.liziyowo.mineclash.card.CardEvolution;
import org.liziyowo.mineclash.card.CardRarityDefinition;
import org.liziyowo.mineclash.card.CardSlotType;

import java.util.List;
import java.util.Locale;

/**
 * 卡牌模式下的底部卡牌栏。卡牌模式激活时取代原版快捷栏，其它 HUD 图层由
 * {@link CardClientEvents} 整体上移避让。
 *
 * <p>圣水不足和冷却都通过卡面肖像自顶部向下的压暗遮罩表现，遮罩比例取两者中
 * 较大的一个，因此两种状态会自然叠加显示。觉醒栏/万能栏中的觉醒卡显示循环标记，
 * 填满后下一次出牌使用觉醒形态。圣水花费与是否能支付同时显示在底部徽章上。
 * 卡牌栏整体淡入淡出并向上滑入，被选中的卡牌会稍微上浮。</p>
 */
public final class CardHud {
    private static final int CARD_WIDTH = 26;
    private static final int CARD_HEIGHT = 36;
    private static final int SLOT_STEP = 30;
    private static final int MAX_SLOT_COUNT = CardDeckRules.MAX_CARD_SLOTS;
    private static final int ELIXIR_BADGE_WIDTH = 16;
    private static final int BAR_HEIGHT = 12;
    private static final int BAR_GAP = 6;
    private static final int TEXTURE_SIZE = 16;
    private static final int PANEL_PADDING = 4;
    private static final int BOTTOM_MARGIN = 2;
    private static final int HOTBAR_HEIGHT = 22;
    private static final int HUD_CLEARANCE = 4;

    /** 原版物品栏以上各 HUD 图层需要整体上移的距离。 */
    private static final float HUD_SHIFT_FULL = CARD_HEIGHT + BAR_GAP + BAR_HEIGHT
            + PANEL_PADDING * 2 + BOTTOM_MARGIN - HOTBAR_HEIGHT + HUD_CLEARANCE;

    private static final float APPEAR_SECONDS = 0.18F;
    private static final float SLIDE_DISTANCE = 16.0F;
    private static final float SELECTED_LIFT = 4.0F;
    private static final float SELECTED_LIFT_SPEED = 18.0F;

    private static final int COLOR_PANEL = 0x90081024;
    private static final int COLOR_SLOT = 0x50000000;
    private static final int COLOR_SELECTED_BG = 0x40FFFFFF;
    private static final int COLOR_SELECTED_OUTLINE = 0xFFFFE066;
    private static final int COLOR_ELIXIR = 0xFFE0359A;
    private static final int COLOR_ELIXIR_LIGHT = 0xFFFF8BD9;
    private static final int COLOR_ELIXIR_TRACK = 0xFF3A1B2E;
    private static final int COLOR_ELIXIR_BORDER = 0xFF150A1E;
    private static final int COLOR_BADGE_BORDER = 0xFF5A123E;
    private static final int COLOR_BADGE_DISABLED = 0xFF55505C;
    private static final int COLOR_BADGE_DISABLED_BORDER = 0xFF2A262E;

    private static final float[] LIFTS = new float[MAX_SLOT_COUNT];
    private static float visibility;
    private static float hudShift;

    private CardHud() {
    }

    public static void resetAnimation() {
        visibility = 0.0F;
        hudShift = 0.0F;
        for (int i = 0; i < MAX_SLOT_COUNT; i++) {
            LIFTS[i] = 0.0F;
        }
    }

    public static boolean isVisible() {
        return visibility > 0.001F;
    }

    /** 当前帧其它 HUD 图层应上移的像素数。 */
    public static float currentHudShift() {
        return hudShift;
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        boolean active = ClientCardState.isActive();
        if (!active && visibility <= 0.001F) {
            hudShift = 0.0F;
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            hudShift = 0.0F;
            return;
        }

        float deltaSeconds = Math.min(0.1F, Math.max(0.0F, deltaTracker.getRealtimeDeltaTicks() / 20.0F));
        int slotCount = Math.min(CardDeckRules.cardSlots(minecraft.player), MAX_SLOT_COUNT);
        updateAnimation(active, deltaSeconds, slotCount);
        if (!active && visibility <= 0.001F) {
            hudShift = 0.0F;
            return;
        }

        float eased = visibility * visibility * (3.0F - 2.0F * visibility);
        hudShift = HUD_SHIFT_FULL * eased;
        if (eased <= 0.001F) return;
        int slide = Math.round((1.0F - eased) * SLIDE_DISTANCE);

        // 先把前面 HUD 图层已经积累的顶点画掉，再设置整体透明度，避免把物品栏/血条一起淡出。
        graphics.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, eased);
        try {
            drawBar(graphics, minecraft, slide, slotCount);
            graphics.flush();
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void updateAnimation(boolean active, float deltaSeconds, int slotCount) {
        float target = active ? 1.0F : 0.0F;
        float step = APPEAR_SECONDS <= 0.0F ? 1.0F : deltaSeconds / APPEAR_SECONDS;
        if (Math.abs(target - visibility) <= step) {
            visibility = target;
        } else {
            visibility += Math.copySign(step, target - visibility);
        }

        float liftFactor = Math.min(1.0F, deltaSeconds * SELECTED_LIFT_SPEED);
        for (int slot = 0; slot < MAX_SLOT_COUNT; slot++) {
            float targetLift = slot < slotCount && slot == ClientCardState.selectedSlot()
                    ? SELECTED_LIFT : 0.0F;
            float diff = targetLift - LIFTS[slot];
            if (Math.abs(diff) < 0.01F) {
                LIFTS[slot] = targetLift;
            } else {
                LIFTS[slot] += diff * liftFactor;
            }
        }
    }

    private static void drawBar(GuiGraphics graphics, Minecraft minecraft, int slide, int slotCount) {
        List<ResourceLocation> deck = ClientCardState.deck();
        int rowWidth = slotCount * SLOT_STEP;
        int totalWidth = rowWidth + ELIXIR_BADGE_WIDTH;
        int baseLeft = (graphics.guiWidth() - totalWidth) / 2;
        int rowLeft = baseLeft + ELIXIR_BADGE_WIDTH;

        int panelBottom = graphics.guiHeight() - BOTTOM_MARGIN + slide;
        int barBottom = panelBottom - PANEL_PADDING;
        int barTop = barBottom - BAR_HEIGHT;
        int cardTop = barTop - BAR_GAP - CARD_HEIGHT;

        graphics.fill(baseLeft - PANEL_PADDING, cardTop - PANEL_PADDING,
                rowLeft + rowWidth + PANEL_PADDING, panelBottom, COLOR_PANEL);

        for (int slot = 0; slot < slotCount; slot++) {
            int cardX = rowLeft + slot * SLOT_STEP + 2;
            boolean selected = slot == ClientCardState.selectedSlot();
            int cardY = cardTop - Math.round(LIFTS[slot]);
            ResourceLocation cardId = slot < deck.size() ? deck.get(slot) : null;
            CardSlotType slotType = minecraft.player == null
                    ? CardSlotType.NORMAL
                    : CardDeckRules.slotType(minecraft.player, slot);
            CardDefinition definition = cardId == null ? null : CardDefinitions.cardOrNull(cardId);
            boolean evolutionEligible = definition != null && definition.evolution().isPresent()
                    && slotType.evolutionCapable();
            boolean texturedFrame = cardId != null && hasFrameTexture(cardId, evolutionEligible);
            // 有真实边框贴图时让边框自己的透明轮廓决定卡牌外形，不再垫矩形底和矩形选中框。
            if (!texturedFrame) {
                graphics.fill(cardX - 1, cardTop - 1, cardX + CARD_WIDTH + 1, cardTop + CARD_HEIGHT + 1,
                        selected ? COLOR_SELECTED_BG : COLOR_SLOT);
                if (selected) {
                    drawOutline(graphics, cardX - 2, cardY - 2,
                            cardX + CARD_WIDTH + 2, cardY + CARD_HEIGHT + 2, COLOR_SELECTED_OUTLINE);
                }
            }
            if (cardId != null) {
                renderCard(graphics, minecraft.font, cardId, cardX, cardY, slotType);
            }
        }

        renderElixirBar(graphics, minecraft.font, baseLeft, rowLeft, barTop, rowWidth, BAR_HEIGHT);
    }

    private static void renderCard(GuiGraphics graphics, Font font, ResourceLocation cardId, int x, int y,
                                   CardSlotType slotType) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) return;
        CardRarityDefinition rarity = CardDefinitions.rarity(definition);
        boolean evolutionEligible = slotType.evolutionCapable() && definition.evolution().isPresent();

        ResourceLocation frame = frameFor(rarity, evolutionEligible);
        boolean texturedFrame = textureExists(frame);
        CardFrameGeometry.Portrait portrait = texturedFrame
                ? CardFrameGeometry.portrait(frame).orElse(null)
                : null;
        int faceX = x;
        int faceY = y;
        int faceWidth = CARD_WIDTH;
        int faceHeight = CARD_HEIGHT;
        if (portrait != null) {
            faceX = x + Math.round(portrait.x() * CARD_WIDTH);
            faceY = y + Math.round(portrait.y() * CARD_HEIGHT);
            faceWidth = Math.max(1, Math.round(portrait.width() * CARD_WIDTH));
            faceHeight = Math.max(1, Math.round(portrait.height() * CARD_HEIGHT));
        }

        ResourceLocation face = definition.face().orElse(null);
        if (evolutionEligible) {
            ResourceLocation evolvedFace = definition.evolution().flatMap(CardEvolution::face).orElse(null);
            if (evolvedFace != null && textureExists(evolvedFace)) face = evolvedFace;
        }
        if (face != null && textureExists(face)) {
            blitCard(graphics, face, faceX, faceY, faceWidth, faceHeight);
        } else {
            graphics.fill(faceX, faceY, faceX + faceWidth, faceY + faceHeight, fallbackFaceColor(cardId));
            String initial = cardId.getPath().isEmpty()
                    ? "?"
                    : cardId.getPath().substring(0, 1).toUpperCase(Locale.ROOT);
            graphics.drawString(font, initial,
                    faceX + (faceWidth - font.width(initial)) / 2,
                    faceY + (faceHeight - 8) / 2,
                    0xFFFFFFFF, true);
        }

        double elixir = ClientCardState.elixir();
        int cost = definition.elixirCost();
        boolean affordable = cost <= elixir + 1.0E-6D;
        float shortage = affordable || cost <= 0
                ? 0.0F
                : (float) Math.min(1.0D, (cost - elixir) / cost);
        int cooldownRemaining = ClientCardState.cooldownRemaining(cardId);
        float cooling = cooldownRemaining > 0 && definition.cooldownTicks() > 0
                ? Math.min(1.0F, cooldownRemaining / (float) definition.cooldownTicks())
                : 0.0F;
        float shade = Math.max(shortage, cooling);
        if (shade > 0.0F) {
            int overlayHeight = Math.max(1, Math.round(faceHeight * shade));
            graphics.fill(faceX, faceY, faceX + faceWidth, faceY + overlayHeight, 0xA0000000);
        }

        // 遮罩只作用在肖像窗口内，再盖上边框，避免不规则边框透明处露出矩形遮罩。
        if (texturedFrame) {
            blitCard(graphics, frame, x, y, CARD_WIDTH, CARD_HEIGHT);
        } else {
            drawOutline(graphics, x, y, x + CARD_WIDTH, y + CARD_HEIGHT, fallbackFrameColor(definition.rarity()));
        }

        if (evolutionEligible) {
            CardEvolution evolution = definition.evolution().orElseThrow();
            drawCycleMarks(graphics, faceX, faceY, faceWidth, evolution.cycles(),
                    ClientCardState.evolutionCycles(cardId));
        }

        drawCostBadge(graphics, font, x + CARD_WIDTH / 2, y + CARD_HEIGHT,
                definition.elixirCost(), affordable);
    }

    private static boolean hasFrameTexture(ResourceLocation cardId, boolean evolutionEligible) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) return false;
        return textureExists(frameFor(CardDefinitions.rarity(definition), evolutionEligible));
    }

    private static ResourceLocation frameFor(CardRarityDefinition rarity, boolean evolutionEligible) {
        if (evolutionEligible) {
            ResourceLocation evolved = rarity.evolvedFrame().orElse(null);
            if (evolved != null && textureExists(evolved)) return evolved;
        }
        return rarity.frame(false, false);
    }

    private static void drawCycleMarks(GuiGraphics graphics, int faceX, int faceY, int faceWidth,
                                       int cycles, int progress) {
        int size = cycles <= 4 ? 3 : 2;
        int gap = cycles <= 4 ? 2 : 1;
        int totalWidth = cycles * size + Math.max(0, cycles - 1) * gap;
        int startX = faceX + faceWidth - 2 - totalWidth;
        int y = faceY + 1;
        int filled = Math.max(0, Math.min(cycles, progress));
        for (int i = 0; i < cycles; i++) {
            int x = startX + i * (size + gap);
            graphics.fill(x - (size == 3 ? 1 : 0), y - (size == 3 ? 1 : 0),
                    x + size, y + size, 0xFF24112D);
            graphics.fill(x, y, x + size, y + size,
                    i < filled ? 0xFFC15CFF : 0xFF4B2A58);
        }
    }

    private static void renderElixirBar(GuiGraphics graphics, Font font, int badgeLeft, int barLeft, int barTop,
                                        int barWidth, int barHeight) {
        double elixir = ClientCardState.elixir();
        if (!Double.isFinite(elixir)) elixir = 0.0D;
        elixir = Math.max(0.0D, Math.min(CardCollection.ELIXIR_MAX, elixir));

        graphics.fill(barLeft - 1, barTop - 1, barLeft + barWidth + 1, barTop + barHeight + 1,
                COLOR_ELIXIR_BORDER);
        graphics.fill(barLeft, barTop, barLeft + barWidth, barTop + barHeight, COLOR_ELIXIR_TRACK);
        int filled = (int) Math.round(barWidth * elixir / CardCollection.ELIXIR_MAX);
        if (filled > 0) {
            graphics.fill(barLeft, barTop, barLeft + filled, barTop + barHeight, COLOR_ELIXIR);
            graphics.fill(barLeft, barTop, barLeft + filled, barTop + 2, COLOR_ELIXIR_LIGHT);
        }
        for (int i = 1; i < CardCollection.ELIXIR_MAX; i++) {
            int x = barLeft + Math.round(barWidth * (float) i / CardCollection.ELIXIR_MAX);
            graphics.fill(x - 1, barTop, x + 1, barTop + barHeight, COLOR_ELIXIR_BORDER);
        }

        String label = Integer.toString((int) Math.floor(elixir + 1.0E-6D));
        int textWidth = font.width(label);
        int badgeHeight = barHeight + 4;
        int badgeTop = barTop - 2;
        drawRounded(graphics, badgeLeft - 1, badgeTop - 1,
                ELIXIR_BADGE_WIDTH + 2, badgeHeight + 2, COLOR_BADGE_BORDER);
        drawRounded(graphics, badgeLeft, badgeTop, ELIXIR_BADGE_WIDTH, badgeHeight, COLOR_ELIXIR);
        graphics.drawString(font, label, badgeLeft + (ELIXIR_BADGE_WIDTH - textWidth) / 2,
                badgeTop + (badgeHeight - 8) / 2, 0xFFFFFFFF, true);
    }

    private static void drawCostBadge(GuiGraphics graphics, Font font, int centerX, int cardBottom, int cost,
                                      boolean affordable) {
        if (cost <= 0) return;
        String label = Integer.toString(cost);
        int textWidth = font.width(label);
        int width = Math.max(12, textWidth + 6);
        int height = 12;
        int left = centerX - width / 2;
        int top = cardBottom - 10;
        int fillColor = affordable ? COLOR_ELIXIR : COLOR_BADGE_DISABLED;
        int borderColor = affordable ? COLOR_BADGE_BORDER : COLOR_BADGE_DISABLED_BORDER;
        int textColor = affordable ? 0xFFFFFFFF : 0xFFB8B8B8;
        drawRounded(graphics, left - 1, top - 1, width + 2, height + 2, borderColor);
        drawRounded(graphics, left, top, width, height, fillColor);
        graphics.drawString(font, label, left + (width - textWidth) / 2, top + 2, textColor, true);
    }

    private static void drawRounded(GuiGraphics graphics, int left, int top, int width, int height, int color) {
        graphics.fill(left + 1, top, left + width - 1, top + height, color);
        graphics.fill(left, top + 1, left + width, top + height - 1, color);
    }

    private static void blitCard(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {
        // 整张贴图映射到目标矩形，不依赖贴图实际像素尺寸。
        graphics.blit(texture, x, y, width, height, 0.0F, 0.0F,
                TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    private static boolean textureExists(ResourceLocation texture) {
        return Minecraft.getInstance().getResourceManager().getResource(texture).isPresent();
    }

    private static void drawOutline(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
        graphics.fill(left, top, right, top + 1, color);
        graphics.fill(left, bottom - 1, right, bottom, color);
        graphics.fill(left, top, left + 1, bottom, color);
        graphics.fill(right - 1, top, right, bottom, color);
    }

    private static int fallbackFaceColor(ResourceLocation cardId) {
        int hash = cardId.hashCode();
        int r = 70 + ((hash >> 16) & 0x7F);
        int g = 70 + ((hash >> 8) & 0x7F);
        int b = 70 + (hash & 0x7F);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int fallbackFrameColor(ResourceLocation rarityId) {
        return switch (rarityId.getPath()) {
            case "common" -> 0xFFB0B0B0;
            case "rare" -> 0xFF4A90E2;
            case "epic" -> 0xFF9B59B6;
            case "legendary" -> 0xFFF1C40F;
            case "hero" -> 0xFFE74C3C;
            default -> 0xFFFFFFFF;
        };
    }
}
