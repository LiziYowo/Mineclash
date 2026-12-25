package org.liziyowo.mineclash.datagen;

import com.google.common.collect.Maps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagEntry;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.neoforge.common.Tags;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.MineClash;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.DamageTypeTagsProvider;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class CRDamageTypeTagsProvider extends DamageTypeTagsProvider {
    private final Map<ResourceLocation, TagBuilder> vanillaBuilders = Maps.newLinkedHashMap();

    public CRDamageTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, MineClash.MODID, existingFileHelper);
    }

    public static final TagKey<DamageType> IS_SPELL = create("is_spell");
    public static final TagKey<DamageType> IS_ELECTRIC = create("is_electric");

    private static TagKey<DamageType> create(String name) {
        return TagKey.create(Registries.DAMAGE_TYPE, MineClash.prefix(name));
    }

    protected void addTags(HolderLookup.Provider provider) {
        super.addTags(provider);
        this.tag(IS_SPELL).add(
                CRDamageSources.SPELL_ELECTRIC,
                CRDamageSources.SPELL_MAGIC,
                CRDamageSources.SPELL_FREEZE,
                CRDamageSources.TORNADO
        );
        this.tag(IS_ELECTRIC).add(
                CRDamageSources.MOB_ELECTRIC,
                CRDamageSources.SPELL_ELECTRIC,
                DamageTypes.LIGHTNING_BOLT
        );
        this.tag(DamageTypeTags.IS_LIGHTNING).add(CRDamageSources.SPELL_ELECTRIC);
        this.tag(DamageTypeTags.IS_FREEZING).add(
                CRDamageSources.MOB_FREEZE,
                CRDamageSources.SPELL_FREEZE
        );
        this.tag(DamageTypeTags.WITCH_RESISTANT_TO).addTag(
                IS_SPELL
        );
        this.tag(DamageTypeTags.PANIC_CAUSES).addTag(
                IS_SPELL
        );
        this.tag(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)
                .add(DamageTypes.SONIC_BOOM)
                .addTags(DamageTypeTags.IS_FREEZING,
                IS_ELECTRIC,
                IS_SPELL
        );
        this.tag(DamageTypeTags.BYPASSES_ARMOR).addTag(
                IS_SPELL
        );
        this.tag(DamageTypeTags.BYPASSES_SHIELD)
                .addTag(IS_SPELL);
        this.tag(DamageTypeTags.BYPASSES_WOLF_ARMOR)
                .addTag(
                        IS_SPELL
                );
        this.tag(DamageTypeTags.BYPASSES_COOLDOWN)
                .add(
                        CRDamageSources.SKELETON_ATTACK,
                        CRDamageSources.MEDIUM_ATTACK
                )
                .addTag(
                        IS_SPELL
                );
        this.tag(DamageTypeTags.NO_KNOCKBACK)
                .add(CRDamageSources.SKELETON_ATTACK,CRDamageSources.MOB_ELECTRIC,CRDamageSources.MOB_FREEZE)
                .addTag(IS_SPELL);
        this.tag(DamageTypeTags.PANIC_CAUSES).add(CRDamageSources.MOB_ELECTRIC,CRDamageSources.MOB_FREEZE);
        this.tag(Tags.DamageTypes.IS_PHYSICAL).add(CRDamageSources.MOB_ELECTRIC,CRDamageSources.MOB_FREEZE);
        this.tag(Tags.DamageTypes.IS_MAGIC).addTag(IS_SPELL);
    }
}
