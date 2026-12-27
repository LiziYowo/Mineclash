package org.liziyowo.mineclash;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

public class CRDamageSources {
    private static ResourceKey<DamageType> create(String name){
        return ResourceKey.create(Registries.DAMAGE_TYPE, MineClash.prefix(name));
    }

    public static final ResourceKey<DamageType> MOB_ELECTRIC = create("mob_electric");
    public static final ResourceKey<DamageType> SPELL_ELECTRIC = create("spell_electric");
    public static final ResourceKey<DamageType> SPELL_MAGIC = create("spell_magic");
    public static final ResourceKey<DamageType> MOB_FREEZE = create("mob_freeze");
    public static final ResourceKey<DamageType> SPELL_FREEZE = create("spell_freeze");
    public static final ResourceKey<DamageType> TORNADO = create("tornado");
    public static final ResourceKey<DamageType> SKELETON_ATTACK = create("skeleton_attack");
    public static final ResourceKey<DamageType> MEDIUM_ATTACK = create("medium_attack");
    public static final ResourceKey<DamageType> HEAVY_ATTACK = create("heavy_attack");

    private static Holder<DamageType> type(Entity entity, ResourceKey<DamageType> key) {
        return entity.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(key);
    }

    private static DamageSource source(ResourceKey<DamageType> key, Entity directEntity, @Nullable Entity causer) {
        Entity attacker = causer != null ? causer : directEntity;
        return new DamageSource(type(attacker, key), directEntity, attacker);
    }

    public static DamageSource mobElectric(Entity causer) {
        return new DamageSource(type(causer, MOB_ELECTRIC), causer);
    }

    public static DamageSource spellElectric(Entity directEntity, @Nullable Entity causer) {
        return source(SPELL_ELECTRIC, directEntity, causer);
    }

    public static DamageSource spellMagic(Entity directEntity, @Nullable Entity causer) {
        return source(SPELL_MAGIC, directEntity, causer);
    }

    public static DamageSource tornado(Entity directEntity, @Nullable Entity causer) {
        return source(TORNADO, directEntity, causer);
    }

    public static DamageSource mobFreeze(Entity causer) {
        return new DamageSource(type(causer, MOB_FREEZE), causer);
    }

    public static DamageSource spellFreeze(Entity directEntity, @Nullable Entity causer) {
        return source(SPELL_FREEZE, directEntity, causer);
    }

    public static DamageSource skeletonAttack(Entity causer){
        return new DamageSource(type(causer, SKELETON_ATTACK),causer);
    }

    public static DamageSource mediumAttack(Entity causer){
        return new DamageSource(type(causer, MEDIUM_ATTACK),causer);
    }

    public static DamageSource heavyAttack(Entity causer){
        return new DamageSource(type(causer, HEAVY_ATTACK),causer);
    }
}
