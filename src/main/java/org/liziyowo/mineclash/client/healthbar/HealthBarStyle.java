package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Objects;

/**
 * 主血条的外观资源与几何参数。
 */
public record HealthBarStyle(
        int priority,
        float minMaxHealth,
        float width,
        float barHeight,
        float fillInset,
        boolean showAsShield,
        int segments,
        ResourceLocation trackTexture,
        ResourceLocation fillTexture,
        ResourceLocation dividerTexture,
        Slice barSlice,
        HealthNumberStyle healthNumber,
        boolean showWhenFull,
        float anchorOffset,
        float scale,
        EntityMatch entityMatch
) {
    public HealthBarStyle {
        Objects.requireNonNull(trackTexture, "trackTexture");
        Objects.requireNonNull(fillTexture, "fillTexture");
        Objects.requireNonNull(dividerTexture, "dividerTexture");
        Objects.requireNonNull(barSlice, "barSlice");
        Objects.requireNonNull(healthNumber, "healthNumber");
        Objects.requireNonNull(entityMatch, "entityMatch");
        if (width <= 0.0F || barHeight <= 0.0F) {
            throw new IllegalArgumentException("width and barHeight must be positive");
        }
        if (fillInset < 0.0F || fillInset * 2.0F >= barHeight) {
            throw new IllegalArgumentException("fillInset must be non-negative and smaller than half the bar height");
        }
        if (minMaxHealth < 0.0F) {
            throw new IllegalArgumentException("minMaxHealth must be non-negative");
        }
        if (segments < 1) {
            throw new IllegalArgumentException("segments must be at least 1");
        }
        if (scale <= 0.0F) {
            throw new IllegalArgumentException("scale must be positive");
        }
    }

    /**
     * 九宫格贴图参数：UV 边距按贴图像素换算，布局边距直接使用界面像素。
     */
    public record Slice(int textureWidth, int textureHeight, float left, float right, float top, float bottom) {
        public Slice {
            if (textureWidth <= 0 || textureHeight <= 0) {
                throw new IllegalArgumentException("texture size must be positive");
            }
            if (left < 0.0F || right < 0.0F || top < 0.0F || bottom < 0.0F
                    || left + right > textureWidth || top + bottom > textureHeight) {
                throw new IllegalArgumentException("invalid nine-slice margins");
            }
        }
    }

    public record HealthNumberStyle(
            boolean show,
            int color,
            boolean shadow,
            float offsetX,
            float offsetY,
            boolean centered
    ) {
    }

    /**
     * 样式可选的实体匹配条件。实体类型 ID 与实体类型标签之间是 AND，
     * 同一类内多个值之间是 OR。
     */
    public record EntityMatch(
            List<ResourceLocation> entityIds,
            List<TagKey<EntityType<?>>> entityTypeTags
    ) {
        public static final EntityMatch ANY = new EntityMatch(List.of(), List.of());

        public EntityMatch {
            Objects.requireNonNull(entityIds, "entityIds");
            Objects.requireNonNull(entityTypeTags, "entityTypeTags");
            entityIds = List.copyOf(entityIds);
            entityTypeTags = List.copyOf(entityTypeTags);
        }

        public boolean matches(LivingEntity entity) {
            if (!entityIds.isEmpty() && !entityIds.contains(EntityType.getKey(entity.getType()))) {
                return false;
            }
            if (!entityTypeTags.isEmpty()) {
                boolean typeMatched = false;
                for (TagKey<EntityType<?>> tag : entityTypeTags) {
                    if (entity.getType().is(tag)) {
                        typeMatched = true;
                        break;
                    }
                }
                if (!typeMatched) {
                    return false;
                }
            }
            return true;
        }

        public boolean isConstrained() {
            return !entityIds.isEmpty() || !entityTypeTags.isEmpty();
        }
    }

    public static final HealthBarStyle DEFAULT = new HealthBarStyle(
            0,
            0.0F,
            40.0F,
            6.0F,
            1.0F,
            false,
            1,
            ResourceLocation.fromNamespaceAndPath("mineclash", "textures/gui/healthbar/track.png"),
            ResourceLocation.fromNamespaceAndPath("mineclash", "textures/gui/healthbar/fill.png"),
            ResourceLocation.fromNamespaceAndPath("mineclash", "textures/gui/healthbar/divider.png"),
            new Slice(16, 6, 4.0F, 4.0F, 2.0F, 2.0F),
            new HealthNumberStyle(false, 0xFFFFFFFF, true, 0.0F, -10.0F, false),
            false,
            0.4F,
            1.0F,
            EntityMatch.ANY
    );
}
