package org.liziyowo.mineclash.datagen;

import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.MineClash;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class CREntityTypesProvider extends EntityTypeTagsProvider {

    public CREntityTypesProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, provider, MineClash.MODID, existingFileHelper);
    }

    private static TagKey<EntityType<?>> create(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, MineClash.prefix(name));
    }

    public static final TagKey<EntityType<?>> CLASH_ROYALE = create("clash_royale");
    public static final TagKey<EntityType<?>> BUILDINGS = create("buildings");
    public static final TagKey<EntityType<?>> BUILDING_DESTROYERS = create("building_destroyers");
    public static final TagKey<EntityType<?>> CONDUCTIVE = create("conductive");
    public static final TagKey<EntityType<?>> ILLAGER = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.withDefaultNamespace("illager"));

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        super.addTags(provider);

        this.tag(EntityTypeTags.SKELETONS).add(
                CREntities.SKELETON.get(),
                CREntities.GUARD.get(),
                CREntities.SKELETON_SERVANT.get(),
                CREntities.SKELETON_GENERAL.get());

        this.tag(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES).add(
                CREntities.ICE_SPIRIT.get());

        this.tag(ILLAGER).add(
                CREntities.ROYAL_RECRUITS.get());

        this.tag(CLASH_ROYALE)
                .add(CREntities.SKELETON.get(),
                CREntities.ROYAL_RECRUITS.get(),
                CREntities.ELITE_MUSKETEER.get(),
                CREntities.KNIGHT_ZOMBIE_ENTITY.get(),
                CREntities.ICE_SPIRIT.get(),
                CREntities.TOWER_PRINCESS.get(),
                        CREntities.PEKKA.get(),
                        CREntities.MINI_PEKKA.get(),
                        CREntities.SUPER_MINI_PEKKA.get(),
                        CREntities.ZAPPIES.get(),
                        CREntities.GOLEM.get(),
                        CREntities.VALKYRIE.get(),
                        CREntities.MONK.get(),
                        CREntities.MEGA_KNIGHT.get(),
                        CREntities.GUARD.get(),
                        CREntities.SKELETON_SERVANT.get(),
                        CREntities.SKELETON_GENERAL.get(),
                        CREntities.WITCH.get(),
                        CREntities.BOMBER.get(),
                        CREntities.BARBARIAN.get(),
                        CREntities.ELITE_BARBARIAN.get())
                .addTag(BUILDINGS);

        this.tag(BUILDINGS).add(
                CREntities.CROWN_TOWER.get(),
                CREntities.KING_TOWER.get());
        this.tag(BUILDING_DESTROYERS).add(
                CREntities.HOGLIN_RIDER.get(),
                CREntities.GOLEM.get()
        );
        this.tag(CONDUCTIVE).add(
                EntityType.IRON_GOLEM,
                CREntities.PEKKA.get(),
                CREntities.MINI_PEKKA.get(),
                CREntities.SUPER_MINI_PEKKA.get()
        );
        this.tag(EntityTypeTags.FALL_DAMAGE_IMMUNE).add(
                CREntities.PEKKA.get(),
                CREntities.GOLEM.get(),
                CREntities.MONK.get(),
                CREntities.MEGA_KNIGHT.get(),
                CREntities.WITCH.get()
        );
    }
}
