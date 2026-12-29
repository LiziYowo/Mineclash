package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.card.CardCollection;
import org.liziyowo.mineclash.card.CardDefinition;
import org.liziyowo.mineclash.card.CardDefinitions;
import org.liziyowo.mineclash.card.CardDeckEditing;
import org.liziyowo.mineclash.card.CardDeckRules;
import org.liziyowo.mineclash.card.CardEvolution;
import org.liziyowo.mineclash.card.CardRarityDefinition;
import org.liziyowo.mineclash.card.CardSlotType;
import org.liziyowo.mineclash.network.SetCardDeckPayload;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 卡牌收藏与出战卡组编辑界面（客户端）。
 *
 * <p>上方是全部已定义卡牌的收藏网格，支持按等级、费用、稀有度或模组排序以及名称/ID 搜索；
 * 下方是当前出战牌组。点击收藏卡牌可以加入或移出牌组；点击卡槽后会选中该槽位，再点击
 * 收藏卡牌即可替换；右键卡槽或收藏中已在牌组内的卡牌可以移除。卡牌也可以直接拖拽：
 * 收藏卡牌拖到卡槽即可放入，卡槽之间拖拽可以换位，卡槽卡牌拖回收藏区即可移除。</p>
 *
 * <p>牌组卡牌在换位时会平滑滑动，新增卡牌从拖拽/点击位置飞入，移除卡牌会淡出；
 * 鼠标悬停有轻微上浮，拖拽中的卡牌跟随鼠标并带有轻微倾斜。每次修改都会提交完整牌组
 * 给服务端，由服务端校验后回传权威牌组。</p>
 */
public class CardCollectionScreen extends Screen {
    private static final int CARD_WIDTH = 36;
    private static final int CARD_HEIGHT = 48;
    private static final int GRID_GAP = 8;
    private static final int GRID_ROW_GAP = 10;
    private static final int MARGIN = 12;
    private static final int BUTTON_HEIGHT = 20;
    private static final int CONTROL_HEIGHT = 18;
    private static final int CONTROLS_Y = 20;
    private static final int COLLECTION_TOP = 44;

    private static final float DRAG_THRESHOLD = 5.0F;
    private static final float DRAG_FOLLOW_SPEED = 24.0F;
    private static final float DECK_SLIDE_SPEED = 16.0F;
    private static final float HOVER_SPEED = 18.0F;
    private static final float REMOVE_FADE_SPEED = 7.0F;
    private static final float CARD_HOVER_SCALE = 0.04F;
    private static final float DECK_HOVER_LIFT = 2.5F;

    private static final int COLOR_PANEL = 0x90081024;
    private static final int COLOR_SLOT = 0x80000000;
    private static final int COLOR_SLOT_HOVER = 0x60FFFFFF;
    private static final int COLOR_SELECTED = 0xFFFFE066;
    private static final int COLOR_DROP_TARGET = 0xFF8CFFB0;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_TEXT_DIM = 0xFFB8B8C8;
    private static final int COLOR_NOTICE = 0xFFFFCC66;
    private static final int COLOR_EVOLUTION = 0xFFC15CFF;

    private enum SortCriterion {
        LEVEL, COST, RARITY, MOD
    }

    private List<ResourceLocation> allCards = List.of();
    private List<ResourceLocation> cards = List.of();
    private Map<ResourceLocation, CardDefinition> definitionsSnapshot;
    private SortCriterion sortCriterion = SortCriterion.LEVEL;
    private boolean sortAscending = true;
    private String searchText = "";
    private EditBox searchBox;
    private final Map<SortCriterion, Button> sortButtons = new EnumMap<>(SortCriterion.class);
    private Button directionButton;

    private List<ResourceLocation> draft = new ArrayList<>();
    private int lastDeckRevision;
    private int selectedSlot = -1;
    private int scroll;
    private int scrollMax;
    private @Nullable Component notice;
    private @Nullable ResourceLocation hoveredCard;
    private int hoveredDeckSlot = -1;

    private final List<CardHit> cardHits = new ArrayList<>();
    private final List<SlotHit> slotHits = new ArrayList<>();
    private final Map<ResourceLocation, CardVisual> deckVisuals = new HashMap<>();
    private final Map<ResourceLocation, Float> collectionHover = new HashMap<>();
    private final List<RemovedVisual> removedVisuals = new ArrayList<>();
    private final float[] deckHover = new float[CardDeckRules.MAX_CARD_SLOTS];

    private @Nullable ResourceLocation pressedCard;
    private boolean pressedFromCollection;
    private int pressedSlot = -1;
    private double pressX;
    private double pressY;
    private @Nullable DragState drag;
    private long lastFrameNanos;

    private int deckSlotCount = CardDeckRules.DEFAULT_CARD_SLOTS;
    private int deckCardWidth = 32;
    private int deckCardHeight = 43;
    private int deckStep = 36;
    private int deckLeft;
    private int deckTop;
    private int deckLabelY;
    private int collectionLeft;
    private int collectionRight;
    private int collectionTop;
    private int collectionBottom;

    private Button clearButton;
    private Button resetButton;

    public CardCollectionScreen() {
        super(Component.translatable("screen.mineclash.cards.title"));
        this.draft = new ArrayList<>(ClientCardState.deck());
        this.lastDeckRevision = ClientCardState.deckRevision();
    }

    @Override
    protected void init() {
        refreshCards();
        buildControls();
        int buttonY = this.height - MARGIN - BUTTON_HEIGHT;
        this.clearButton = addRenderableWidget(Button.builder(
                        Component.translatable("screen.mineclash.cards.clear"), button -> clearDeck())
                .bounds(MARGIN, buttonY, 44, BUTTON_HEIGHT)
                .build());
        this.resetButton = addRenderableWidget(Button.builder(
                        Component.translatable("screen.mineclash.cards.reset"), button -> resetDeck())
                .bounds(MARGIN + 48, buttonY, 64, BUTTON_HEIGHT)
                .build());
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.mineclash.cards.close"), button -> onClose())
                .bounds(this.width - MARGIN - 48, buttonY, 48, BUTTON_HEIGHT)
                .build());
    }

    private void buildControls() {
        this.searchBox = new EditBox(this.font, MARGIN, CONTROLS_Y, 100, CONTROL_HEIGHT,
                Component.translatable("screen.mineclash.cards.search"));
        this.searchBox.setHint(Component.translatable("screen.mineclash.cards.search.hint"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setValue(this.searchText);
        this.searchBox.setResponder(value -> {
            if (this.searchText.equals(value)) return;
            this.searchText = value;
            refreshDisplayedCards();
        });
        addRenderableWidget(this.searchBox);

        this.sortButtons.clear();
        for (SortCriterion criterion : SortCriterion.values()) {
            Button button = Button.builder(sortLabel(criterion), pressed -> setSortCriterion(criterion))
                    .bounds(0, CONTROLS_Y, 30, CONTROL_HEIGHT)
                    .build();
            addRenderableWidget(button);
            this.sortButtons.put(criterion, button);
        }
        this.directionButton = Button.builder(directionLabel(), pressed -> toggleSortDirection())
                .bounds(0, CONTROLS_Y, 40, CONTROL_HEIGHT)
                .build();
        addRenderableWidget(this.directionButton);
        layoutControls();
        updateSortButtons();
    }

    private void layoutControls() {
        int gap = 2;
        int[] widths = new int[SortCriterion.values().length];
        SortCriterion[] criteria = SortCriterion.values();
        int buttonTotal = 0;
        for (int i = 0; i < criteria.length; i++) {
            widths[i] = Math.max(28, this.font.width(sortLabel(criteria[i])) + 8);
            buttonTotal += widths[i];
        }
        int directionWidth = Math.max(30, Math.max(
                this.font.width(Component.translatable("screen.mineclash.cards.sort.ascending")),
                this.font.width(Component.translatable("screen.mineclash.cards.sort.descending"))) + 8);
        buttonTotal += directionWidth + gap * criteria.length;

        int available = this.width - MARGIN * 2;
        int minSearch = 60;
        while (buttonTotal + gap + minSearch > available) {
            boolean reduced = false;
            for (int i = 0; i < widths.length; i++) {
                if (widths[i] > 22) {
                    widths[i]--;
                    buttonTotal--;
                    reduced = true;
                }
            }
            if (!reduced) break;
        }
        int searchWidth = Math.max(60, Math.min(140, available - buttonTotal - gap));
        int x = MARGIN;
        this.searchBox.setX(x);
        this.searchBox.setY(CONTROLS_Y);
        this.searchBox.setWidth(searchWidth);
        this.searchBox.setHeight(CONTROL_HEIGHT);
        x += searchWidth + gap;
        for (int i = 0; i < criteria.length; i++) {
            Button button = this.sortButtons.get(criteria[i]);
            button.setX(x);
            button.setY(CONTROLS_Y);
            button.setWidth(widths[i]);
            button.setHeight(CONTROL_HEIGHT);
            x += widths[i] + gap;
        }
        this.directionButton.setX(x);
        this.directionButton.setY(CONTROLS_Y);
        this.directionButton.setWidth(directionWidth);
        this.directionButton.setHeight(CONTROL_HEIGHT);
    }

    private void refreshCards() {
        Map<ResourceLocation, CardDefinition> active = CardDefinitions.activeCards();
        if (this.definitionsSnapshot == active) return;
        this.definitionsSnapshot = active;
        this.allCards = active.keySet().stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
        refreshDisplayedCards();
    }

    private void refreshDisplayedCards() {
        String query = this.searchText.trim().toLowerCase(Locale.ROOT);
        Comparator<ResourceLocation> comparator = cardComparator();
        this.cards = this.allCards.stream()
                .filter(cardId -> matchesSearch(cardId, query))
                .sorted(comparator)
                .toList();
        this.scroll = 0;
    }

    private boolean matchesSearch(ResourceLocation cardId, String query) {
        if (query.isEmpty()) return true;
        if (cardId.toString().toLowerCase(Locale.ROOT).contains(query)) return true;
        if (cardName(cardId).getString().toLowerCase(Locale.ROOT).contains(query)) return true;
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) return false;
        if (rarityName(definition).getString().toLowerCase(Locale.ROOT).contains(query)) return true;
        return definition.unit().toString().toLowerCase(Locale.ROOT).contains(query);
    }

    private Comparator<ResourceLocation> cardComparator() {
        Comparator<ResourceLocation> primary = switch (this.sortCriterion) {
            case LEVEL -> Comparator.comparingInt(this::cardLevel);
            case COST -> Comparator.comparingInt(CardCollectionScreen::cardCost);
            case RARITY -> Comparator.comparingInt(CardCollectionScreen::rarityRank);
            case MOD -> Comparator.comparing(cardId -> cardId.getNamespace().toLowerCase(Locale.ROOT));
        };
        if (!this.sortAscending) primary = primary.reversed();
        return primary.thenComparing(ResourceLocation::toString);
    }

    private int cardLevel(ResourceLocation cardId) {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        if (player != null) return CardCollection.level(player, cardId);
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        return definition == null ? 0 : CardDefinitions.rarity(definition).minLevel();
    }

    private static int cardCost(ResourceLocation cardId) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        return definition == null ? 0 : definition.elixirCost();
    }

    private static int rarityRank(ResourceLocation cardId) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) return 99;
        return switch (definition.rarity().getPath()) {
            case "common" -> 0;
            case "rare" -> 1;
            case "epic" -> 2;
            case "legendary" -> 3;
            case "hero" -> 4;
            default -> 5;
        };
    }

    private void setSortCriterion(SortCriterion criterion) {
        this.sortCriterion = criterion;
        updateSortButtons();
        refreshDisplayedCards();
    }

    private void toggleSortDirection() {
        this.sortAscending = !this.sortAscending;
        updateSortButtons();
        refreshDisplayedCards();
    }

    private void updateSortButtons() {
        for (Map.Entry<SortCriterion, Button> entry : this.sortButtons.entrySet()) {
            entry.getValue().setMessage(sortLabel(entry.getKey()));
        }
        this.directionButton.setMessage(directionLabel());
    }

    private void renderSortIndicator(GuiGraphics graphics) {
        Button selected = this.sortButtons.get(this.sortCriterion);
        if (selected == null) return;
        graphics.fill(selected.getX() + 2, selected.getY() + selected.getHeight() + 1,
                selected.getX() + selected.getWidth() - 2,
                selected.getY() + selected.getHeight() + 2, COLOR_SELECTED);
    }

    private static Component sortLabel(SortCriterion criterion) {
        return Component.translatable(switch (criterion) {
            case LEVEL -> "screen.mineclash.cards.sort.level";
            case COST -> "screen.mineclash.cards.sort.cost";
            case RARITY -> "screen.mineclash.cards.sort.rarity";
            case MOD -> "screen.mineclash.cards.sort.mod";
        });
    }

    private Component directionLabel() {
        return Component.translatable(this.sortAscending
                ? "screen.mineclash.cards.sort.ascending"
                : "screen.mineclash.cards.sort.descending");
    }

    private void syncFromServer() {
        if (ClientCardState.deckRevision() == this.lastDeckRevision) return;
        this.lastDeckRevision = ClientCardState.deckRevision();
        List<ResourceLocation> serverDeck = ClientCardState.deck();
        if (!serverDeck.equals(this.draft)) {
            applyDraftChange(serverDeck, null, false);
        }
    }

    private void updateLayout() {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        this.deckSlotCount = player == null
                ? CardDeckRules.DEFAULT_CARD_SLOTS
                : Math.max(1, Math.min(CardDeckRules.MAX_CARD_SLOTS, CardDeckRules.cardSlots(player)));

        int buttonY = this.height - MARGIN - BUTTON_HEIGHT;
        int availableWidth = this.width - MARGIN * 2;
        this.deckCardWidth = Math.max(18, Math.min(32,
                (availableWidth - (this.deckSlotCount - 1) * 4) / Math.max(1, this.deckSlotCount)));
        this.deckCardHeight = Math.max(24, Math.round(this.deckCardWidth * 4.0F / 3.0F));
        this.deckStep = this.deckCardWidth + 4;
        int deckRowWidth = this.deckStep * this.deckSlotCount - 4;
        this.deckLeft = (this.width - deckRowWidth) / 2;
        int deckCardBottom = buttonY - 8;
        this.deckTop = deckCardBottom - this.deckCardHeight;
        this.deckLabelY = this.deckTop - 10;

        this.collectionLeft = MARGIN;
        this.collectionRight = this.width - MARGIN;
        this.collectionTop = COLLECTION_TOP;
        this.collectionBottom = Math.max(this.collectionTop + CARD_HEIGHT, this.deckLabelY - 8);
    }

    private float updateDeltaSeconds() {
        long now = System.nanoTime();
        if (this.lastFrameNanos == 0L) {
            this.lastFrameNanos = now;
            return 0.016F;
        }
        float delta = (now - this.lastFrameNanos) / 1_000_000_000.0F;
        this.lastFrameNanos = now;
        return Math.max(0.0F, Math.min(0.1F, delta));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.syncFromServer();
        refreshCards();
        this.updateLayout();
        float deltaSeconds = updateDeltaSeconds();
        this.clearButton.active = !this.draft.isEmpty();
        this.resetButton.active = true;

        this.cardHits.clear();
        this.slotHits.clear();
        this.hoveredCard = null;
        this.hoveredDeckSlot = this.drag == null ? slotAt(mouseX, mouseY) : -1;

        float hoverFactor = 1.0F - (float) Math.exp(-HOVER_SPEED * deltaSeconds);
        for (int slot = 0; slot < CardDeckRules.MAX_CARD_SLOTS; slot++) {
            float target = this.drag == null && slot < this.draft.size()
                    && (slot == this.hoveredDeckSlot || slot == this.selectedSlot)
                    ? 1.0F : 0.0F;
            this.deckHover[slot] += (target - this.deckHover[slot]) * hoverFactor;
        }
        updateDrag(deltaSeconds, mouseX, mouseY);
        updateRemovedVisuals(deltaSeconds);
        updateDeckVisuals(deltaSeconds);

        super.render(graphics, mouseX, mouseY, partialTick);

        renderSortIndicator(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, COLOR_TEXT);
        int unlockedCount = (int) this.allCards.stream().filter(ClientCardState::isUnlocked).count();
        graphics.drawString(this.font,
                Component.translatable("screen.mineclash.cards.count", unlockedCount, this.allCards.size()),
                MARGIN, 6, COLOR_TEXT_DIM, true);
        if (!this.searchText.isBlank()) {
            Component match = Component.translatable("screen.mineclash.cards.match_count", this.cards.size());
            graphics.drawString(this.font, match,
                    this.width - MARGIN - this.font.width(match), 6, COLOR_TEXT_DIM, true);
        }

        renderCollection(graphics, mouseX, mouseY, hoverFactor);
        renderDeck(graphics, mouseX, mouseY);
        renderRemovedVisuals(graphics);
        if (this.drag != null) renderDragGhost(graphics, mouseX, mouseY);

        if (this.notice != null) {
            int statusLeft = MARGIN + 116;
            int statusRight = this.width - MARGIN - 52;
            int statusX = statusLeft + Math.max(0, (statusRight - statusLeft - this.font.width(this.notice)) / 2);
            graphics.drawString(this.font, this.notice, statusX, this.height - 19, COLOR_NOTICE, true);
        }

        if (this.drag == null) {
            if (this.hoveredCard != null) {
                renderCardTooltip(graphics, this.hoveredCard, mouseX, mouseY);
            } else if (this.hoveredDeckSlot >= 0) {
                renderSlotTooltip(graphics, this.hoveredDeckSlot, mouseX, mouseY);
            }
        }
    }

    private void updateDrag(float deltaSeconds, int mouseX, int mouseY) {
        if (this.drag == null) return;
        float factor = 1.0F - (float) Math.exp(-DRAG_FOLLOW_SPEED * deltaSeconds);
        this.drag.x += (mouseX - this.drag.x) * factor;
        this.drag.y += (mouseY - this.drag.y) * factor;
        float targetAngle = Mth.clamp((mouseX - this.drag.x) * 1.5F, -10.0F, 10.0F);
        this.drag.angle += (targetAngle - this.drag.angle) * factor;
    }

    private void updateRemovedVisuals(float deltaSeconds) {
        if (this.removedVisuals.isEmpty()) return;
        float factor = 1.0F - (float) Math.exp(-12.0F * deltaSeconds);
        Iterator<RemovedVisual> iterator = this.removedVisuals.iterator();
        while (iterator.hasNext()) {
            RemovedVisual visual = iterator.next();
            visual.alpha -= deltaSeconds * REMOVE_FADE_SPEED;
            visual.y -= deltaSeconds * 28.0F;
            visual.scale += (0.82F - visual.scale) * factor;
            if (visual.alpha <= 0.0F) iterator.remove();
        }
    }

    private void updateDeckVisuals(float deltaSeconds) {
        float factor = 1.0F - (float) Math.exp(-DECK_SLIDE_SPEED * deltaSeconds);
        for (int slot = 0; slot < this.draft.size(); slot++) {
            ResourceLocation cardId = this.draft.get(slot);
            CardVisual visual = this.deckVisuals.get(cardId);
            float targetX = deckCenterX(slot);
            float targetY = deckCenterY() - this.deckHover[slot] * DECK_HOVER_LIFT;
            if (visual == null) {
                visual = new CardVisual(cardId, targetX, targetY, 1.0F);
                this.deckVisuals.put(cardId, visual);
            } else {
                visual.x += (targetX - visual.x) * factor;
                visual.y += (targetY - visual.y) * factor;
                visual.scale += (1.0F - visual.scale) * factor;
            }
        }
        this.deckVisuals.keySet().removeIf(cardId -> !this.draft.contains(cardId));
    }

    private void renderDeck(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(MARGIN - 2, this.deckLabelY - 4, this.width - MARGIN + 2,
                this.deckTop + this.deckCardHeight + 4, COLOR_PANEL);
        Player player = this.minecraft == null ? null : this.minecraft.player;
        int dropSlot = this.drag == null ? -1 : slotAt(mouseX, mouseY);

        for (int slot = 0; slot < this.deckSlotCount; slot++) {
            int x = this.deckLeft + slot * this.deckStep;
            int y = this.deckTop;
            this.slotHits.add(new SlotHit(slot, x, y, this.deckCardWidth, this.deckCardHeight));
            boolean selected = slot == this.selectedSlot;
            boolean dropTarget = slot == dropSlot && slot <= this.draft.size();
            boolean hasCard = slot < this.draft.size();

            CardSlotType slotType = slotTypeAt(slot);
            if (slotType != CardSlotType.NORMAL) {
                graphics.drawCenteredString(this.font,
                        Component.translatable(slotLabelKey(slotType)),
                        x + this.deckCardWidth / 2, this.deckLabelY,
                        slotLabelColor(slotType));
            }

            graphics.fill(x - 1, y - 1, x + this.deckCardWidth + 1, y + this.deckCardHeight + 1,
                    COLOR_PANEL);
            if (!hasCard) {
                int background = dropTarget ? 0x604CFF88 : (selected ? 0x60FFE066 : COLOR_SLOT);
                graphics.fill(x, y, x + this.deckCardWidth, y + this.deckCardHeight, background);
            } else if (dropTarget || selected) {
                graphics.fill(x, y, x + this.deckCardWidth, y + this.deckCardHeight,
                        dropTarget ? 0x604CFF88 : 0x60FFE066);
            }

            if (!hasCard) {
                Component empty = Component.translatable("screen.mineclash.cards.empty");
                graphics.drawCenteredString(this.font, empty,
                        x + this.deckCardWidth / 2,
                        y + (this.deckCardHeight - 8) / 2, 0xFF777788);
                drawSlotOutline(graphics, x, y, this.deckCardWidth, this.deckCardHeight,
                        dropTarget ? COLOR_DROP_TARGET : (selected ? COLOR_SELECTED : slotBorderColor(slotType)),
                        dropTarget ? 2 : 1);
            }
        }

        for (int slot = 0; slot < this.draft.size(); slot++) {
            ResourceLocation cardId = this.draft.get(slot);
            if (this.drag != null && !this.drag.fromCollection && this.drag.cardId.equals(cardId)) {
                continue;
            }
            CardVisual visual = this.deckVisuals.get(cardId);
            if (visual == null) continue;
            CardSlotType slotType = slotTypeAt(slot);
            boolean evolvedArt = isEvolvedArt(cardId, slotType);
            drawCardVisual(graphics, cardId, visual.x, visual.y,
                    this.deckCardWidth, this.deckCardHeight, visual.scale, 1.0F,
                    evolvedArt, true, !ClientCardState.isUnlocked(cardId));
        }
    }

    private void renderCollection(GuiGraphics graphics, int mouseX, int mouseY, float hoverFactor) {
        graphics.fill(this.collectionLeft - 2, this.collectionTop - 2,
                this.collectionRight + 2, this.collectionBottom + 2, COLOR_PANEL);
        if (this.drag != null && !this.drag.fromCollection && isInCollection(mouseX, mouseY)) {
            drawOutline(graphics, this.collectionLeft - 2, this.collectionTop - 2,
                    this.collectionRight + 2, this.collectionBottom + 2, COLOR_DROP_TARGET, 2);
        }
        if (this.cards.isEmpty()) {
            Component empty = Component.translatable(this.searchText.isBlank()
                    ? "screen.mineclash.cards.empty_collection"
                    : "screen.mineclash.cards.empty_search");
            graphics.drawCenteredString(this.font, empty,
                    (this.collectionLeft + this.collectionRight) / 2,
                    (this.collectionTop + this.collectionBottom) / 2 - 4, COLOR_TEXT_DIM);
            this.scrollMax = 0;
            return;
        }

        int areaWidth = this.collectionRight - this.collectionLeft;
        int areaHeight = this.collectionBottom - this.collectionTop;
        int columns = Math.max(1, Math.min(12,
                (areaWidth + GRID_GAP) / (CARD_WIDTH + GRID_GAP)));
        int gridWidth = columns * CARD_WIDTH + (columns - 1) * GRID_GAP;
        int gridLeft = this.collectionLeft + (areaWidth - gridWidth) / 2;
        int rows = (this.cards.size() + columns - 1) / columns;
        int contentHeight = rows * CARD_HEIGHT + Math.max(0, rows - 1) * GRID_ROW_GAP;
        this.scrollMax = Math.max(0, contentHeight - areaHeight);
        this.scroll = Math.max(0, Math.min(this.scroll, this.scrollMax));

        graphics.enableScissor(this.collectionLeft, this.collectionTop,
                this.collectionRight, this.collectionBottom);
        try {
            for (int index = 0; index < this.cards.size(); index++) {
                ResourceLocation cardId = this.cards.get(index);
                int column = index % columns;
                int row = index / columns;
                int x = gridLeft + column * (CARD_WIDTH + GRID_GAP);
                int y = this.collectionTop + row * (CARD_HEIGHT + GRID_ROW_GAP) - this.scroll;
                if (y + CARD_HEIGHT <= this.collectionTop || y >= this.collectionBottom) continue;

                this.cardHits.add(new CardHit(cardId, x, y, CARD_WIDTH, CARD_HEIGHT));
                boolean hovered = this.drag == null
                        && mouseX >= this.collectionLeft && mouseX < this.collectionRight
                        && mouseY >= this.collectionTop && mouseY < this.collectionBottom
                        && mouseX >= x && mouseX < x + CARD_WIDTH
                        && mouseY >= y && mouseY < y + CARD_HEIGHT;
                if (hovered) this.hoveredCard = cardId;

                float target = hovered ? 1.0F : 0.0F;
                float hover = this.collectionHover.getOrDefault(cardId, 0.0F);
                hover += (target - hover) * hoverFactor;
                this.collectionHover.put(cardId, hover);
                float lift = hover * 3.0F;
                float scale = 1.0F + hover * CARD_HOVER_SCALE;
                float alpha = 1.0F;
                if (this.drag != null && this.drag.fromCollection && this.drag.cardId.equals(cardId)) {
                    alpha = 0.35F;
                }

                boolean locked = !ClientCardState.isUnlocked(cardId);
                drawCardVisual(graphics, cardId, x + CARD_WIDTH / 2.0F, y + CARD_HEIGHT / 2.0F - lift,
                        CARD_WIDTH, CARD_HEIGHT, scale, alpha, false, true, locked);

                int outlineY = y - Math.round(lift);
                CardDefinition definition = CardDefinitions.cardOrNull(cardId);
                if (definition != null && definition.evolution().isPresent()) {
                    graphics.fill(x + CARD_WIDTH - 5, outlineY + 2,
                            x + CARD_WIDTH - 2, outlineY + 5, COLOR_EVOLUTION);
                }
            }
        } finally {
            graphics.disableScissor();
        }

        if (this.scrollMax > 0) {
            int trackX = this.collectionRight + 5;
            int trackTop = this.collectionTop;
            int trackHeight = areaHeight;
            graphics.fill(trackX, trackTop, trackX + 2, trackTop + trackHeight, 0x60000000);
            int thumbHeight = Math.max(10, trackHeight * areaHeight / contentHeight);
            int thumbY = trackTop + (trackHeight - thumbHeight) * this.scroll / this.scrollMax;
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, COLOR_SELECTED);
        }
    }

    private void renderRemovedVisuals(GuiGraphics graphics) {
        for (RemovedVisual visual : this.removedVisuals) {
            drawCardVisual(graphics, visual.cardId, visual.x, visual.y,
                    this.deckCardWidth, this.deckCardHeight, visual.scale, visual.alpha,
                    visual.evolvedArt, true, false);
        }
    }

    private void renderDragGhost(GuiGraphics graphics, int mouseX, int mouseY) {
        DragState active = this.drag;
        if (active == null) return;
        float width = CARD_WIDTH * 1.08F;
        float height = CARD_HEIGHT * 1.08F;
        graphics.fill((int) (active.x - width / 2.0F + 4), (int) (active.y - height / 2.0F + 4),
                (int) (active.x + width / 2.0F + 4), (int) (active.y + height / 2.0F + 4), 0x55000000);

        boolean evolvedArt = !active.fromCollection && active.sourceSlot >= 0
                && isEvolvedArt(active.cardId, slotTypeAt(active.sourceSlot));
        boolean locked = !ClientCardState.isUnlocked(active.cardId);
        graphics.pose().pushPose();
        graphics.pose().translate(active.x, active.y, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(active.angle));
        graphics.pose().scale(1.08F, 1.08F, 1.0F);
        try {
            drawCardArt(graphics, active.cardId, -CARD_WIDTH / 2, -CARD_HEIGHT / 2,
                    CARD_WIDTH, CARD_HEIGHT, evolvedArt, true, locked);
        } finally {
            graphics.pose().popPose();
        }
        if (slotAt(mouseX, mouseY) > this.draft.size()) {
            graphics.drawCenteredString(this.font,
                    Component.translatable("screen.mineclash.cards.notice_contiguous"),
                    mouseX, mouseY - 28, COLOR_NOTICE);
        }
    }

    private void drawCardVisual(GuiGraphics graphics, ResourceLocation cardId, float centerX, float centerY,
                                int width, int height, float scale, float alpha, boolean evolvedArt,
                                boolean costBadge, boolean locked) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        boolean fading = alpha < 0.999F;
        try {
            if (fading) {
                graphics.flush();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.max(0.0F, alpha));
            }
            drawCardArt(graphics, cardId, -width / 2, -height / 2, width, height,
                    evolvedArt, costBadge, locked);
            if (fading) graphics.flush();
        } finally {
            if (fading) RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.pose().popPose();
        }
    }

    private void drawCardArt(GuiGraphics graphics, ResourceLocation cardId, int x, int y,
                             int width, int height, boolean evolvedArt, boolean costBadge, boolean locked) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) {
            graphics.fill(x, y, x + width, y + height, fallbackFaceColor(cardId));
            return;
        }
        CardRarityDefinition rarity = CardDefinitions.rarity(definition);
        ResourceLocation frame = frameFor(rarity, evolvedArt);
        boolean texturedFrame = textureExists(frame);
        CardFrameGeometry.Portrait portrait = texturedFrame
                ? CardFrameGeometry.portrait(frame).orElse(null)
                : null;

        int faceX = x;
        int faceY = y;
        int faceWidth = width;
        int faceHeight = height;
        if (portrait != null) {
            faceX = x + Math.round(portrait.x() * width);
            faceY = y + Math.round(portrait.y() * height);
            faceWidth = Math.max(1, Math.round(portrait.width() * width));
            faceHeight = Math.max(1, Math.round(portrait.height() * height));
        }

        ResourceLocation face = definition.face().orElse(null);
        if (evolvedArt) {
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
            graphics.drawString(this.font, initial,
                    faceX + (faceWidth - this.font.width(initial)) / 2,
                    faceY + (faceHeight - 8) / 2, COLOR_TEXT, true);
        }

        if (texturedFrame) {
            blitCard(graphics, frame, x, y, width, height);
        } else {
            drawOutline(graphics, x, y, x + width, y + height,
                    fallbackFrameColor(definition.rarity()), 1);
        }

        if (locked) {
            graphics.fill(x, y, x + width, y + height, 0xB0000000);
        }
        if (costBadge) {
            drawCostBadge(graphics, x + width / 2, y + height, definition.elixirCost());
        }
    }

    private void drawCostBadge(GuiGraphics graphics, int centerX, int cardBottom, int cost) {
        if (cost <= 0) return;
        String label = Integer.toString(cost);
        int textWidth = this.font.width(label);
        int width = Math.max(12, textWidth + 6);
        int height = 12;
        int left = centerX - width / 2;
        int top = cardBottom - 10;
        graphics.fill(left, top, left + width, top + height, 0xFF5A123E);
        graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, 0xFFE0359A);
        graphics.drawString(this.font, label, left + (width - textWidth) / 2, top + 2,
                COLOR_TEXT, true);
    }

    private void renderCardTooltip(GuiGraphics graphics, ResourceLocation cardId, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        lines.add(cardName(cardId).copy().withStyle(ChatFormatting.WHITE));
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition != null) {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.level",
                    cardLevel(cardId)).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.elixir",
                    definition.elixirCost()).withStyle(ChatFormatting.GRAY));
            if (definition.cooldownTicks() > 0) {
                lines.add(Component.translatable("screen.mineclash.cards.tooltip.cooldown",
                        String.format(Locale.ROOT, "%.1f", definition.cooldownTicks() / 20.0F))
                        .withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.rarity",
                    rarityName(definition)).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.mod",
                    cardId.getNamespace()).withStyle(ChatFormatting.GRAY));
            definition.evolution().ifPresent(evolution -> lines.add(
                    Component.translatable("screen.mineclash.cards.tooltip.evolution", evolution.cycles())
                            .withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        if (!ClientCardState.isUnlocked(cardId)) {
            lines.add(Component.translatable("screen.mineclash.cards.locked")
                    .withStyle(ChatFormatting.RED));
        } else if (this.draft.contains(cardId)) {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.in_deck")
                    .withStyle(ChatFormatting.GREEN));
            if (this.selectedSlot >= 0) {
                lines.add(Component.translatable("screen.mineclash.cards.tooltip.click_place")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                lines.add(Component.translatable("screen.mineclash.cards.tooltip.click_remove")
                        .withStyle(ChatFormatting.YELLOW));
            }
        } else if (this.selectedSlot >= 0) {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.click_place")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.click_add")
                    .withStyle(ChatFormatting.YELLOW));
        }
        lines.add(Component.translatable("screen.mineclash.cards.tooltip.drag")
                .withStyle(ChatFormatting.DARK_GRAY));
        graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    private void renderSlotTooltip(GuiGraphics graphics, int slot, int mouseX, int mouseY) {
        CardSlotType slotType = slotTypeAt(slot);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(slotLabelKey(slotType)).withStyle(ChatFormatting.WHITE));
        if (slot < this.draft.size()) {
            lines.add(cardName(this.draft.get(slot)));
        } else {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.slot_empty"));
        }
        if (slot == this.selectedSlot) {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.slot_selected")
                    .withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.slot_click")
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (slot < this.draft.size()) {
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.slot_right_remove")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("screen.mineclash.cards.tooltip.slot_drag")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        if (button == 0 || button == 1) {
            for (SlotHit hit : this.slotHits) {
                if (!hit.contains(mouseX, mouseY)) continue;
                if (button == 0 && hit.slot() < this.draft.size()) {
                    clearSearchFocus();
                    beginPress(this.draft.get(hit.slot()), false, hit.slot(), mouseX, mouseY);
                } else {
                    clickSlot(hit.slot(), button);
                }
                return true;
            }
        }
        if (isInCollection(mouseX, mouseY)) {
            for (CardHit hit : this.cardHits) {
                if (!hit.contains(mouseX, mouseY)) continue;
                clearSearchFocus();
                if (button == 0 && ClientCardState.isUnlocked(hit.cardId())) {
                    beginPress(hit.cardId(), true, -1, mouseX, mouseY);
                } else {
                    clickCollectionCard(hit.cardId(), button, mouseX, mouseY);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.pressedCard != null) {
            if (this.drag == null) {
                double distanceX = mouseX - this.pressX;
                double distanceY = mouseY - this.pressY;
                if (distanceX * distanceX + distanceY * distanceY >= DRAG_THRESHOLD * DRAG_THRESHOLD) {
                    this.drag = new DragState(this.pressedCard, this.pressedFromCollection,
                            this.pressedSlot, (float) mouseX, (float) mouseY);
                    this.selectedSlot = -1;
                    this.notice = null;
                }
            }
            if (this.drag != null) return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.pressedCard != null) {
            ResourceLocation cardId = this.pressedCard;
            boolean fromCollection = this.pressedFromCollection;
            int slot = this.pressedSlot;
            DragState activeDrag = this.drag;
            this.pressedCard = null;
            this.pressedFromCollection = false;
            this.pressedSlot = -1;
            this.drag = null;
            if (activeDrag != null) {
                dropDrag(activeDrag, mouseX, mouseY);
            } else if (button == 0) {
                if (fromCollection) {
                    clickCollectionCard(cardId, 0, mouseX, mouseY);
                } else {
                    clickSlot(slot, 0);
                }
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void beginPress(ResourceLocation cardId, boolean fromCollection, int slot,
                            double mouseX, double mouseY) {
        this.pressedCard = cardId;
        this.pressedFromCollection = fromCollection;
        this.pressedSlot = slot;
        this.pressX = mouseX;
        this.pressY = mouseY;
        this.drag = null;
    }

    private void dropDrag(DragState active, double mouseX, double mouseY) {
        int targetSlot = slotAt(mouseX, mouseY);
        if (targetSlot >= 0) {
            if (targetSlot > this.draft.size()) {
                this.notice = Component.translatable("screen.mineclash.cards.notice_contiguous");
                return;
            }
            if (!active.fromCollection && targetSlot == active.sourceSlot) return;
            List<ResourceLocation> next = CardDeckEditing.place(
                    this.draft, targetSlot, active.cardId, this.deckSlotCount);
            if (next == null || next.equals(this.draft)) return;
            applyDraftChange(next, new Spawn(active.cardId, (float) mouseX, (float) mouseY), true);
            return;
        }
        if (active.fromCollection) return;
        if (isInCollection(mouseX, mouseY) && this.draft.contains(active.cardId)) {
            applyDraftChange(CardDeckEditing.remove(this.draft, active.cardId),
                    new Spawn(active.cardId, (float) mouseX, (float) mouseY), true);
        }
    }

    private void clickSlot(int slot, int button) {
        if (button == 1) {
            if (slot < this.draft.size()) {
                applyDraftChange(CardDeckEditing.removeAt(this.draft, slot), null, true);
            }
            return;
        }
        if (slot == this.selectedSlot) {
            this.selectedSlot = -1;
            return;
        }
        if (slot <= this.draft.size()) {
            this.selectedSlot = slot;
        } else {
            this.selectedSlot = -1;
            this.notice = Component.translatable("screen.mineclash.cards.notice_contiguous");
        }
    }

    private void clickCollectionCard(ResourceLocation cardId, int button,
                                     double mouseX, double mouseY) {
        if (!ClientCardState.isUnlocked(cardId)) {
            this.notice = Component.translatable("screen.mineclash.cards.notice_locked");
            return;
        }
        if (button == 1) {
            if (this.draft.contains(cardId)) {
                applyDraftChange(CardDeckEditing.remove(this.draft, cardId), null, true);
            }
            return;
        }

        boolean wasInDraft = this.draft.contains(cardId);
        List<ResourceLocation> next;
        if (this.selectedSlot >= 0) {
            next = CardDeckEditing.place(this.draft, this.selectedSlot, cardId, this.deckSlotCount);
        } else {
            next = CardDeckEditing.toggle(this.draft, cardId, this.deckSlotCount);
            if (next == null) {
                this.notice = Component.translatable("screen.mineclash.cards.notice_full");
                return;
            }
        }
        if (next == null || next.equals(this.draft)) return;
        Spawn spawn = wasInDraft ? null : new Spawn(cardId, (float) mouseX, (float) mouseY);
        applyDraftChange(next, spawn, true);
    }

    private void clearDeck() {
        if (this.draft.isEmpty()) return;
        applyDraftChange(List.of(), null, true);
    }

    private void resetDeck() {
        List<ResourceLocation> defaults = CardDeckEditing.defaultDeck(
                ClientCardState.unlockedCards(), this.deckSlotCount);
        if (defaults.equals(this.draft)) return;
        applyDraftChange(defaults, null, true);
    }

    private void applyDraftChange(List<ResourceLocation> nextDraft, @Nullable Spawn spawn, boolean send) {
        List<ResourceLocation> previous = List.copyOf(this.draft);
        if (previous.equals(nextDraft)) return;
        this.draft = new ArrayList<>(nextDraft);

        for (int oldSlot = 0; oldSlot < previous.size(); oldSlot++) {
            ResourceLocation cardId = previous.get(oldSlot);
            if (this.draft.contains(cardId)) continue;
            CardVisual visual = this.deckVisuals.remove(cardId);
            float x;
            float y;
            if (spawn != null && spawn.cardId().equals(cardId)) {
                x = spawn.x();
                y = spawn.y();
            } else if (visual != null) {
                x = visual.x;
                y = visual.y;
            } else {
                x = deckCenterX(oldSlot);
                y = deckCenterY();
            }
            this.removedVisuals.add(new RemovedVisual(cardId, x, y, 1.0F,
                    visual == null ? 0.9F : visual.scale, isEvolvedArt(cardId, slotTypeAt(oldSlot))));
        }

        for (int slot = 0; slot < this.draft.size(); slot++) {
            ResourceLocation cardId = this.draft.get(slot);
            boolean spawned = spawn != null && spawn.cardId().equals(cardId);
            CardVisual visual = this.deckVisuals.get(cardId);
            if (visual == null) {
                float x = spawned ? spawn.x() : deckCenterX(slot);
                float y = spawned ? spawn.y() : deckCenterY();
                visual = new CardVisual(cardId, x, y, spawned ? 1.0F : 0.86F);
                this.deckVisuals.put(cardId, visual);
            } else if (spawned) {
                visual.x = spawn.x();
                visual.y = spawn.y();
                visual.scale = 1.02F;
            }
        }
        this.selectedSlot = -1;
        this.notice = null;
        if (send) sendDeck();
    }

    private void sendDeck() {
        PacketDistributor.sendToServer(new SetCardDeckPayload(this.draft));
    }

    private void clearSearchFocus() {
        if (this.searchBox != null) this.searchBox.setFocused(false);
        this.setFocused(null);
    }

    private int slotAt(double mouseX, double mouseY) {
        if (this.deckSlotCount <= 0) return -1;
        if (mouseY < this.deckTop - 2 || mouseY > this.deckTop + this.deckCardHeight + 2) return -1;
        for (int slot = 0; slot < this.deckSlotCount; slot++) {
            int x = this.deckLeft + slot * this.deckStep;
            if (mouseX >= x - 2 && mouseX < x + this.deckCardWidth + 2) return slot;
        }
        return -1;
    }

    private boolean isInCollection(double mouseX, double mouseY) {
        return mouseX >= this.collectionLeft && mouseX < this.collectionRight
                && mouseY >= this.collectionTop && mouseY < this.collectionBottom;
    }

    private float deckCenterX(int slot) {
        return this.deckLeft + slot * this.deckStep + this.deckCardWidth / 2.0F;
    }

    private float deckCenterY() {
        return this.deckTop + this.deckCardHeight / 2.0F;
    }

    private CardSlotType slotTypeAt(int slot) {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        if (player == null) {
            return CardDeckRules.slotType(slot, CardDeckRules.DEFAULT_CARD_SLOTS,
                    CardDeckRules.DEFAULT_EVOLUTION_SLOTS, CardDeckRules.DEFAULT_WILD_SLOTS,
                    CardDeckRules.DEFAULT_HERO_SLOTS);
        }
        return CardDeckRules.slotType(player, slot);
    }

    private static boolean isEvolvedArt(ResourceLocation cardId, CardSlotType slotType) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        return definition != null && slotType.evolutionCapable() && definition.evolution().isPresent();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.drag == null && this.pressedCard == null
                && isInCollection(mouseX, mouseY) && this.scrollMax > 0) {
            int before = this.scroll;
            this.scroll = Math.max(0, Math.min(this.scrollMax,
                    this.scroll - (int) Math.round(scrollY * 24.0D)));
            return this.scroll != before;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String slotLabelKey(CardSlotType slotType) {
        return switch (slotType) {
            case EVOLUTION -> "screen.mineclash.cards.slot.evolution";
            case WILD -> "screen.mineclash.cards.slot.wild";
            case HERO -> "screen.mineclash.cards.slot.hero";
            case NORMAL -> "screen.mineclash.cards.slot.normal";
        };
    }

    private static int slotLabelColor(CardSlotType slotType) {
        return switch (slotType) {
            case EVOLUTION -> 0xFFC15CFF;
            case WILD -> 0xFF5FD6E8;
            case HERO -> 0xFFF1C40F;
            case NORMAL -> COLOR_TEXT_DIM;
        };
    }

    private static int slotBorderColor(CardSlotType slotType) {
        return switch (slotType) {
            case EVOLUTION -> 0xFF7B2CBF;
            case WILD -> 0xFF1F7A8C;
            case HERO -> 0xFF8A6A00;
            case NORMAL -> 0xFF4A4A5A;
        };
    }

    private Component cardName(ResourceLocation cardId) {
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        ResourceLocation unitId = definition == null ? cardId : definition.unit();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(unitId);
        String fallback = type == null ? unitId.toString() : type.getDescription().getString();
        return Component.translatableWithFallback("card.mineclash." + cardId.getPath(), fallback);
    }

    private static Component rarityName(CardDefinition definition) {
        ResourceLocation rarityId = definition.rarity();
        String fallback = rarityId.getPath();
        if (!fallback.isEmpty()) {
            fallback = Character.toUpperCase(fallback.charAt(0)) + fallback.substring(1);
        }
        return Component.translatableWithFallback(
                "card.rarity." + rarityId.getNamespace() + "." + rarityId.getPath(), fallback);
    }

    private static ResourceLocation frameFor(CardRarityDefinition rarity, boolean evolvedArt) {
        if (evolvedArt) {
            ResourceLocation evolved = rarity.evolvedFrame().orElse(null);
            if (evolved != null && textureExists(evolved)) return evolved;
        }
        return rarity.frame(false, false);
    }

    private static boolean textureExists(ResourceLocation texture) {
        return net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(texture).isPresent();
    }

    private static void blitCard(GuiGraphics graphics, ResourceLocation texture, int x, int y,
                                 int width, int height) {
        graphics.blit(texture, x, y, width, height, 0.0F, 0.0F,
                16, 16, 16, 16);
    }

    private static void drawOutline(GuiGraphics graphics, int left, int top, int right, int bottom,
                                    int color, int thickness) {
        int t = Math.max(1, thickness);
        graphics.fill(left, top, right, top + t, color);
        graphics.fill(left, bottom - t, right, bottom, color);
        graphics.fill(left, top, left + t, bottom, color);
        graphics.fill(right - t, top, right, bottom, color);
    }

    private static void drawSlotOutline(GuiGraphics graphics, int x, int y, int width, int height,
                                        int color, int thickness) {
        drawOutline(graphics, x - 1, y - 1, x + width + 1, y + height + 1, color, thickness);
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

    private static final class CardVisual {
        final ResourceLocation cardId;
        float x;
        float y;
        float scale;

        CardVisual(ResourceLocation cardId, float x, float y, float scale) {
            this.cardId = cardId;
            this.x = x;
            this.y = y;
            this.scale = scale;
        }
    }

    private static final class RemovedVisual {
        final ResourceLocation cardId;
        final boolean evolvedArt;
        float x;
        float y;
        float alpha;
        float scale;

        RemovedVisual(ResourceLocation cardId, float x, float y, float alpha,
                      float scale, boolean evolvedArt) {
            this.cardId = cardId;
            this.x = x;
            this.y = y;
            this.alpha = alpha;
            this.scale = scale;
            this.evolvedArt = evolvedArt;
        }
    }

    private static final class DragState {
        final ResourceLocation cardId;
        final boolean fromCollection;
        final int sourceSlot;
        float x;
        float y;
        float angle;

        DragState(ResourceLocation cardId, boolean fromCollection, int sourceSlot,
                  float x, float y) {
            this.cardId = cardId;
            this.fromCollection = fromCollection;
            this.sourceSlot = sourceSlot;
            this.x = x;
            this.y = y;
        }
    }

    private record Spawn(ResourceLocation cardId, float x, float y) {
    }

    private record CardHit(ResourceLocation cardId, int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private record SlotHit(int slot, int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}
