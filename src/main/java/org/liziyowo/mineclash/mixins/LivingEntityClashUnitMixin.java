package org.liziyowo.mineclash.mixins;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.unit.ClashUnitData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 为所有 {@link LivingEntity} 提供 {@link ClashUnitData} 的存储与同步。
 * 只有实现 {@link org.liziyowo.mineclash.unit.ClashUnit} 的实体才会使用这些字段。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityClashUnitMixin extends Entity implements ClashUnitData {

    @Unique
    private static final EntityDataAccessor<Boolean> MINECLASH_EVOLVED =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> MINECLASH_HEROIC =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> MINECLASH_BOOSTED =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);

    @Unique
    private static final String TAG_EVOLVED = "Evolved";
    @Unique
    private static final String TAG_HEROIC = "Heroic";
    @Unique
    private static final String TAG_BOOSTED = "Boosted";

    @Unique
    private int mineclash$appliedDefinitionVersion = -1;

    protected LivingEntityClashUnitMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void mineclash$defineClashUnitData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MINECLASH_EVOLVED, false);
        builder.define(MINECLASH_HEROIC, false);
        builder.define(MINECLASH_BOOSTED, false);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$saveClashUnitData(CompoundTag compound, CallbackInfo ci) {
        if (this.evolvedFlag()) {
            compound.putBoolean(TAG_EVOLVED, true);
        }
        if (this.heroicFlag()) {
            compound.putBoolean(TAG_HEROIC, true);
        }
        if (this.boostedFlag()) {
            compound.putBoolean(TAG_BOOSTED, true);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$loadClashUnitData(CompoundTag compound, CallbackInfo ci) {
        if (compound.contains(TAG_EVOLVED)) {
            this.setEvolvedFlag(compound.getBoolean(TAG_EVOLVED));
        }
        if (compound.contains(TAG_HEROIC)) {
            this.setHeroicFlag(compound.getBoolean(TAG_HEROIC));
        }
        if (compound.contains(TAG_BOOSTED)) {
            this.setBoostedFlag(compound.getBoolean(TAG_BOOSTED));
        }
    }

    @Override
    public boolean evolvedFlag() {
        return this.getEntityData().get(MINECLASH_EVOLVED);
    }

    @Override
    public void setEvolvedFlag(boolean value) {
        this.getEntityData().set(MINECLASH_EVOLVED, value);
    }

    @Override
    public boolean heroicFlag() {
        return this.getEntityData().get(MINECLASH_HEROIC);
    }

    @Override
    public void setHeroicFlag(boolean value) {
        this.getEntityData().set(MINECLASH_HEROIC, value);
    }

    @Override
    public boolean boostedFlag() {
        return this.getEntityData().get(MINECLASH_BOOSTED);
    }

    @Override
    public void setBoostedFlag(boolean value) {
        this.getEntityData().set(MINECLASH_BOOSTED, value);
    }

    @Override
    public int appliedDefinitionVersion() {
        return this.mineclash$appliedDefinitionVersion;
    }

    @Override
    public void setAppliedDefinitionVersion(int version) {
        this.mineclash$appliedDefinitionVersion = version;
    }
}
