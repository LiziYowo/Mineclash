package org.liziyowo.mineclash.unit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.ClashMob;

import java.util.ArrayList;
import java.util.List;

/**
 * ClashMob 系列实体的统一注册辅助器。
 *
 * <p>把实体类型、刷怪蛋、数值定义与属性注册收敛到一处：调用方只需声明一次，
 * 属性会从对应的 {@code data/mineclash/clash_mob/<id>.json} 定义生成，并在
 * {@link EntityAttributeCreationEvent} 中自动注册。</p>
 */
public final class ClashMobRegister {
    private static final List<Entry<?>> ENTRIES = new ArrayList<>();

    private ClashMobRegister() {
    }

    /**
     * 注册一个带刷怪蛋的 ClashMob。
     */
    public static <T extends ClashMob> DeferredHolder<EntityType<?>, EntityType<T>> register(
            DeferredRegister<EntityType<?>> types,
            DeferredRegister<Item> spawnEggs,
            String name,
            EntityType.EntityFactory<T> factory,
            MobCategory category,
            float width,
            float height,
            int eggPrimary,
            int eggSecondary
    ) {
        return registerInternal(types, spawnEggs, name, factory, category, width, height, eggPrimary, eggSecondary);
    }

    /**
     * 注册一个没有刷怪蛋的 ClashMob（例如由技能召唤的单位）。
     */
    public static <T extends ClashMob> DeferredHolder<EntityType<?>, EntityType<T>> register(
            DeferredRegister<EntityType<?>> types,
            String name,
            EntityType.EntityFactory<T> factory,
            MobCategory category,
            float width,
            float height
    ) {
        return registerInternal(types, null, name, factory, category, width, height, 0, 0);
    }

    private static <T extends ClashMob> DeferredHolder<EntityType<?>, EntityType<T>> registerInternal(
            DeferredRegister<EntityType<?>> types,
            DeferredRegister<Item> spawnEggs,
            String name,
            EntityType.EntityFactory<T> factory,
            MobCategory category,
            float width,
            float height,
            int eggPrimary,
            int eggSecondary
    ) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MineClash.MODID, name);
        ClashMobDefinition definition = ClashMobDefinitions.loadBundled(id);

        DeferredHolder<EntityType<?>, EntityType<T>> type = types.register(name,
                () -> EntityType.Builder.of(factory, category).sized(width, height).build(name));
        if (spawnEggs != null) {
            spawnEggs.register(name + "_spawn_egg",
                    () -> new DeferredSpawnEggItem(type, eggPrimary, eggSecondary, new Item.Properties()));
        }

        ENTRIES.add(new Entry<>(type, definition));
        return type;
    }

    /**
     * 在 Mod 总线事件中为所有已注册的 ClashMob 写入属性。
     */
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        for (Entry<?> entry : ENTRIES) {
            event.put(entry.type().get(), entry.definition().createAttributes().build());
        }
    }

    private record Entry<T extends ClashMob>(
            DeferredHolder<EntityType<?>, EntityType<T>> type,
            ClashMobDefinition definition
    ) {
    }
}
