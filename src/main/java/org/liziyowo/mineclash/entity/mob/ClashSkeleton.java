package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.util.TargetUtils;
import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.liziyowo.mineclash.CREntities;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.*;

import java.util.List;
import software.bernie.geckolib.core.object.PlayState;

public class ClashSkeleton extends AbstractClashSkeleton{
    /*
    https://clashroyale.fandom.com/wiki/Skeletons
    https://clashroyale.fandom.com/wiki/Skeletons/Evolution
    */
    private final int SPAWN_MAX_COUNT = 8;
    private final int SPAWN_DELAY = 4;
    private int spawnDelay = -1;
    private int emergingTicks = 8;
    private boolean attackAnim = true;

    public ClashSkeleton(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void triggerPreAnim() {
        this.triggerAnim("attack",attackAnim ? "attack_1" : "attack_2");
        this.attackAnim = !attackAnim;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && this.spawnDelay >= 0) {
            spawnDelay--;
            if (spawnDelay % SPAWN_DELAY == 0 && this.isAlive()) {
                this.trySpawnChild();
            }
        }

        if (isEmerging() && level().isClientSide) {
            BlockState groundBlock = this.getBlockStateOn();
            for (int i = 0; i <= 15; i++) {
                double x = this.getX() + (random.nextDouble() - 0.5);
                double y = this.getY() + 0.2;
                double z = this.getZ() + (random.nextDouble() - 0.5);
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, groundBlock), x, y, z, 0, 0.1 + random.nextDouble() * 0.2, 0);
            }
        level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.GRAVEL_BREAK, getSoundSource(), 1f, 1f, false);
        }
    }

    @Override
    protected void onSuccessfulAttack() {
        this.spawnDelay += SPAWN_DELAY;
        super.onSuccessfulAttack();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.isEmerging() && super.canAttack(target);
    }

    private boolean isEmerging(){
        return this.tickCount < this.emergingTicks && this.evolved();
    }

    private void trySpawnChild() {
        int count = 0;
        List<LivingEntity> nearbyEntities = TargetUtils.getNearbyEntities(this,this.getTeam() != null,16.0D);
        for(LivingEntity entity : nearbyEntities){
            if(entity instanceof ClashSkeleton skeleton){
                if (skeleton.isAlive() && skeleton.evolved()) {
                    count++;
                }
            }
        }
        if (count < SPAWN_MAX_COUNT - 1 && evolved()){
            ClashSkeleton child = CREntities.SKELETON.get().create(level());
            LivingEntity target = this.getTarget();
            int spawnX,spawnY,spawnZ;
            if (target != null){
                spawnX = (int) ((this.getX() + target.getX()) / 2);
                spawnY = (int) ((this.getY() + target.getY()) / 2);
                spawnZ = (int) ((this.getZ() + target.getZ()) / 2);
            }else {
                spawnX = (int) this.getX();
                spawnY = (int) this.getY();
                spawnZ = (int) this.getZ();
            }

            for (int i = 0;i<=50;i++){
                BlockPos spawnPos = new BlockPos(spawnX + Mth.nextInt(random,-1,1),spawnY + Mth.nextInt(random,-1,1),spawnZ + Mth.nextInt(random,-1,1));
                SpawnPlacements.Type placement = SpawnPlacements.getPlacementType(EntityType.SKELETON);
                if (placement != null && placement.canSpawnAt(this.level(), spawnPos, EntityType.SKELETON)){
                    child.moveTo(spawnPos.getX() + 0.5,spawnPos.getY(),spawnPos.getZ() + 0.5,random.nextFloat() * 180, 0);
                    if (target != null && target.isAlive()){
                        child.setTarget(target);
                    }
                    if (this.getTeam() != null){
                        TeamUtils.addEntityToTeam(child,this);
                    }
                    level().addFreshEntity(child);
                    child.setEvolved(true);
                    child.setLevel(this.getLevel());
                    break;
                }
            }
        }
    }

    @Override
    protected  <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (isEmerging()) {
            state.setAnimation(RawAnimation.begin()
                    .then("emerge", Animation.LoopType.PLAY_ONCE));
        }else super.mainController(state);
        return PlayState.CONTINUE;
    }

    @Override
    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        state.getController().triggerableAnim("attack_1",RawAnimation.begin().thenPlay("attack_1"));
        state.getController().triggerableAnim("attack_2",RawAnimation.begin().thenPlay("attack_2"));
        return PlayState.STOP;
    }
}
