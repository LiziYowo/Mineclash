package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.liziyowo.mineclash.card.CardDefinition;
import org.liziyowo.mineclash.card.CardDefinitions;
import org.liziyowo.mineclash.card.CardDeckRules;
import org.liziyowo.mineclash.card.CardDeploymentGroup;
import org.liziyowo.mineclash.card.CardEvolution;
import org.liziyowo.mineclash.card.CardPlacement;
import org.liziyowo.mineclash.card.CardSlotType;
import org.liziyowo.mineclash.card.LocalOffset;
import org.liziyowo.mineclash.client.card.ClientCardState;

import java.util.ArrayList;
import java.util.List;

/**
 * 卡牌模式下、真正释放之前的部署投影。
 *
 * <p>投影只依赖卡牌数据里的阵型与实体类型尺寸，因此原版生物、其他模组生物和本模组
 * 生物都能显示。每个生物用半透明投影柱表示其落点和碰撞范围，目标位置额外绘制落点圆环。</p>
 */
public final class CardDeploymentPreviewRenderer {
    private static final double MAX_DIST_SQ = 64.0D * 64.0D;
    private static final int RING_SEGMENTS = 48;
    private static final float COLOR_R = 0.32F;
    private static final float COLOR_G = 0.78F;
    private static final float COLOR_B = 1.0F;

    private CardDeploymentPreviewRenderer() {
    }

    private record Marker(double x, double y, double z, float width, float height) {
    }

    public static void render(Minecraft minecraft, Camera camera, PoseStack poseStack,
                              MultiBufferSource bufferSource, float partialTick) {
        if (!ClientCardState.isActive()) return;
        Player player = minecraft.player;
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        ResourceLocation cardId = ClientCardState.selectedCard();
        if (cardId == null) return;
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) return;
        ClientLevel level = minecraft.level;
        if (level == null) return;

        BlockPos target = CardPlacement.findTarget(level, player, partialTick);
        if (target == null) return;
        Vec3 cameraPos = camera.getPosition();
        double centerX = target.getX() + 0.5D;
        double centerZ = target.getZ() + 0.5D;
        List<Marker> markers = new ArrayList<>();
        double maxDistance = 0.0D;
        float maxWidth = 0.0F;
        int deckSlot = ClientCardState.deck().indexOf(cardId);
        CardSlotType slotType = deckSlot < 0 ? CardSlotType.NORMAL : CardDeckRules.slotType(player, deckSlot);
        CardEvolution evolution = definition.evolution().orElse(null);
        boolean useEvolution = evolution != null && slotType.evolutionCapable()
                && ClientCardState.evolutionCycles(cardId) >= evolution.cycles();
        List<CardDeploymentGroup> groups = useEvolution
                ? evolution.deploy().orElse(definition.deployment())
                : definition.deployment();
        for (CardDeploymentGroup group : groups) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(group.unit()).orElse(null);
            if (type == null) continue;
            float width = Math.max(0.2F, type.getWidth());
            float height = Math.max(0.35F, type.getHeight());
            for (LocalOffset offset : group.localPositions()) {
                Integer feetY = CardPlacement.findPreviewFeetY(level, target, player, offset);
                if (feetY == null) continue;
                Vec3 pos = CardPlacement.horizontal(target, player, offset);
                markers.add(new Marker(pos.x(), feetY, pos.z(), width, height));
                double dx = pos.x() - centerX;
                double dz = pos.z() - centerZ;
                maxDistance = Math.max(maxDistance, Math.sqrt(dx * dx + dz * dz));
                maxWidth = Math.max(maxWidth, width);
            }
        }
        if (markers.isEmpty()) return;

        double targetDistanceSq = (centerX - cameraPos.x) * (centerX - cameraPos.x)
                + (target.getY() - cameraPos.y) * (target.getY() - cameraPos.y)
                + (centerZ - cameraPos.z) * (centerZ - cameraPos.z);
        if (targetDistanceSq > MAX_DIST_SQ) return;
        VertexConsumer out = bufferSource.getBuffer(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
        float pulse = 0.85F + 0.15F * Mth.sin((level.getGameTime() + partialTick) * 0.3F);

        poseStack.pushPose();
        poseStack.translate(centerX - cameraPos.x, target.getY() + 0.03D - cameraPos.y,
                centerZ - cameraPos.z);
        double ringRadius = Math.max(0.7D, maxDistance + maxWidth / 2.0F + 0.25D);
        drawRing(out, poseStack.last().pose(), ringRadius, 0.07D, COLOR_R, COLOR_G, COLOR_B, 0.65F * pulse);
        poseStack.popPose();

        for (Marker marker : markers) {
            poseStack.pushPose();
            poseStack.translate(marker.x() - cameraPos.x, marker.y() - cameraPos.y, marker.z() - cameraPos.z);
            drawPrism(out, poseStack.last().pose(), marker.width() / 2.0F, marker.height(),
                    COLOR_R, COLOR_G, COLOR_B, 0.11F * pulse, 0.25F * pulse);
            poseStack.popPose();
        }
    }

    private static void drawPrism(VertexConsumer out, Matrix4f pose, float halfWidth, float height,
                                  float r, float g, float b, float sideAlpha, float topAlpha) {
        float x0 = -halfWidth;
        float z0 = -halfWidth;
        float x1 = halfWidth;
        float z1 = halfWidth;
        float y0 = 0.0F;
        float y1 = height;

        quad(out, pose, r, g, b, sideAlpha,
                x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(out, pose, r, g, b, sideAlpha,
                x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(out, pose, r, g, b, sideAlpha,
                x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
        quad(out, pose, r, g, b, sideAlpha,
                x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        quad(out, pose, r, g, b, sideAlpha,
                x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(out, pose, r, g, b, topAlpha,
                x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
    }

    private static void drawRing(VertexConsumer out, Matrix4f pose, double radius, double thickness,
                                 float r, float g, float b, float alpha) {
        double inner = Math.max(0.0D, radius - thickness);
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = i * (Math.PI * 2.0D / RING_SEGMENTS);
            double a1 = (i + 1) * (Math.PI * 2.0D / RING_SEGMENTS);
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            quad(out, pose, r, g, b, alpha,
                    (float) (c0 * inner), 0.0F, (float) (s0 * inner),
                    (float) (c0 * radius), 0.0F, (float) (s0 * radius),
                    (float) (c1 * radius), 0.0F, (float) (s1 * radius),
                    (float) (c1 * inner), 0.0F, (float) (s1 * inner));
        }
    }

    private static void quad(VertexConsumer out, Matrix4f pose, float r, float g, float b, float a,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        vertex(out, pose, r, g, b, a, x0, y0, z0);
        vertex(out, pose, r, g, b, a, x1, y1, z1);
        vertex(out, pose, r, g, b, a, x2, y2, z2);
        vertex(out, pose, r, g, b, a, x3, y3, z3);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float r, float g, float b, float a,
                               float x, float y, float z) {
        out.addVertex(pose, x, y, z).setColor(r, g, b, a);
    }
}
