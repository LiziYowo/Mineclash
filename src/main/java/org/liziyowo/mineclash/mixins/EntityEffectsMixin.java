package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.entity.ai.SquadRelations;
import org.liziyowo.mineclash.util.MobUtils;
import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CRVisualState;
import org.liziyowo.mineclash.effect.CREffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class EntityEffectsMixin extends Entity implements CRVisualState {

    @Inject(method = "setLastHurtByMob", at = @At("HEAD"), cancellable = true)
    private void mineclash$ignoreShadow(LivingEntity attacker, CallbackInfo ci) {
        if (SquadRelations.shadow(attacker)) ci.cancel();
    }

    @Unique
    private boolean mineclash$poseLocked;
    @Unique
    private boolean mineclash$frozen;
    @Unique
    private boolean mineclash$stunned;
    @Unique
    private double mineclash$lockedX;
    @Unique
    private double mineclash$lockedY;
    @Unique
    private double mineclash$lockedZ;
    @Unique
    private float mineclash$lockedYRot;
    @Unique
    private float mineclash$lockedXRot;
    @Unique
    private float mineclash$lockedYBodyRot;
    @Unique
    private float mineclash$lockedYHeadRot;
    @Unique
    private Vec3 mineclash$lockedVelocity = Vec3.ZERO;
    @Unique
    private float mineclash$lockedFallDistance;

    protected EntityEffectsMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Unique
    private static final EntityDataAccessor<Boolean> FROZEN_FLAG=SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> STUNNED_FLAG=SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> RAGE_FLAG = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);

    @Inject(method="defineSynchedData",at=@At("TAIL"))
    private void initVisualData(net.minecraft.network.syncher.SynchedEntityData.Builder builder,CallbackInfo ci){
        builder.define(FROZEN_FLAG,false);
        builder.define(STUNNED_FLAG,false);
        builder.define(RAGE_FLAG,false);
    }

    @Override
    public boolean frozen() {
        return this.getEntityData().get(FROZEN_FLAG);
    }

    @Override
    public boolean stunned() {
        return this.getEntityData().get(STUNNED_FLAG);
    }

    @Override
    public boolean raged() {
        return this.getEntityData().get(RAGE_FLAG);
    }

    @Inject(method="tick",at=@At("TAIL"))
    private void syncVisualData(CallbackInfo ci){
        LivingEntity self=(LivingEntity)(Object)this;if(self.level().isClientSide)return;
        self.getEntityData().set(FROZEN_FLAG,StatusEffectUtils.isFrozen(self));
        self.getEntityData().set(STUNNED_FLAG,StatusEffectUtils.isStunned(self));
        self.getEntityData().set(RAGE_FLAG,self.hasEffect(CREffects.RAGE));
        if(CRVisualState.isFrozen(self)){
            self.setTicksFrozen(self.getTicksRequiredToFreeze());
        }
    }

    @Inject(method = "aiStep()V", at = @At("HEAD"))
    private void mineclash$beforeAiStep(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        boolean frozen = StatusEffectUtils.isFrozen(self);
        boolean stunned = StatusEffectUtils.isStunned(self);

        if (stunned != this.mineclash$stunned) {
            this.mineclash$stunned = stunned;
            if (stunned) {
                if (self instanceof Mob mob) MobUtils.stopRunningGoals(mob.targetSelector);
            }
        }

        if (frozen) {
            if (!this.mineclash$frozen) {
                this.mineclash$frozen = true;
                MobUtils.interruptActions(self);
                if (!self.level().isClientSide && self.isOnFire()) {
                    self.clearFire();
                }
            }
        } else if (this.mineclash$frozen) {
            this.mineclash$frozen = false;
            if (!self.level().isClientSide) {
                self.setTicksFrozen(0);
            }
        }

        if (frozen && StatusEffectUtils.isNearHeat(self)) {
            StatusEffectUtils.meltFreeze(self);
        }

        if (frozen || stunned) {
            if (!this.mineclash$poseLocked) {
                this.mineclash$poseLocked = true;
                this.mineclash$saveState(self);
            }
        } else if (this.mineclash$poseLocked) {
            this.mineclash$releaseLock(self);
        }
    }

    @Inject(method = "aiStep()V", at = @At("RETURN"))
    private void mineclash$afterAiStep(CallbackInfo ci) {
        if (!this.mineclash$poseLocked) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!StatusEffectUtils.isFrozen(self) && !StatusEffectUtils.isStunned(self)) {
            this.mineclash$releaseLock(self);
            return;
        }
        self.setPos(this.mineclash$lockedX, this.mineclash$lockedY, this.mineclash$lockedZ);
        self.setYRot(this.mineclash$lockedYRot);
        self.setXRot(this.mineclash$lockedXRot);
        self.setYBodyRot(this.mineclash$lockedYBodyRot);
        self.setYHeadRot(this.mineclash$lockedYHeadRot);
        self.setDeltaMovement(Vec3.ZERO);
        self.setJumping(false);
        self.xxa = 0.0F;
        self.yya = 0.0F;
        self.zza = 0.0F;
        self.xo = this.mineclash$lockedX;
        self.yo = this.mineclash$lockedY;
        self.zo = this.mineclash$lockedZ;
        self.yRotO = this.mineclash$lockedYRot;
        self.xRotO = this.mineclash$lockedXRot;
        self.yBodyRotO = this.mineclash$lockedYBodyRot;
        self.yHeadRotO = this.mineclash$lockedYHeadRot;
        self.fallDistance = 0.0F;
    }

    @Unique
    public void mineclash$saveState(LivingEntity self) {
        this.mineclash$lockedX = self.getX();
        this.mineclash$lockedY = self.getY();
        this.mineclash$lockedZ = self.getZ();
        this.mineclash$lockedYRot = self.getYRot();
        this.mineclash$lockedXRot = self.getXRot();
        this.mineclash$lockedYBodyRot = self.yBodyRot;
        this.mineclash$lockedYHeadRot = self.yHeadRot;
        this.mineclash$lockedVelocity = self.getDeltaMovement();
        this.mineclash$lockedFallDistance = self.fallDistance;
    }

    @Unique
    private void mineclash$releaseLock(LivingEntity self) {
        this.mineclash$poseLocked = false;
        self.setDeltaMovement(this.mineclash$lockedVelocity);
        self.fallDistance = this.mineclash$lockedFallDistance;
    }
}
