package org.liziyowo.mineclash.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.network.CRPayloads;

/**
 * 生物可视化编辑器（客户端界面）：
 * 可切换 Evolved / Heroic（ClashMob 专属，二者互斥）并调整生物等级，
 * 每次操作立即通过 {@link CRPayloads.EditClashMobPayload} 同步回服务端。
 *
 * 等级区域布局：左侧 [-]（减）、中间等级显示（点击后可直接键入数字）、右侧 [+]（加）。
 */
public class ClashMobEditorScreen extends Screen {
    private static final int MIN_LEVEL = CRLeveled.MIN_LEVEL;
    private static final int MAX_LEVEL = CRLeveled.MAX_LEVEL;

    private static final int COLOR_ON = 0x55FF55;
    private static final int COLOR_OFF = 0xFF5555;
    private static final int COLOR_EVOLVED = 0xAA00AA;
    private static final int COLOR_HEROIC = 0xFFAA00;
    private static final int COLOR_EDITING = 0xFFFF55;

    /** 编辑目标：任意生物；Evolved / Heroic 仅在目标是 ClashMob 时才有意义。 */
    private final LivingEntity mob;
    /** 目标对应的 ClashMob；非 ClashMob 时为 null。 */
    private final ClashMob clashMob;
    /** 目标是否能够觉醒：非 ClashMob 或 {@link ClashMob#evolvable()} 为 false 时不可觉醒。 */
    private final boolean canEvolve;
    /** 目标是否能够成为英雄：非 ClashMob 或 {@link ClashMob#enableHeroic()} 为 false 时不可。 */
    private final boolean canBeHeroic;
    private boolean evolved;
    private boolean heroic;
    private int level;

    /** 是否处于等级键盘输入模式（点击中间等级显示后进入）。 */
    private boolean levelInputActive;
    private String levelInput = "";

    private Button evolvedButton;
    private Button heroicButton;
    private Button levelMinusButton;
    private Button levelDisplayButton;
    private Button levelPlusButton;

    public ClashMobEditorScreen(LivingEntity mob) {
        super(Component.translatable("screen.mineclash.editor"));
        this.mob = mob;
        this.clashMob = mob instanceof ClashMob c ? c : null;
        this.canEvolve = this.clashMob != null && this.clashMob.evolvable();
        this.canBeHeroic = this.clashMob != null && this.clashMob.enableHeroic();
        this.evolved = this.clashMob != null && this.clashMob.evolved();
        this.heroic = this.clashMob != null && this.clashMob.heroic();
        this.level = CRLeveled.of(mob);
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int width = 200;
        int height = 20;
        int y = centerY - 60;

        // 不可觉醒（包括非 ClashMob 的原版生物）时不提供「进化」开关
        this.evolvedButton = null;
        if (this.canEvolve) {
            this.evolvedButton = addRenderableWidget(Button.builder(Component.literal("Evolved"), b -> toggleEvolved())
                    .bounds(centerX - width / 2, y, width, height)
                    .build());
            y += 28;
        }
        // 不能成为英雄时同样不提供「英雄」开关
        this.heroicButton = null;
        if (this.canBeHeroic) {
            this.heroicButton = addRenderableWidget(Button.builder(Component.literal("Heroic"), b -> toggleHeroic())
                    .bounds(centerX - width / 2, y, width, height)
                    .build());
            y += 34;
        }

        // 等级行：[-] [等级显示] [+]
        int minusWidth = 40;
        int displayWidth = 120;
        int plusWidth = 40;
        int rowStartX = centerX - (minusWidth + displayWidth + plusWidth) / 2;
        this.levelMinusButton = addRenderableWidget(Button.builder(Component.literal("-"), b -> changeLevel(-1))
                .bounds(rowStartX, y, minusWidth, height)
                .build());
        this.levelDisplayButton = addRenderableWidget(Button.builder(Component.literal(""), b -> beginLevelInput())
                .bounds(rowStartX + minusWidth, y, displayWidth, height)
                .build());
        this.levelPlusButton = addRenderableWidget(Button.builder(Component.literal("+"), b -> changeLevel(1))
                .bounds(rowStartX + minusWidth + displayWidth, y, plusWidth, height)
                .build());
        y += 34;
        addRenderableWidget(Button.builder(Component.translatable("screen.mineclash.editor.close"), b -> onClose())
                .bounds(centerX - width / 2, y, width, height)
                .build());

        updateButtonLabels();
    }

    private void toggleEvolved() {
        commitLevelInput();
        this.evolved = !this.evolved;
        if (this.evolved) {
            this.heroic = false;
        }
        updateButtonLabels();
        sendUpdate();
    }

    private void toggleHeroic() {
        commitLevelInput();
        this.heroic = !this.heroic;
        if (this.heroic) {
            this.evolved = false;
        }
        updateButtonLabels();
        sendUpdate();
    }

    private void changeLevel(int delta) {
        commitLevelInput();
        this.level = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, this.level + delta));
        updateButtonLabels();
        sendUpdate();
    }

    /** 点击中间等级显示：进入键盘输入模式，输入内容从空开始。 */
    private void beginLevelInput() {
        if (this.levelInputActive) {
            return;
        }
        this.levelInputActive = true;
        this.levelInput = "";
        this.levelDisplayButton.setFocused(true);
        updateButtonLabels();
    }

    /** 提交键盘输入：解析数字并 clamp 到 [MIN_LEVEL, MAX_LEVEL]，空输入则忽略。 */
    private void commitLevelInput() {
        if (!this.levelInputActive) {
            return;
        }
        this.levelInputActive = false;
        if (!this.levelInput.isEmpty()) {
            try {
                int parsed = Integer.parseInt(this.levelInput);
                if (parsed >= MIN_LEVEL && parsed <= MAX_LEVEL) {
                    this.level = parsed;
                    sendUpdate();
                }
            } catch (NumberFormatException ignored) {
                // 输入不合法则保持原等级
            }
        }
        this.levelInput = "";
        updateButtonLabels();
    }

    /** 取消键盘输入（Escape），恢复原显示。 */
    private void cancelLevelInput() {
        this.levelInputActive = false;
        this.levelInput = "";
        updateButtonLabels();
    }

    private void sendUpdate() {
        PacketDistributor.sendToServer(new CRPayloads.EditClashMobPayload(
                mob.getId(), this.canEvolve && this.evolved, this.canBeHeroic && this.heroic, this.level));
    }

    private void updateButtonLabels() {
        if (this.evolvedButton != null) {
            this.evolvedButton.setMessage(Component.translatable("screen.mineclash.editor.evolved")
                    .append(": ")
                    .append(Component.translatable(evolved ? "screen.mineclash.editor.on" : "screen.mineclash.editor.off"))
                    .withStyle(style -> style.withColor(evolved ? COLOR_EVOLVED : COLOR_OFF)));
        }
        if (this.heroicButton != null) {
            this.heroicButton.setMessage(Component.translatable("screen.mineclash.editor.heroic")
                    .append(": ")
                    .append(Component.translatable(heroic ? "screen.mineclash.editor.on" : "screen.mineclash.editor.off"))
                    .withStyle(style -> style.withColor(heroic ? COLOR_HEROIC : COLOR_OFF)));
        }
        this.levelMinusButton.setMessage(Component.literal("-"));
        MutableComponent levelText = this.levelInputActive
                ? Component.literal(this.levelInput + "_")
                : Component.literal(String.valueOf(this.level));
        this.levelDisplayButton.setMessage(levelText.withStyle(style -> style.withColor(this.levelInputActive ? COLOR_EDITING : 0xFFFFFF)));
        this.levelPlusButton.setMessage(Component.literal("+"));
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.levelInputActive && codePoint >= '0' && codePoint <= '9') {
            if (this.levelInput.length() < 3) {
                this.levelInput += codePoint;
                updateButtonLabels();
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.levelInputActive) {
            if (keyCode == InputConstants.KEY_RETURN
                    || keyCode == InputConstants.KEY_NUMPADENTER) {
                commitLevelInput();
            } else if (keyCode == InputConstants.KEY_ESCAPE) {
                cancelLevelInput();
            } else if (keyCode == InputConstants.KEY_BACKSPACE) {
                if (!this.levelInput.isEmpty()) {
                    this.levelInput = this.levelInput.substring(0, this.levelInput.length() - 1);
                    updateButtonLabels();
                }
            }
            // 输入模式下吞掉其它按键，避免误触发按钮
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        // 输入模式下点击等级显示区域之外时提交输入
        if (this.levelInputActive && this.levelDisplayButton != null) {
            double x0 = this.levelDisplayButton.getX();
            double y0 = this.levelDisplayButton.getY();
            double x1 = x0 + this.levelDisplayButton.getWidth();
            double y1 = y0 + this.levelDisplayButton.getHeight();
            if (mouseX < x0 || mouseX > x1 || mouseY < y0 || mouseY > y1) {
                commitLevelInput();
            }
        }
        return handled;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("screen.mineclash.editor.title", mob.getName()),
                this.width / 2, this.height / 2 - 90, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
