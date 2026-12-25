package org.liziyowo.mineclash.entity.building;

import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class KingTower extends Building{
    private int spawnXp = 0;
    private float spawnRadius = 8.0F;
    private int spawnDelay = 20;
    private int spawnTimer = 0;
    private boolean harmSpawning = false;
    private List<SpawnEntry> spawnList = new ArrayList<>();

    public record SpawnEntry(EntityType<?> type, int weight, int amount, int minXp,int maxXp, @Nullable CompoundTag data) {}

    public KingTower(EntityType<? extends KingTower> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Building.createBuildingAttributes()
                .add(Attributes.MAX_HEALTH,175.0D);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compoundTag) {
        super.readAdditionalSaveData(compoundTag);
        if (compoundTag.contains("SpawnXp")) spawnXp = compoundTag.getInt("SpawnXp");
        if (compoundTag.contains("SpawnRadius")) spawnRadius = compoundTag.getFloat("SpawnRadius");
        if (compoundTag.contains("SpawnDelay")) spawnDelay = compoundTag.getInt("SpawnDelay");
        if (compoundTag.contains("HarmSpawn")) harmSpawning = compoundTag.getBoolean("HarmSpawn");
        spawnList.clear();
        ListTag list = compoundTag.getList("Spawns", Tag.TAG_COMPOUND);
        for (Tag tag : list) {
            CompoundTag e = (CompoundTag) tag;
            EntityType<?> type = EntityType.byString(e.getString("id")).get();
            int weight = e.contains("weight") ? e.getInt("weight") : 1;
            int amount = e.contains("amount") ? e.getInt("amount") : 1;
            int min = e.contains("minXp") ? e.getInt("minXp") : 0;
            int max = e.contains("maxXp") ? e.getInt("maxXp") : 0;
            CompoundTag data = e.contains("data") ? e.getCompound("data") : null;
            spawnList.add(new SpawnEntry(type,weight,amount,min,max,data));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compoundTag) {
        super.addAdditionalSaveData(compoundTag);
        compoundTag.putInt("SpawnXp", spawnXp);
        compoundTag.putInt("SpawnDelay", spawnDelay);
        compoundTag.putFloat("SpawnRadius", spawnRadius);
        compoundTag.putBoolean("HarmSpawn", harmSpawning);
        ListTag list = new ListTag();
        for (SpawnEntry e : spawnList) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", EntityType.getKey(e.type()).toString());
            if (e.weight() > 1) tag.putInt("weight", e.weight());
            if (e.amount() > 1) tag.putInt("amount", e.amount());
            if (e.minXp() > 0) tag.putInt("minXp", e.minXp());
            if (e.maxXp() > 0)tag.putInt("maxXp", e.maxXp());
            if (e.data() != null) {
                removeMobSpecificTags(e.data());
                tag.put("data",e.data());
            }
            list.add(tag);
        }
        compoundTag.put("Spawns", list);
    }

    private void removeMobSpecificTags(CompoundTag compound) {
        compound.remove("Pos");
        compound.remove("Motion");
        compound.remove("Rotation");
        compound.remove("UUID");
    }

    private List<SpawnEntry> getAvailableSpawns() {
        return spawnList.stream().filter(e ->
                (e.minXp() <= spawnXp &&
                (e.maxXp() <= 0 || e.maxXp() >= spawnXp))
        ).toList();
    }

    private Entity getSpawnEntity(SpawnEntry entry) {
        CompoundTag tag = new CompoundTag();
        ServerLevel serverLevel = (ServerLevel) level();

            Entity entity = entry.type().create(level());
            if (entity instanceof Mob mob){
        mob.finalizeSpawn(serverLevel,level().getCurrentDifficultyAt(this.blockPosition()), MobSpawnType.MOB_SUMMONED,null,null);
                mob.saveWithoutId(tag);
            }
            tag.putString("id", EntityType.getKey(entry.type()).toString());
            if (entry.data() != null) {
                tag.merge(entry.data());
            }
        return EntityType.loadEntityRecursive(tag,level(), Function.identity());
    }

    @Override
    protected void customServerAiStep() {
        spawnTimer++;
        super.customServerAiStep();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if(harmSpawning){
            spawnTimer += spawnDelay;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        if (spawnTimer >= spawnDelay && !getAvailableSpawns().isEmpty()) {
            spawnTimer -= spawnDelay;
            List<SpawnEntry> availableSpawns = getAvailableSpawns();
            SpawnEntry spawn = null;
            int total = availableSpawns.stream().mapToInt(SpawnEntry::weight).sum();
            for (SpawnEntry entry : spawnList){
                int ran = random.nextInt(total);
                if (ran < entry.weight()){
                    spawn = entry;
                    break;
                }
                total -= entry.weight();
            }
            if (spawn != null){
                spawnXp++;
                for (int i=0;i<spawn.amount();i++){
                    Entity entity = getSpawnEntity(spawn);
                    ServerLevel serverLevel = (ServerLevel) level();
                    if (entity != null) {
                        double spawnX = this.getX() + Mth.nextDouble(random,-spawnRadius, spawnRadius);
                        double spawnY = this.getY();
                        double spawnZ = this.getZ() + Mth.nextDouble(random,-spawnRadius, spawnRadius);
                        Vec3 pos = new Vec3(spawnX,spawnY,spawnZ);
                        entity.moveTo(pos);
                        TeamUtils.addEntitiesToTeam(entity.getSelfAndPassengers().toList(),this);
                        // 1.20.1 没有 trial spawner 音效，用幻术师施法音效替代
                        entity.playSound(SoundEvents.EVOKER_CAST_SPELL,2f,1f);
                        if (entity instanceof Mob mob){
                            mob.playAmbientSound();
                        }
                        serverLevel.sendParticles(ParticleTypes.FLAME, spawnX,spawnY+0.5,spawnZ,20,0.4,0.3,0.4,0.02);
                        // 1.20.1 没有 trial spawner 检测粒子，用附魔粒子替代
                        serverLevel.sendParticles(ParticleTypes.ENCHANT, spawnX, spawnY + 0.5, spawnZ, 40,0.2, 2.0, 0.2, 0.05);
                        serverLevel.addFreshEntityWithPassengers(entity);
                    }
                }
            }
        }
        super.tick();
    }
}
