package org.liziyowo.mineclash.entity.projectile;

import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;

public class CustomArrow extends Arrow {

    public CustomArrow(EntityType<? extends Arrow> type, Level world) {
        super(type, world);
    }

    // 穿透同队伍
    @Override
    protected boolean canHitEntity(Entity target) {
        if (this.getTeam()!= null && TeamUtils.isInSameTeam(this,target)){
            return false;
        }
        return super.canHitEntity(target);
    }
}

