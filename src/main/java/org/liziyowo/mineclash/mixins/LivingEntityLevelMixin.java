package org.liziyowo.mineclash.mixins;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import org.liziyowo.mineclash.api.LevelMode;
import org.jetbrains.annotations.Nullable;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.CRLeveled;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 给所有 {@link LivingEntity}（含原版生物与玩家）挂上等级字段。
 *
 * <p>数据走 {@code SynchedEntityData}，服务端改值即自动同步客户端；
 * NBT 键为 {@code MineClashLevel}，与 ClashMob 旧存档的 {@code Level} 通过
 * {@link org.liziyowo.mineclash.entity.mob.ClashMob#readAdditionalSaveData} 做迁移。</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLevelMixin extends Entity implements CRLeveled {

    @Unique
    private static final EntityDataAccessor<Integer> MINECLASH_LEVEL =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT);

    @Unique
    private static final String TAG_MINECLASH_LEVEL = "MineClashLevel";

    @Unique
    private @Nullable UUID mineclash$controller;

    @Override
    public @Nullable UUID crController() { return mineclash$controller; }

    @Override
    public void setCrController(@Nullable UUID id) { mineclash$controller = id; }

    protected LivingEntityLevelMixin(EntityType<?> entityType, net.minecraft.world.level.Level level) {
        super(entityType, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void mineclash$defineLevel(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MINECLASH_LEVEL, MIN_LEVEL);
    }

    @Override
    public int crLevel() {
        return LevelMode.levelOf(this.getEntityData().get(MINECLASH_LEVEL));
    }

    @Override
    public void setCrLevel(int level) {
        this.getEntityData().set(MINECLASH_LEVEL, crMode().pack(level));
    }

    @Override
    public LevelMode crMode() {
        return LevelMode.modeOf(this.getEntityData().get(MINECLASH_LEVEL));
    }

    @Override
    public void setCrMode(LevelMode mode) {
        this.getEntityData().set(MINECLASH_LEVEL, mode.pack(crLevel()));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$saveLevel(CompoundTag compound, CallbackInfo ci) {
        if (mineclash$controller != null) compound.putUUID("MineClashCardOwner", mineclash$controller);
        int level = this.crLevel();
        if (crMode() != LevelMode.NATIVE) compound.putByte("MineClashLevelMode", (byte) crMode().id());
        if (level != MIN_LEVEL) {
            compound.putInt(TAG_MINECLASH_LEVEL, level);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$loadLevel(CompoundTag compound, CallbackInfo ci) {
        mineclash$controller = compound.hasUUID("MineClashCardOwner") ? compound.getUUID("MineClashCardOwner") : null;
        LevelMode mode = LevelMode.fromId(compound.getByte("MineClashLevelMode"));
        this.getEntityData().set(MINECLASH_LEVEL, mode.pack(compound.getInt(TAG_MINECLASH_LEVEL)));
    }
}
