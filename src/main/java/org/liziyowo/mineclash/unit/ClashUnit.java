package org.liziyowo.mineclash.unit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.MineClash;

import java.util.ArrayList;
import java.util.List;

/**
 * Clash 单位共享的能力入口。
 *
 * <p>实体可以显式实现该接口，也可以只提供 {@code data/<namespace>/clash_mob} 定义：
 * 只要实体类型存在定义，{@link #isUnit(Entity)} / {@link #of(Entity)} 就会把它视为
 * ClashUnit，并通过共享 Mixin 状态提供等级、觉醒、勇者、稀有度、属性应用和编辑器能力。
 * 后一种方式不需要第三方模组编译依赖 MineClash。</p>
 *
 * <p>显式实现该接口的实体应同时是 {@link LivingEntity}；数据驱动视图只对
 * LivingEntity 生效。</p>
 */
public interface ClashUnit {

    String TAG_SKILL_USED = "usedHeroSkill";

    /**
     * 判断实体是否是 Clash 单位：显式实现本接口，或该实体类型存在
     * {@code clash_mob} 定义（数据驱动接入）。
     */
    static boolean isUnit(Entity entity) {
        if (entity instanceof ClashUnit) {
            return true;
        }
        return entity instanceof LivingEntity living
                && ClashMobDefinitions.getOrNull(living.getType()) != null;
    }

    /**
     * 获取实体的 ClashUnit 能力视图。数据驱动接入的实体没有实现本接口时，
     * 会返回一个委托到该实体和共享 Mixin 状态的视图。
     */
    static ClashUnit of(Entity entity) {
        if (entity instanceof ClashUnit unit) {
            return unit;
        }
        if (entity instanceof LivingEntity living
                && ClashMobDefinitions.getOrNull(living.getType()) != null) {
            return new DataDrivenClashUnit(living);
        }
        return null;
    }

    default Entity unitEntity() {
        return (Entity) this;
    }

    default int getLevel() {
        return CRLeveled.of(this.unitEntity());
    }

    default void setLevel(int level) {
        CRLeveled.set(this.unitEntity(), level);
    }

    default double getLevelMultiplier() {
        return CRLeveled.multiplier(this.unitEntity());
    }

    default ClashMobDefinition definition() {
        return ClashMobDefinitions.get(this.unitEntity().getType());
    }

    default boolean evolvable() {
        return this.definition().evolvable();
    }

    default boolean evolved() {
        return this.evolvable() && ClashUnitData.of(this.unitEntity()).evolvedFlag();
    }

    default void setEvolved(boolean evolved) {
        boolean value = this.evolvable() && evolved;
        ClashUnitData.of(this.unitEntity()).setEvolvedFlag(value);
        if (value) {
            this.setHeroic(false);
        }
    }

    default boolean enableHeroic() {
        return this.definition().heroic();
    }

    default boolean heroic() {
        return this.enableHeroic() && ClashUnitData.of(this.unitEntity()).heroicFlag();
    }

    default void setHeroic(boolean heroic) {
        boolean value = this.enableHeroic() && heroic;
        ClashUnitData.of(this.unitEntity()).setHeroicFlag(value);
        if (value) {
            this.setEvolved(false);
        }
    }

    /** 被技能临时强化过的单位（例如勇者小皮卡的煎饼强化）。 */
    default boolean boosted() {
        return ClashUnitData.of(this.unitEntity()).boostedFlag();
    }

    /** 是否显示该单位的头顶 HUD（血条、等级牌等）。 */
    default boolean shouldRenderHud() {
        return true;
    }

    default void setBoosted(boolean boosted) {
        ClashUnitData.of(this.unitEntity()).setBoostedFlag(boosted);
    }

    default boolean canUseHeroSkill() {
        return !this.unitEntity().getPersistentData().getBoolean(TAG_SKILL_USED)
                && this.heroic()
                && this.enableHeroic();
    }

    default void useHeroSkill() {
        this.unitEntity().getPersistentData().putBoolean(TAG_SKILL_USED, true);
    }

    default Rarity getRarity() {
        return this.definition().rarity();
    }

    default int getMinLevel() {
        Rarity rarity = this.getRarity();
        return (rarity == null ? Rarity.UNDEFINED : rarity).minimumLevel();
    }

    enum Rarity {
        UNDEFINED(1),
        COMMON(1),
        RARE(3),
        EPIC(6),
        LEGENDARY(9),
        HERO(11);

        private final int minimumLevel;

        Rarity(int minimumLevel) {
            this.minimumLevel = minimumLevel;
        }

        public int minimumLevel() {
            return minimumLevel;
        }
    }

    /**
     * ClashUnit 实体注册辅助器。命名空间由 {@code modId + entityId} 决定；
     * 只传 {@code entityId} 时使用本模组的命名空间。
     */
    final class Registration {
        private static final List<Entry<?>> ENTRIES = new ArrayList<>();

        private Registration() {
        }

        public static <T extends Mob & ClashUnit> Builder<T> register(
                DeferredRegister<EntityType<?>> entityTypes,
                String modId,
                String entityId,
                EntityType.EntityFactory<T> factory,
                MobCategory category,
                float width,
                float height
        ) {
            return new Builder<>(entityTypes, modId, entityId, factory, category, width, height);
        }

        public static <T extends Mob & ClashUnit> Builder<T> register(
                DeferredRegister<EntityType<?>> entityTypes,
                String entityId,
                EntityType.EntityFactory<T> factory,
                MobCategory category,
                float width,
                float height
        ) {
            return register(entityTypes, MineClash.MODID, entityId, factory, category, width, height);
        }

        public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
            for (Entry<?> entry : ENTRIES) {
                event.put(entry.type().get(), entry.definition().createAttributes().build());
            }
        }

        public static final class Builder<T extends Mob & ClashUnit> {
            private final DeferredRegister<EntityType<?>> entityTypes;
            private final String modId;
            private final String entityId;
            private final EntityType.EntityFactory<T> factory;
            private final MobCategory category;
            private final float width;
            private final float height;
            private DeferredRegister<Item> spawnEggs;
            private int eggPrimary;
            private int eggSecondary;
            private ClashMobDefinition definition;

            private Builder(
                    DeferredRegister<EntityType<?>> entityTypes,
                    String modId,
                    String entityId,
                    EntityType.EntityFactory<T> factory,
                    MobCategory category,
                    float width,
                    float height
            ) {
                this.entityTypes = entityTypes;
                this.modId = modId;
                this.entityId = entityId;
                this.factory = factory;
                this.category = category;
                this.width = width;
                this.height = height;
            }

            public Builder<T> spawnEgg(DeferredRegister<Item> spawnEggs, int primary, int secondary) {
                this.spawnEggs = spawnEggs;
                this.eggPrimary = primary;
                this.eggSecondary = secondary;
                return this;
            }

            public Builder<T> definition(ClashMobDefinition definition) {
                this.definition = definition;
                return this;
            }

            public DeferredHolder<EntityType<?>, EntityType<T>> build() {
                if (!entityTypes.getNamespace().equals(modId)) {
                    throw new IllegalArgumentException("ClashUnit modId '" + modId
                            + "' must match EntityType DeferredRegister namespace '" + entityTypes.getNamespace() + "'");
                }
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modId, entityId);
                ClashMobDefinition resolved = definition != null
                        ? definition
                        : ClashMobDefinitions.loadBundled(id);
                if (definition != null) {
                    ClashMobDefinitions.registerBundled(id, resolved);
                }

                DeferredHolder<EntityType<?>, EntityType<T>> type = entityTypes.register(entityId,
                        () -> EntityType.Builder.of(factory, category).sized(width, height).build(entityId));
                if (spawnEggs != null) {
                    spawnEggs.register(entityId + "_spawn_egg",
                            () -> new DeferredSpawnEggItem(type, eggPrimary, eggSecondary, new Item.Properties()));
                }
                ENTRIES.add(new Entry<>(type, resolved));
                return type;
            }
        }

        private record Entry<T extends Mob & ClashUnit>(
                DeferredHolder<EntityType<?>, EntityType<T>> type,
                ClashMobDefinition definition
        ) {
        }
    }
}

/**
 * 数据驱动接入的 ClashUnit 视图：不要求实体类实现接口。
 */
final class DataDrivenClashUnit implements ClashUnit {
    private final LivingEntity entity;

    DataDrivenClashUnit(LivingEntity entity) {
        this.entity = entity;
    }

    @Override
    public Entity unitEntity() {
        return entity;
    }
}
